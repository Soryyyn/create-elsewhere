package io.github.soryyyn.sticky.ooze;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * An Ooze Well: a pumpjack turned by a shaft that pumps Liquid Slime up on a slime chunk and Liquid Magma in the basalt
 * deltas ({@link OozeSource}), faster the faster it turns, into its {@link OozeTank} for pumps and pipes to take.
 * Anywhere else it turns without pumping.
 */
public class OozeWellBlockEntity extends KineticBlockEntity {
    /** Millibuckets a tick per RPM: 16 RPM pumps 1 mB a tick (20 mB a second), 256 RPM 16 (320 mB a second). */
    public static final float MB_PER_RPM_TICK = 1 / 16f;

    public final OozeTank tank = new OozeTank(this::tankChanged);
    private OozeSource source = OozeSource.NONE;
    private float progress;
    private boolean unsent;

    public OozeWellBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.OOZE_WELL, pos, state);
    }

    /** The beam swings over all 3 blocks and a block up. */
    @Override
    protected net.minecraft.world.phys.AABB createRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition).inflate(2, 0, 2).expandTowards(0, 1, 0);
    }

    /** What is under it, as the server found it. */
    public OozeSource source() {
        return source;
    }

    /** How much it pumps now, in millibuckets a second. */
    public float rate() {
        return source == OozeSource.NONE ? 0 : Math.abs(getSpeed()) * MB_PER_RPM_TICK * 20;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level instanceof ServerLevel server) {
            OozeSource found = OozeSource.at(server, worldPosition);
            if (found != source) {
                source = found;
                notifyUpdate();
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide() || source.fluid() == null || getSpeed() == 0)
            return;
        progress += Math.abs(getSpeed()) * MB_PER_RPM_TICK;
        int millibuckets = (int) progress;
        if (millibuckets == 0)
            return;
        progress -= millibuckets;
        tank.pump(source.fluid(), millibuckets * OozeTank.MB);
    }

    private void tankChanged() {
        setChanged();
        unsent = true;
    }

    /** Tells clients what it holds now and then, not every tick it pumps. */
    @Override
    public void lazyTick() {
        super.lazyTick();
        if (unsent && level != null && !level.isClientSide()) {
            unsent = false;
            sendData();
        }
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        tank.write(view.child("Tank"));
        view.putFloat("Progress", progress);
        view.putInt("Ooze", source.ordinal());
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        view.child("Tank").ifPresent(tank::read);
        progress = view.getFloatOr("Progress", 0);
        OozeSource[] sources = OozeSource.values();
        source = sources[Math.clamp(view.getIntOr("Ooze", 0), 0, sources.length - 1)];
    }
}
