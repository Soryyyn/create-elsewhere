package io.github.soryyyn.sticky.slimeline;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.api.connectivity.ConnectivityHandler;
import com.zurrtum.create.foundation.blockEntity.IMultiBlockEntityContainer;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Slime squashed to store rotation: blocks that join like Create's fluid tanks, up to {@link #MAX_WIDTH} wide and
 * {@link #MAX_HEIGHT} high. Squeezers charge it and Ooze Engines draw from it, on it or through a Slimeline (its
 * {@link SlimeNetwork} settles both at the end of each tick). The charge, in SU-ticks, stays until it is used. The controller holds it; when the blocks part, each keeps its share,
 * so breaking one loses only what that block held.
 */
public class SlimeAccumulatorBlockEntity extends SmartBlockEntity implements IMultiBlockEntityContainer {
    public static final int MAX_WIDTH = 3;
    public static final int MAX_HEIGHT = 6;
    private static final int SYNC_TICKS = 10;

    private @Nullable BlockPos controller;
    private @Nullable BlockPos lastKnownPos;
    private boolean updateConnectivity;
    private int width = 1;
    private int height = 1;
    /** SU-ticks: the whole accumulator's on the controller, a block's own share on a part that stands alone. */
    private double charge;
    /** The controller's fill (0..1), handed to each block when they part (see {@link #setExtraData}). */
    private @Nullable Float share;

    // the controller's last tick, for the engines and the goggles
    private double inputThisTick;
    private double outputThisTick;
    private double lastInput;
    private double lastOutput;
    private long settledAt = -1;
    private boolean recharging;
    private int syncCooldown;
    private boolean changed;
    /** Client: the fill drawn, last tick's and this tick's, easing after the synced charge. */
    private float shownBefore;
    private float shown = -1;

    public SlimeAccumulatorBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.SLIME_ACCUMULATOR, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    // --- charge, on the controller

    /** The accumulator whose controller this block belongs to, or null while it is not formed yet. */
    public @Nullable SlimeAccumulatorBlockEntity controllerAccumulator() {
        return getControllerBE();
    }

    /** What it holds when full, in SU-ticks. */
    public double capacity() {
        return StickyConfig.ACCUMULATOR_BLOCK_CHARGE * width * width * height;
    }

    /** What it gives at most, in SU, shared by the engines on it. */
    public double maxOutput() {
        return StickyConfig.ACCUMULATOR_OUTPUT_PER_FLOOR_BLOCK * width * width;
    }

    public double charge() {
        return charge;
    }

    public double fill() {
        return Math.min(1, charge / capacity());
    }

    public boolean full() {
        return charge >= capacity() - 1e-6;
    }

    /** Run empty: gives only what comes in until it is charged to {@link StickyConfig#ACCUMULATOR_RESTART_FRACTION}. */
    public boolean recharging() {
        return recharging;
    }

    /** SU going in last tick, from the Squeezers (after the hose's loss). */
    public double lastInput() {
        return lastInput;
    }

    /** SU going out last tick, to the Ooze Engines (before the hose's loss). */
    public double lastOutput() {
        return lastOutput;
    }

    /** What it can give the Ooze Engines a tick: its output, or run empty only what came in last tick. */
    public double offer() {
        return recharging ? lastInput : maxOutput();
    }

    /** What it can still give this tick: up to its output, or run empty what came in this tick. */
    double canGive() {
        return Math.max(0, (recharging ? inputThisTick : maxOutput()) - outputThisTick);
    }

    /** Every block of it, the controller's first. */
    public List<BlockPos> blocks() {
        List<BlockPos> blocks = new java.util.ArrayList<>();
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                for (int z = 0; z < width; z++)
                    blocks.add(worldPosition.offset(x, y, z));
        return blocks;
    }

    /** Server: a Squeezer pushes in this much SU this tick; returns what fitted. */
    public double charge(double su) {
        double added = Math.max(0, Math.min(su, capacity() - charge));
        charge += added;
        inputThisTick += added;
        changed |= added > 0;
        return added;
    }

    /** Server: an Ooze Engine takes this much SU this tick; returns what it got. */
    public double draw(double su) {
        double taken = Math.max(0, Math.min(su, charge));
        charge -= taken;
        outputThisTick += taken;
        changed |= taken > 0;
        if (charge <= 1e-6) {
            charge = 0;
            recharging = true;
        }
        return taken;
    }

