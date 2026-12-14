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
 * ends, with the ooze in it) and joins the Slime Accumulators it touches. It shows what its network carries.
 */
public class SlimelinePylonBlockEntity extends SmartBlockEntity {
    /** How high above the block's bottom the hoses hang from (the middle of the socket on top). */
    public static final double SOCKET_Y = 14.5 / 16;
    /** How far a hose sags in its middle, for each block of its length. */
    public static final double SAG = 0.03;
    private static final int SYNC_TICKS = 10;

    /** A hose to another pylon. */
    public static final class Hose {
        private final BlockPos offset;
        private int ooze;
        /** The ooze came in at this end (it fills from here). */
        private boolean fromHere;

        Hose(BlockPos offset, int ooze, boolean fromHere) {
            this.offset = offset;
            this.ooze = ooze;
            this.fromHere = fromHere;
        }

        /** Where the other pylon is, from this one. */
        public BlockPos offset() {
            return offset;
        }

        /** Mysterious Ooze in it, in mB. */
        public int ooze() {
            return ooze;
        }

        public boolean fromHere() {
            return fromHere;
        }

        /** Its length in blocks, straight from socket to socket. */
        public double length() {
            return Math.sqrt(offset.distSqr(BlockPos.ZERO));
        }

        /** The ooze it takes to fill. */
        public int needed() {
            return (int) Math.ceil(length() * StickyConfig.SLIMELINE_MB_PER_BLOCK);
        }

        public boolean full() {
            return ooze >= needed();
        }

        public float fill() {
            return Math.min(1, ooze / (float) needed());
        }
    }

    private record HoseData(BlockPos offset, int ooze, boolean fromHere) {
        static final Codec<HoseData> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockPos.CODEC.fieldOf("Offset").forGetter(HoseData::offset),
            Codec.INT.optionalFieldOf("Ooze", 0).forGetter(HoseData::ooze),
            Codec.BOOL.optionalFieldOf("FromHere", false).forGetter(HoseData::fromHere)
        ).apply(i, HoseData::new));
    }

    /** What the pylon's network carries, for the goggles (SU are rounded). */
    public record Report(int pylons, double length, double in, double out, double lost, int toFill, boolean ooze,
        int squeezers, int engines, int accumulators) {
        static final Report NONE = new Report(1, 0, 0, 0, 0, 0, false, 0, 0, 0);
        static final Codec<Report> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("Pylons").forGetter(Report::pylons),
            Codec.DOUBLE.fieldOf("Length").forGetter(Report::length),
            Codec.DOUBLE.fieldOf("In").forGetter(Report::in),
            Codec.DOUBLE.fieldOf("Out").forGetter(Report::out),
            Codec.DOUBLE.fieldOf("Lost").forGetter(Report::lost),
            Codec.INT.fieldOf("ToFill").forGetter(Report::toFill),
            Codec.BOOL.fieldOf("Ooze").forGetter(Report::ooze),
            Codec.INT.fieldOf("Squeezers").forGetter(Report::squeezers),
            Codec.INT.fieldOf("Engines").forGetter(Report::engines),
            Codec.INT.fieldOf("Accumulators").forGetter(Report::accumulators)
        ).apply(i, Report::new));

        Report rounded() {
            return new Report(pylons, Math.round(length), Math.round(in), Math.round(out), Math.round(lost), toFill,
                ooze, squeezers, engines, accumulators);
        }

        /** The ooze moves: something goes in or comes out. */
        public boolean flowing() {
            return in > 0 || out > 0;
        }
    }

    private final Map<BlockPos, Hose> hoses = new LinkedHashMap<>();
    private Report report = Report.NONE;
    /** The flow (SU) at which a hose drips its usual amount. */
    private static final double DRIP_SU = 2048;
    private boolean syncPending;
    private int syncCooldown;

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
        a.hoses.put(b.getBlockPos().subtract(a.getBlockPos()), new Hose(b.getBlockPos().subtract(a.getBlockPos()), 0,
            false));
        b.hoses.put(a.getBlockPos().subtract(b.getBlockPos()), new Hose(a.getBlockPos().subtract(b.getBlockPos()), 0,
            false));
        a.hosesChanged();
        b.hosesChanged();
    }

    /** Takes the hose between two pylons down (its ooze is lost). */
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

    /**
     * A Squeezer presses up to {@code mb} of Mysterious Ooze into the hose at {@code offset} from here; returns what
     * went in. Both ends keep it; once it is full, it carries.
     */
    public int fill(BlockPos offset, int mb) {
        Hose hose = hoses.get(offset);
        if (hose == null || hose.full()
            || !(level.getBlockEntity(worldPosition.offset(offset)) instanceof SlimelinePylonBlockEntity other))
            return 0;
        Hose back = other.hoses.get(offset.multiply(-1));
        if (back == null)
            return 0;
        int added = Math.min(mb, hose.needed() - hose.ooze);
        if (hose.ooze == 0 && back.ooze == 0) {
            hose.fromHere = true;
            back.fromHere = false;
        }
        hose.ooze += added;
        back.ooze = hose.ooze;
        setChanged();
        other.setChanged();
        if (hose.full()) {
            sendData();
            other.sendData();
            SlimeNetworks.changed(level);
        } else {
            syncPending = true;
            other.syncPending = true;
        }
        return added;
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
        if (syncCooldown > 0)
            syncCooldown--;
        if (syncPending && syncCooldown <= 0) {
            syncPending = false;
            syncCooldown = SYNC_TICKS;
            sendData();
        }
    }

    /**
     * Client: while charge goes along its line, ooze drips from the full hoses this end draws, anywhere along them:
     * about one drop a second for every 8 blocks of hose at a Squeezer's 2048 SU, from half that to twice as many.
     */
    private void drip() {
        if (!report.flowing())
            return;
        double strength = Math.clamp(Math.max(report.in(), report.out()) / DRIP_SU, 0.5, 2);
        for (Hose hose : hoses.values()) {
            if (!draws(hose) || !hose.full() || level.getRandom().nextDouble() >= hose.length() / 160 * strength)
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
        // the hoses come down with it: their Slimelines drop, their ooze is lost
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
            view.store("Hoses", HoseData.CODEC.listOf(), hoses.values().stream()
                .map(hose -> new HoseData(hose.offset, hose.ooze, hose.fromHere)).toList());
        if (clientPacket)
            view.store("Report", Report.CODEC, report);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        hoses.clear();
        for (HoseData data : view.read("Hoses", HoseData.CODEC.listOf()).orElse(List.of()))
            hoses.put(data.offset(), new Hose(data.offset(), data.ooze(), data.fromHere()));
        if (clientPacket) {
            report = view.read("Report", Report.CODEC).orElse(Report.NONE);
            invalidateRenderBoundingBox();
        }
    }
}
