package io.github.soryyyn.sticky.ooze;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * An Ooze Well: turned by its shaft it pumps Liquid Slime up on a slime chunk and Liquid Magma in the basalt deltas
 * ({@link OozeSource}), faster the faster it turns, into its {@link OozeTank} for pipes to take. Anywhere else it turns
 * without pumping. A chunk only gives so much: the wells in one share {@link #CHUNK_MB_PER_TICK}, each slowed alike
 * when together they would pump more.
 */
public class OozeWellBlockEntity extends KineticBlockEntity {
    /** Millibuckets a tick per RPM: 16 RPM pumps 1 mB a tick (20 mB a second). */
    public static final float MB_PER_RPM_TICK = 1 / 16f;
    /** What one chunk gives all its wells together: 4 mB a tick, 80 mB a second (one well at 64 RPM). */
    public static final float CHUNK_MB_PER_TICK = 4;

    public final OozeTank tank = new OozeTank(this::tankChanged);
    private OozeSource source = OozeSource.NONE;
    /** How much of its own pace the chunk lets it pump, 0 to 1. */
    private float share = 1;
    private float progress;
    private boolean unsent;

    public OozeWellBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.OOZE_WELL, pos, state);
    }

    /** What is under it, as the server found it. */
    public OozeSource source() {
        return source;
    }

    /** How much of its own pace the chunk lets it pump, 0 to 1. */
    public float share() {
        return share;
    }

    /** How much it would pump alone, in millibuckets a tick. */
    public float demand() {
        return source == OozeSource.NONE ? 0 : Math.abs(getSpeed()) * MB_PER_RPM_TICK;
    }

    /** How much it pumps now, in millibuckets a second. */
    public float rate() {
        return demand() * share * 20;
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
        progress += demand() * share;
        int millibuckets = (int) progress;
        if (millibuckets == 0)
            return;
        progress -= millibuckets;
        tank.pump(source.fluid(), millibuckets * OozeTank.MB);
    }

    /** Works out its share of the chunk; tells clients what it holds now and then, not every tick it pumps. */
    @Override
    public void lazyTick() {
        super.lazyTick();
        if (level == null || level.isClientSide())
            return;
        float wanted = 0;
        for (BlockEntity other : level.getChunkAt(worldPosition).getBlockEntities().values())
            if (other instanceof OozeWellBlockEntity well && !well.isRemoved())
                wanted += well.demand();
        float found = wanted <= CHUNK_MB_PER_TICK ? 1 : CHUNK_MB_PER_TICK / wanted;
        if (Math.abs(found - share) > 0.001f) {
            share = found;
            unsent = true;
        }
        if (unsent) {
            unsent = false;
            sendData();
        }
    }

    private void tankChanged() {
        setChanged();
        unsent = true;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        tank.write(view.child("Tank"));
        view.putFloat("Progress", progress);
        view.putFloat("Share", share);
        // not "Source": the kinetic block entity keeps its source of rotation under that key
        view.putInt("Ooze", source.ordinal());
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        view.child("Tank").ifPresent(tank::read);
        progress = view.getFloatOr("Progress", 0);
        share = view.getFloatOr("Share", 1);
        OozeSource[] sources = OozeSource.values();
        source = sources[Math.clamp(view.getIntOr("Ooze", 0), 0, sources.length - 1)];
    }
}