    /** Client: the fill to draw, 0 (empty) to 1 (full). */
    public float shownFill(float partialTick) {
        return shownBefore + (shown - shownBefore) * partialTick;
    }

    // --- ticking

    @Override
    public void initialize() {
        super.initialize();
        sendData();
        if (level.isClientSide())
            invalidateRenderBoundingBox();
        else
            SlimeNetworks.changed(level);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        SlimeNetworks.changed(level);
    }

    @Override
    public void tick() {
        super.tick();
        if (lastKnownPos == null) {
            lastKnownPos = getBlockPos();
        } else if (!lastKnownPos.equals(worldPosition) && worldPosition != null) {
            removeController(true);
            lastKnownPos = worldPosition;
            return;
        }
        if (updateConnectivity)
            updateConnectivity();
        if (!isController())
            return;
        if (level.isClientSide()) {
            float target = (float) fill();
            if (shown < 0)
                shown = target;
            shownBefore = shown;
            shown += (target - shown) * 0.25f;
            return;
        }
        // its network settles it at the end of the tick
        SlimeNetworks.at(level, worldPosition);
    }

    /** Server, from its network at the end of each tick: this tick's flow becomes last tick's. */
    void endTick(long now) {
        if (settledAt == now)
            return;
        settledAt = now;
        boolean flowed = (lastInput > 0) != (inputThisTick > 0) || (lastOutput > 0) != (outputThisTick > 0);
        lastInput = inputThisTick;
        lastOutput = outputThisTick;
        inputThisTick = 0;
        outputThisTick = 0;
        // empty (new, or never drawn from) counts as run empty: it gives only what comes in, so an Engine with
        // nothing to give stands still
        if (!recharging && charge <= 1e-6) {
            charge = 0;
            recharging = true;
            flowed = true;
        }
        if (recharging && fill() >= StickyConfig.ACCUMULATOR_RESTART_FRACTION) {
            recharging = false;
            flowed = true;
        }
        if (changed)
            setChanged();
        if (syncCooldown > 0)
            syncCooldown--;
        if (flowed || changed && syncCooldown <= 0) {
            changed = false;
            syncCooldown = SYNC_TICKS;
            sendData();
        }
    }

