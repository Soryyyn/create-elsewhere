package io.github.soryyyn.sticky.slimeline;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.registry.StickyParticleTypes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A Slimeline Pylon: holds up to {@link StickyConfig#SLIMELINE_MAX_HOSES} hoses to other pylons (each kept on both
 * ends) and joins the Slime Accumulators it touches. It shows what its network carries.
 */
public class SlimelinePylonBlockEntity extends SmartBlockEntity {
    /** How high above the block's bottom the hoses hang from (the middle of the socket on top). */
    public static final double SOCKET_Y = 14.5 / 16;
    /** How far a hose sags in its middle, for each block of its length. */
    public static final double SAG = 0.03;

    /** A hose to another pylon (each end keeps one): where that pylon is, from this one. */
    public record Hose(BlockPos offset) {
        static final Codec<Hose> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("Offset").forGetter(Hose::offset)
        ).apply(i, Hose::new));

        /** Its length in blocks, straight from socket to socket. */
        public double length() {
            return Math.sqrt(offset.distSqr(BlockPos.ZERO));
        }
    }

    /** What the pylon's network carries, for the goggles (SU are rounded). */
    public record Report(int pylons, double length, double in, double out, double lost, int squeezers, int engines,
        int accumulators) {
        static final Report NONE = new Report(1, 0, 0, 0, 0, 0, 0, 0);
        static final Codec<Report> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("Pylons").forGetter(Report::pylons),
            Codec.DOUBLE.fieldOf("Length").forGetter(Report::length),
            Codec.DOUBLE.fieldOf("In").forGetter(Report::in),
            Codec.DOUBLE.fieldOf("Out").forGetter(Report::out),
            Codec.DOUBLE.fieldOf("Lost").forGetter(Report::lost),
            Codec.INT.fieldOf("Squeezers").forGetter(Report::squeezers),
            Codec.INT.fieldOf("Engines").forGetter(Report::engines),
            Codec.INT.fieldOf("Accumulators").forGetter(Report::accumulators)
        ).apply(i, Report::new));

        Report rounded() {
            return new Report(pylons, Math.round(length), Math.round(in), Math.round(out), Math.round(lost), squeezers,
                engines, accumulators);
        }

        /** Charge moves along the line: something goes in or comes out. */
        public boolean flowing() {
            return in > 0 || out > 0;
        }
    }

    private final Map<BlockPos, Hose> hoses = new LinkedHashMap<>();
    private Report report = Report.NONE;
    /** The flow (SU) at which a hose drips its usual amount. */
    private static final double DRIP_SU = 2048;

    public SlimelinePylonBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.SLIMELINE_PYLON, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    public Collection<Hose> hoses() {
        return hoses.values();
    }

    public @Nullable Hose hose(BlockPos offset) {
        return hoses.get(offset);
    }

    public Report report() {
        return report;
    }

    /** Where the hoses of the pylon at {@code pos} hang from. */
    public static Vec3 socket(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + SOCKET_Y, pos.getZ() + 0.5);
    }

    /** The point {@code t} (0 to 1) along a hose from {@code from} to {@code to}, sagging in the middle. */
    public static Vec3 along(Vec3 from, Vec3 to, double t) {
        double sag = from.distanceTo(to) * SAG;
        return from.lerp(to, t).subtract(0, sag * 4 * t * (1 - t), 0);
    }

    /** Slimeline items a hose of this length takes. */
    public static int cost(double length) {
        return (int) Math.ceil(length / StickyConfig.SLIMELINE_BLOCKS_PER_ITEM);
    }

    // --- hoses (server)

    /** Hangs a hose between two pylons. */
    public static void connect(SlimelinePylonBlockEntity a, SlimelinePylonBlockEntity b) {
        a.hoses.put(b.getBlockPos().subtract(a.getBlockPos()), new Hose(b.getBlockPos().subtract(a.getBlockPos())));
        b.hoses.put(a.getBlockPos().subtract(b.getBlockPos()), new Hose(a.getBlockPos().subtract(b.getBlockPos())));
        a.hosesChanged();
        b.hosesChanged();
    }

    /** Takes the hose between two pylons down. */
    public static void cut(SlimelinePylonBlockEntity a, SlimelinePylonBlockEntity b) {
        a.hoses.remove(b.getBlockPos().subtract(a.getBlockPos()));
        b.hoses.remove(a.getBlockPos().subtract(b.getBlockPos()));
        a.hosesChanged();
        b.hosesChanged();
    }

    private void hosesChanged() {
        setChanged();
        sendData();
        SlimeNetworks.changed(level);
    }

    /** The network tells it what goes through; the client is told when it changed. */
    void report(Report report) {
        Report rounded = report.rounded();
        if (rounded.equals(this.report))
            return;
        this.report = rounded;
        sendData();
    }

    // --- ticking and lifecycle

    @Override
    public void initialize() {
        super.initialize();
        if (level.isClientSide())
            return;
        // a hose whose other end went while this chunk was away goes too
        boolean dropped = hoses.keySet().removeIf(offset -> {
            BlockPos other = worldPosition.offset(offset);
            return level.isLoaded(other) && !(level.getBlockEntity(other) instanceof SlimelinePylonBlockEntity far
                && far.hose(offset.multiply(-1)) != null);
        });
        if (dropped) {
            setChanged();
            sendData();
        }
        SlimeNetworks.changed(level);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide()) {
            drip();
            return;
        }
        // its network settles (and reports to it) even with no accumulator, Squeezer or Engine on the line
        SlimeNetworks.at(level, worldPosition);
    }

    /**
     * Client: while charge goes along its line, ooze drips from the hoses this end draws, anywhere along them:
     * about one drop a second for every 8 blocks of hose at a Squeezer's 2048 SU, from half that to twice as many.
     */
    private void drip() {
        if (!report.flowing())
            return;
        double strength = Math.clamp(Math.max(report.in(), report.out()) / DRIP_SU, 0.5, 2);
        for (Hose hose : hoses.values()) {
            if (!draws(hose) || level.getRandom().nextDouble() >= hose.length() / 160 * strength)
                continue;
            Vec3 at = along(socket(worldPosition), socket(worldPosition.offset(hose.offset())),
                level.getRandom().nextDouble());
            level.addParticle(StickyParticleTypes.OOZE_DRIP, at.x, at.y - 1 / 32.0, at.z, 0, 0, 0);
        }
    }

    /** Whether this end draws (and drips) the hose: the end with the lower position. */
    public boolean draws(Hose hose) {
        return hose.offset().compareTo(BlockPos.ZERO) > 0;
    }

    @Override
    public void invalidate() {
        super.invalidate();
        SlimeNetworks.changed(level);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        super.preRemoveSideEffects(pos, oldState);
        if (level.isClientSide())
            return;
        // the hoses come down with it: their Slimelines drop
        for (Hose hose : new ArrayList<>(hoses.values())) {
            Block.popResource(level, pos, new ItemStack(StickyItems.SLIMELINE, cost(hose.length())));
            BlockPos otherPos = pos.offset(hose.offset());
            if (level.isLoaded(otherPos) && level.getBlockEntity(otherPos) instanceof SlimelinePylonBlockEntity other
                && other.hoses.remove(hose.offset().multiply(-1)) != null)
                other.hosesChanged();
        }
        hoses.clear();
        SlimeNetworks.changed(level);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        AABB box = super.createRenderBoundingBox();
        for (Hose hose : hoses.values())
            box = box.minmax(new AABB(worldPosition.offset(hose.offset()))
                .expandTowards(0, -hose.length() * SAG - 1, 0));
        return box;
    }

    // --- saving and syncing

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (!hoses.isEmpty())
            view.store("Hoses", Hose.CODEC.listOf(), List.copyOf(hoses.values()));
        if (clientPacket)
            view.store("Report", Report.CODEC, report);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        hoses.clear();
        for (Hose hose : view.read("Hoses", Hose.CODEC.listOf()).orElse(List.of()))
            hoses.put(hose.offset(), hose);
        if (clientPacket) {
            report = view.read("Report", Report.CODEC).orElse(Report.NONE);
            invalidateRenderBoundingBox();
        }
    }
}
