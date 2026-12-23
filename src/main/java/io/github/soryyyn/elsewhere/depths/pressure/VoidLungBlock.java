package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

/** Fills with the void's negative pressure where it is, and gives it to an Atmospheric Engine. */
public class VoidLungBlock extends Block implements IBE<VoidLungBlockEntity> {
    /** Where its gauge's needle stands: how hard it pulls, in whole atm. */
    public static final IntegerProperty ATM = IntegerProperty.create("atm", 0, (int) Pressure.DEEPEST);
    /** Whether it creaks, and its gauge shows the strain. */
    public static final BooleanProperty STRAINED = BooleanProperty.create("strained");

    public VoidLungBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ATM, 0).setValue(STRAINED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ATM, STRAINED);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (level.getBlockEntity(pos) instanceof VoidLungBlockEntity lung)
            lung.broughtUp();
    }

    @Override
    public Class<VoidLungBlockEntity> getBlockEntityClass() {
        return VoidLungBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends VoidLungBlockEntity> getBlockEntityType() {
        return PressureBlocks.VOID_LUNG_ENTITY;
    }
}