    void updateConnectivity() {
        updateConnectivity = false;
        if (level.isClientSide() || !isController())
            return;
        ConnectivityHandler.formMulti(this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        super.preRemoveSideEffects(pos, oldState);
        // the controller is gone before its blocks ask it for their share: hand it out now
        if (isController())
            handOutShares();
        level.removeBlockEntity(pos);
        ConnectivityHandler.splitMulti(this);
    }

    /** The controller gives every block of it the share it holds, as when the blocks part. */
    private void handOutShares() {
        float fill = (float) fill();
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                for (int z = 0; z < width; z++) {
                    BlockPos at = worldPosition.offset(x, y, z);
                    if (level.getBlockEntity(at) instanceof SlimeAccumulatorBlockEntity part
                        && worldPosition.equals(part.getController()) && part != this) {
                        part.charge = fill * StickyConfig.ACCUMULATOR_BLOCK_CHARGE;
                        part.setChanged();
                    }
                }
        charge = fill * StickyConfig.ACCUMULATOR_BLOCK_CHARGE;
    }

    // --- the multiblock (as Create's item vault and fluid tank)

    @Override
    public BlockPos getController() {
        return isController() ? worldPosition : controller;
    }

    @Override
    @SuppressWarnings("unchecked")
    public @Nullable SlimeAccumulatorBlockEntity getControllerBE() {
        if (isController())
            return this;
        BlockEntity be = level.getBlockEntity(controller);
        return be instanceof SlimeAccumulatorBlockEntity accumulator ? accumulator : null;
    }

    @Override
    public boolean isController() {
        return controller == null || worldPosition.getX() == controller.getX()
            && worldPosition.getY() == controller.getY() && worldPosition.getZ() == controller.getZ();
    }

    @Override
    public void setController(BlockPos pos) {
        if (level.isClientSide() && !isVirtual())
            return;
        if (pos.equals(controller))
            return;
        // a block joining another's accumulator brings its charge along
        if (isController() && !pos.equals(worldPosition) && charge > 0
            && level.getBlockEntity(pos) instanceof SlimeAccumulatorBlockEntity joined) {
            joined.charge += charge;
            joined.setChanged();
            charge = 0;
        }
        controller = pos;
        setChanged();
        sendData();
        SlimeNetworks.changed(level);
    }

    @Override
    public void removeController(boolean keepContents) {
        if (level.isClientSide())
            return;
        // split: each block takes its share of the fill; moved by a contraption (no share): the controller keeps it
        // all, and hands it on when the blocks join up again
        if (share != null)
            charge = share * StickyConfig.ACCUMULATOR_BLOCK_CHARGE;
        else if (!keepContents)
            charge = Math.min(charge, StickyConfig.ACCUMULATOR_BLOCK_CHARGE);
        share = null;
        updateConnectivity = true;
        controller = null;
        width = 1;
        height = 1;
        recharging = false;
        setChanged();
        sendData();
        SlimeNetworks.changed(level);
    }

    @Override
    public void setExtraData(@Nullable Object data) {
        share = data instanceof Float fill ? fill : null;
    }

    @Override
    public @Nullable Object getExtraData() {
        return isController() ? (float) fill() : null;
    }

    @Override
    public @Nullable BlockPos getLastKnownPos() {
        return lastKnownPos;
    }

    @Override
    public void preventConnectivityUpdate() {
        updateConnectivity = false;
    }

    @Override
    public void notifyMultiUpdated() {
        share = null;
        if (isController())
            charge = Math.min(charge, capacity());
        setChanged();
        sendData();
        SlimeNetworks.changed(level);
    }

    @Override
    public Direction.Axis getMainConnectionAxis() {
        return Direction.Axis.Y;
    }

    @Override
    public int getMaxLength(Direction.Axis longAxis, int width) {
        return longAxis == Direction.Axis.Y ? MAX_HEIGHT : MAX_WIDTH;
    }

    @Override
    public int getMaxWidth() {
        return MAX_WIDTH;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void setHeight(int height) {
        this.height = height;
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public void setWidth(int width) {
        this.width = width;
    }

    @Override
    protected AABB createRenderBoundingBox() {
        if (isController())
            return super.createRenderBoundingBox().expandTowards(width - 1, height - 1, width - 1);
        return super.createRenderBoundingBox();
    }

    // --- saving and syncing

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        if (updateConnectivity)
            view.putBoolean("Uninitialized", true);
        if (lastKnownPos != null)
            view.store("LastKnownPos", BlockPos.CODEC, lastKnownPos);
        if (isController()) {
            view.putInt("Size", width);
            view.putInt("Height", height);
        } else {
            view.store("Controller", BlockPos.CODEC, controller);
        }
        view.putDouble("Charge", charge);
        if (clientPacket) {
            view.putDouble("In", lastInput);
            view.putDouble("Out", lastOutput);
            view.putBoolean("Recharging", recharging);
        } else if (recharging) {
            view.putBoolean("Recharging", true);
        }
        super.write(view, clientPacket);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        BlockPos controllerBefore = controller;
        int widthBefore = width;
        int heightBefore = height;
        updateConnectivity = view.getBooleanOr("Uninitialized", false);
        lastKnownPos = view.read("LastKnownPos", BlockPos.CODEC).orElse(null);
        controller = view.read("Controller", BlockPos.CODEC).orElse(null);
        if (isController()) {
            width = Math.max(1, view.getIntOr("Size", 1));
            height = Math.max(1, view.getIntOr("Height", 1));
        }
        charge = view.getDoubleOr("Charge", 0);
        recharging = view.getBooleanOr("Recharging", false);
        if (!clientPacket)
            return;
        lastInput = view.getDoubleOr("In", 0);
        lastOutput = view.getDoubleOr("Out", 0);
        boolean newController = controllerBefore == null ? controller != null : !controllerBefore.equals(controller);
        if (hasLevel() && (newController || widthBefore != width || heightBefore != height)) {
            level.setBlocksDirty(getBlockPos(), Blocks.AIR.defaultBlockState(), getBlockState());
            invalidateRenderBoundingBox();
        }
    }

    /** The controller of the accumulator a Squeezer or Ooze Engine facing this way at {@code pos} sits on, or null. */
    public static @Nullable SlimeAccumulatorBlockEntity behind(Level level, BlockPos pos, Direction facing) {
        if (level.getBlockEntity(pos.relative(facing.getOpposite())) instanceof SlimeAccumulatorBlockEntity part)
            return part.controllerAccumulator();
        return null;
    }
}
