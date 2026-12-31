package io.github.soryyyn.elsewhere.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.api.connectivity.ConnectivityHandler;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.foundation.blockEntity.IMultiBlockEntityContainer;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * A block of a Vacuum Tank. Side by side they join into one tank as Create's Fluid Tanks do: square, 1 to 3 wide, and as
 * tall as a fluid tank may be. Each block adds {@link #SIZE}, so a bigger tank holds more, not stronger vacuum. The
 * tank's controller, its lowest north-west block, holds all of it, and every block of it passes what
 * lines, pumps and engines ask of it on to the controller. Tanks that join add up what they hold, and those that hold vacuum of
 * different strength don't join; a block that leaves the tank, split off or mined, takes its share. Mined, its item keeps that share,
 * and does not stack.
 */
public class VacuumTankBlockEntity extends SmartBlockEntity implements PressureHolder, IMultiBlockEntityContainer {
    public static final int SIZE = 8;
    public static final int MAX_WIDTH = 3;
    static final String SHARE = "Share";
    private static final String PRESSURE = "Pressure";
    /** The whole tank's on its controller. Any other block holds some only while it leaves a tank or joins one. */
    private final Held held = new Held();
    /** How much it held when it last told the players near it. */
    private double told;
    private @Nullable BlockPos controller, lastKnownPos;
    private boolean updateConnectivity;
    private int width = 1, height = 1;

    public VacuumTankBlockEntity(BlockPos pos, BlockState state) {
        this(PressureBlocks.VACUUM_TANK_ENTITY, pos, state);
    }

    protected VacuumTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    public Held held() {
        return held;
    }

    @Override
    public float size() {
        VacuumTankBlockEntity tank = getControllerBE();
        return tank == null ? 0 : SIZE * tank.blocks();
    }

    @Override
    public PressureHolder vessel() {
        VacuumTankBlockEntity tank = getControllerBE();
        return tank == null ? this : tank;
    }

    /** How many blocks the tank has, on its controller. */
    public int blocks() {
        return width * width * height;
    }

    /** What this block holds of what its tank holds: all of it on its own. */
    private Held share() {
        VacuumTankBlockEntity tank = getControllerBE();
        return tank == null ? held : tank.held.times(1D / tank.blocks());
    }

    /** Its controller if that is loaded. Saving asks for it, and a chunk that loads another while it unloads is lost. */
    private @Nullable VacuumTankBlockEntity loadedController() {
        if (isController())
            return this;
        LevelChunk chunk = level == null ? null : level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(controller.getX()),
            SectionPos.blockToSectionCoord(controller.getZ()));
        return chunk != null && chunk.getBlockEntity(controller) instanceof VacuumTankBlockEntity tank ? tank : null;
    }

    void queueConnectivity() {
        updateConnectivity = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        if (lastKnownPos == null)
            lastKnownPos = worldPosition;
        else if (!lastKnownPos.equals(worldPosition)) {
            removeController(true);
            lastKnownPos = worldPosition;
            return;
        }
        if (!isController() && level.isLoaded(controller) && getControllerBE() == null)
            removeController(true);
        if (updateConnectivity) {
            updateConnectivity = false;
            if (isController())
                ConnectivityHandler.formMulti(this);
        }
        BlockState state = getBlockState();
        int dial = PressureHolder.dial(full());
        if (state.getValue(VacuumTankBlock.DIAL) != dial)
            level.setBlock(worldPosition, state.setValue(VacuumTankBlock.DIAL, dial), Block.UPDATE_CLIENTS);
        if (level.getGameTime() % 10 == 0 && held.amount() != told) {
            told = held.amount();
            sendData();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        VacuumTankBlockEntity tank = getControllerBE();
        if (tank != null)
            tank.spread();
        super.preRemoveSideEffects(pos, oldState);
        level.removeBlockEntity(pos);
        ConnectivityHandler.splitMulti(this);
        controller = null;
        width = 1;
        height = 1;
    }

    /** Gives every block of the tank the same share of what it holds, before it comes apart. */
    private void spread() {
        List<VacuumTankBlockEntity> parts = new ArrayList<>();
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                for (int z = 0; z < width; z++)
                    if (ConnectivityHandler.partAt(getType(), level, worldPosition.offset(x, y, z)) instanceof VacuumTankBlockEntity part
                        && part.getController().equals(worldPosition))
                        parts.add(part);
        if (parts.size() < 2)
            return;
        Held all = new Held();
        for (VacuumTankBlockEntity part : parts)
            all.addAll(part.held);
        Held share = all.times(1D / parts.size());
        for (VacuumTankBlockEntity part : parts) {
            part.held.clear();
            part.held.addAll(share);
            part.setChanged();
        }
    }

    @Override
    public BlockPos getController() {
        return isController() ? worldPosition : controller;
    }

    @SuppressWarnings("unchecked")
    @Override
    public @Nullable VacuumTankBlockEntity getControllerBE() {
        if (isController() || !hasLevel())
            return this;
        return level.getBlockEntity(controller) instanceof VacuumTankBlockEntity tank ? tank : null;
    }

    @Override
    public boolean isController() {
        return controller == null || controller.equals(worldPosition);
    }

    /** Joining a tank, it hands what it held to the tank's controller. */
    @Override
    public void setController(BlockPos pos) {
        if (level.isClientSide() && !isVirtual() || pos.equals(controller))
            return;
        controller = pos;
        if (!isController() && level.getBlockEntity(pos) instanceof VacuumTankBlockEntity tank) {
            tank.held.addAll(held);
            tank.setChanged();
            held.clear();
        }
        setChanged();
        sendData();
    }

    @Override
    public void removeController(boolean keepContents) {
        if (level.isClientSide())
            return;
        if (isController())
            spread();
        updateConnectivity = true;
        controller = null;
        width = 1;
        height = 1;
        invalidateRenderBoundingBox();
        BlockState state = getBlockState();
        if (state.getBlock() instanceof VacuumTankBlock)
            level.setBlock(worldPosition, state.setValue(VacuumTankBlock.TOP, true).setValue(VacuumTankBlock.BOTTOM, true)
                .setValue(VacuumTankBlock.SHAPE, VacuumTankBlock.Shape.SINGLE), Block.UPDATE_CLIENTS | Block.UPDATE_INVISIBLE | Block.UPDATE_KNOWN_SHAPE);
        setChanged();
        sendData();
    }

    @Override
    public void notifyMultiUpdated() {
        BlockState state = getBlockState();
        if (state.getBlock() instanceof VacuumTankBlock) {
            BlockPos origin = getController();
            state = state.setValue(VacuumTankBlock.BOTTOM, origin.getY() == worldPosition.getY())
                .setValue(VacuumTankBlock.TOP, origin.getY() + height - 1 == worldPosition.getY())
                .setValue(VacuumTankBlock.SHAPE, VacuumTankBlock.Shape.at(worldPosition.getX() - origin.getX(), worldPosition.getZ() - origin.getZ(), width));
            level.setBlock(worldPosition, state, Block.UPDATE_CLIENTS | Block.UPDATE_INVISIBLE);
        }
        invalidateRenderBoundingBox();
        setChanged();
        sendData();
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
    public Direction.Axis getMainConnectionAxis() {
        return Direction.Axis.Y;
    }

    @Override
    public int getMaxLength(Direction.Axis longAxis, int width) {
        return longAxis == Direction.Axis.Y ? FluidTankBlockEntity.getMaxHeight() : MAX_WIDTH;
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
        return isController() ? super.createRenderBoundingBox().expandTowards(width - 1, height - 1, width - 1) : super.createRenderBoundingBox();
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, PRESSURE);
        VacuumTankBlockEntity tank = clientPacket ? null : loadedController();
        if (tank != null)
            tank.held.times(1D / tank.blocks()).write(view, SHARE);
        if (updateConnectivity)
            view.putBoolean("Uninitialized", true);
        if (lastKnownPos != null)
            view.store("LastKnownPos", BlockPos.CODEC, lastKnownPos);
        if (!isController())
            view.store("Controller", BlockPos.CODEC, controller);
        else {
            view.putInt("Width", width);
            view.putInt("Height", height);
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        BlockPos controllerBefore = controller;
        int widthBefore = width, heightBefore = height;
        updateConnectivity = view.getBooleanOr("Uninitialized", false);
        lastKnownPos = view.read("LastKnownPos", BlockPos.CODEC).orElse(null);
        controller = view.read("Controller", BlockPos.CODEC).orElse(null);
        width = isController() ? view.getIntOr("Width", 1) : 1;
        height = isController() ? view.getIntOr("Height", 1) : 1;
        held.read(view, PRESSURE, Held.STRONGEST, SIZE * blocks() * PER_SIZE);
        // Create sets a tank it turned on its side down as single blocks, and only one of them held it all
        if (level instanceof ServerLevel && lastKnownPos != null && !lastKnownPos.equals(worldPosition)) {
            held.read(view, SHARE, Held.STRONGEST, SIZE * PER_SIZE);
            controller = null;
            width = 1;
            height = 1;
        }
        if (!Objects.equals(controllerBefore, controller) || widthBefore != width || heightBefore != height)
            invalidateRenderBoundingBox();
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        held.read(components, ElsewhereDataComponents.STORED_PRESSURE, Held.STRONGEST, SIZE * PER_SIZE);
        // what isn't read here stays on the block, and an emptied tank would never stack again
        components.get(DataComponents.MAX_STACK_SIZE);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        Held share = share();
        share.write(components);
        if (!share.isEmpty())
            components.set(DataComponents.MAX_STACK_SIZE, 1);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        Held.discard(output, PRESSURE);
        Held.discard(output, SHARE);
    }
}
