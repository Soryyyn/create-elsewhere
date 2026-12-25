package io.github.soryyyn.elsewhere.depths.pressure.bottle;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A Vacuum Bottle that stands somewhere. */
public class VacuumBottleBlockEntity extends SmartBlockEntity implements PressureHolder {
    private static final String PRESSURE = "Pressure";
    private final Held held = new Held();
    /** How much it held when it last told the players near it. */
    private double told;

    public VacuumBottleBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_BOTTLE_ENTITY, pos, state);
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
        return VacuumBottleItem.SIZE;
    }

    @Override
    public boolean opensAt(Direction side) {
        return side == Direction.UP;
    }

    /** It as an item, with what it holds. */
    ItemStack item() {
        ItemStack bottle = new ItemStack(getBlockState().getBlock());
        bottle.applyComponents(collectComponents());
        return bottle;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        BlockState state = getBlockState();
        int stands = Math.round(vu() / Pressure.DEEPEST * VacuumBottleBlock.FULL);
        if (state.getValue(VacuumBottleBlock.FLOAT) != stands)
            level.setBlock(worldPosition, state.setValue(VacuumBottleBlock.FLOAT, stands), Block.UPDATE_CLIENTS);
        if (level.getGameTime() % 10 == 0 && held.total() != told) {
            told = held.total();
            sendData();
        }
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, PRESSURE);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, PRESSURE, Held.BOTTOM);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        held.read(components, ElsewhereDataComponents.STORED_PRESSURE, Held.BOTTOM);
        // what isn't read here stays on the block, and an emptied bottle would never stack again
        components.get(DataComponents.MAX_STACK_SIZE);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!VacuumBottleItem.holds(held))
            return;
        held.write(components, ElsewhereDataComponents.STORED_PRESSURE);
        components.set(DataComponents.MAX_STACK_SIZE, 1);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        Held.discard(output, PRESSURE);
    }
}
