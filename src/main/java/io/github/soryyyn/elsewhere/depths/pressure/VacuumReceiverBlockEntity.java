package io.github.soryyyn.elsewhere.depths.pressure;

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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * A vacuum receiver. Receivers side by side join into one tank as Create's Fluid Tanks do: square, 1 to 3 wide, and as
 * tall as a fluid tank may be. Each block adds {@link #SIZE}, so a bigger tank holds more, it does not pull harder. The
 * tank's controller, its lowest north-west block, holds the whole tank's pressure, and every block of it passes what
 * lines, pumps and engines ask of it on to the controller. Tanks that join add up what they hold; a block that leaves
 * the tank, split off or mined, takes its share, so the atm stays. Mined, its item keeps that share.
 */
public class VacuumReceiverBlockEntity extends SmartBlockEntity implements PressureHolder, IMultiBlockEntityContainer {
    public static final int SIZE = 8;
    public static final int MAX_WIDTH = 3;
    private static final String PRESSURE = "Pressure", SHARE = "Share";
    /**
     * The whole tank's on its controller. Any other block holds some only while it leaves a tank or joins one. A float is too
     * coarse for a big tank: what a slow pump moves a tick would be rounded away beside the thousands it holds.
     */
    private double pressure;
    private @Nullable BlockPos controller, lastKnownPos;
    private boolean changed, updateConnectivity;
    private int width = 1, height = 1;

    public VacuumReceiverBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_RECEIVER_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    public float pressure() {
        VacuumReceiverBlockEntity tank = getControllerBE();
        return tank == null ? 0 : (float) tank.pressure;
    }

    @Override
    public float size() {
        VacuumReceiverBlockEntity tank = getControllerBE();
        return tank == null ? 0 : SIZE * tank.blocks();
    }

    @Override
    public PressureHolder vessel() {
        VacuumReceiverBlockEntity tank = getControllerBE();
        return tank == null ? this : tank;
    }

    /** How many blocks the tank has, on its controller. */
    public int blocks() {
        return width * width * height;
    }

    @Override
    public float fill(float most, boolean simulate) {
        VacuumReceiverBlockEntity tank = getControllerBE();
        if (tank == null)
            return 0;
        float taken = Math.max(0, Math.min(most, (float) (tank.capacity() - tank.pressure)));
        if (!simulate && taken > 0) {
            tank.pressure = Math.min(tank.capacity(), tank.pressure + taken);
            tank.changed = true;
            tank.setChanged();
        }
        return taken;
    }

    @Override
    public float drain(float most, boolean simulate) {
        VacuumReceiverBlockEntity tank = getControllerBE();
        if (tank == null)
            return 0;
        float given = Math.max(0, Math.min(most, (float) tank.pressure));
        if (!simulate && given > 0) {
            tank.pressure = Math.max(0, tank.pressure - given);
            tank.changed = true;
            tank.setChanged();
        }
        return given;
    }

    /** What this block holds of its tank's pressure: all of it on its own. */
    private float share() {
        VacuumReceiverBlockEntity tank = getControllerBE();
        return (float) (tank == null ? pressure : tank.pressure / tank.blocks());
    }

    /** Its controller if that is loaded. Saving asks for it, and a chunk that loads another while it unloads is lost. */
    private @Nullable VacuumReceiverBlockEntity loadedController() {
        if (isController())
            return this;
        LevelChunk chunk = level == null ? null : level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(controller.getX()),
            SectionPos.blockToSectionCoord(controller.getZ()));
        return chunk != null && chunk.getBlockEntity(controller) instanceof VacuumReceiverBlockEntity tank ? tank : null;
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
        int needle = PressureHolder.needle(atm());
        if (state.getValue(VacuumReceiverBlock.ATM) != needle)
            level.setBlock(worldPosition, state.setValue(VacuumReceiverBlock.ATM, needle), Block.UPDATE_CLIENTS);
        if (changed && level.getGameTime() % 10 == 0) {
            changed = false;
            sendData();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        VacuumReceiverBlockEntity tank = getControllerBE();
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
        List<VacuumReceiverBlockEntity> parts = new ArrayList<>();
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                for (int z = 0; z < width; z++)
                    if (ConnectivityHandler.partAt(getType(), level, worldPosition.offset(x, y, z)) instanceof VacuumReceiverBlockEntity part
                        && part.getController().equals(worldPosition))
                        parts.add(part);
        if (parts.size() < 2)
            return;
        double total = 0;
        for (VacuumReceiverBlockEntity part : parts)
            total += part.pressure;
        for (VacuumReceiverBlockEntity part : parts) {
            part.pressure = total / parts.size();
            part.changed = true;
            part.setChanged();
        }
    }

    @Override
    public BlockPos getController() {
        return isController() ? worldPosition : controller;
    }

    @SuppressWarnings("unchecked")
    @Override
    public @Nullable VacuumReceiverBlockEntity getControllerBE() {
        if (isController() || !hasLevel())
            return this;
        return level.getBlockEntity(controller) instanceof VacuumReceiverBlockEntity tank ? tank : null;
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
        if (!isController() && pressure != 0 && level.getBlockEntity(pos) instanceof VacuumReceiverBlockEntity tank) {
            tank.pressure += pressure;
            tank.changed = true;
            tank.setChanged();
            pressure = 0;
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
        if (state.getBlock() instanceof VacuumReceiverBlock)
            level.setBlock(worldPosition, state.setValue(VacuumReceiverBlock.TOP, true).setValue(VacuumReceiverBlock.BOTTOM, true)
                .setValue(VacuumReceiverBlock.SHAPE, VacuumReceiverBlock.Shape.SINGLE), Block.UPDATE_CLIENTS | Block.UPDATE_INVISIBLE | Block.UPDATE_KNOWN_SHAPE);
        setChanged();
        sendData();
    }

    @Override
    public void notifyMultiUpdated() {
        BlockState state = getBlockState();
        if (state.getBlock() instanceof VacuumReceiverBlock) {
            BlockPos origin = getController();
            state = state.setValue(VacuumReceiverBlock.BOTTOM, origin.getY() == worldPosition.getY())
                .setValue(VacuumReceiverBlock.TOP, origin.getY() + height - 1 == worldPosition.getY())
                .setValue(VacuumReceiverBlock.SHAPE, VacuumReceiverBlock.Shape.at(worldPosition.getX() - origin.getX(), worldPosition.getZ() - origin.getZ(), width));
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
        view.putDouble(PRESSURE, pressure);
        VacuumReceiverBlockEntity tank = clientPacket ? null : loadedController();
        if (tank != null)
            view.putDouble(SHARE, tank.pressure / tank.blocks());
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
        pressure = view.getDoubleOr(PRESSURE, 0);
        updateConnectivity = view.getBooleanOr("Uninitialized", false);
        lastKnownPos = view.read("LastKnownPos", BlockPos.CODEC).orElse(null);
        controller = view.read("Controller", BlockPos.CODEC).orElse(null);
        width = isController() ? view.getIntOr("Width", 1) : 1;
        height = isController() ? view.getIntOr("Height", 1) : 1;
        // Create sets a tank it turned on its side down as single blocks, and only one of them held the pressure
        if (level instanceof ServerLevel && lastKnownPos != null && !lastKnownPos.equals(worldPosition)) {
            pressure = view.getDoubleOr(SHARE, pressure);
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
        pressure = components.getOrDefault(ElsewhereDataComponents.STORED_PRESSURE, 0F);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        float share = share();
        if (share > 0)
            components.set(ElsewhereDataComponents.STORED_PRESSURE, share);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard(PRESSURE);
        output.discard(SHARE);
    }
}
