package io.github.soryyyn.sticky.ooze;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllShapes;
import com.zurrtum.create.content.kinetics.RotationPropagator;
import com.zurrtum.create.content.kinetics.base.AbstractEncasedShaftBlock;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.ticks.TickPriority;
import org.jspecify.annotations.Nullable;

/**
 * A Create Clutch with ooze in it, made by the Ooze Syringe: a smart-fluid clutch. The doses in it (1 to
 * {@link #MAX_DOSES}) set how much of the speed it passes on, a fifth per dose; a redstone signal thins the ooze and
 * takes a fifteenth of that away per level, so a full signal lets nothing through, like a powered clutch. The ooze
 * stays; breaking it gives the clutch back without it.
 */
public class OozeClutchBlock extends AbstractEncasedShaftBlock implements IBE<OozeClutchBlockEntity> {
    public static final int MAX_DOSES = 5;
    public static final IntegerProperty DOSES = IntegerProperty.create("doses", 1, MAX_DOSES);
    public static final IntegerProperty POWER = BlockStateProperties.POWER;

    public OozeClutchBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(DOSES, 1).setValue(POWER, 0));
    }

    /** The share of the speed that gets through: doses / 5 times what the redstone leaves of it. */
    public static float speedFactor(BlockState state) {
        return state.getValue(DOSES) / (float) MAX_DOSES * (15 - state.getValue(POWER)) / 15f;
    }

    /** Puts a first dose of ooze into the Create Clutch at pos. */
    public static void ooze(Level level, BlockPos pos, BlockState clutch) {
        KineticBlockEntity.switchToBlockState(level, pos, StickyBlocks.OOZE_CLUTCH.defaultBlockState()
            .setValue(AXIS, clutch.getValue(AXIS)).setValue(POWER, level.getBestNeighborSignal(pos)));
    }

    /** One dose more; the caller checks there is room. */
    public void addDose(Level level, BlockPos pos, BlockState state) {
        detachKinetics(level, pos);
        level.setBlock(pos, state.setValue(DOSES, state.getValue(DOSES) + 1), UPDATE_CLIENTS);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DOSES, POWER);
        super.createBlockStateDefinition(builder);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state) {
        return AllShapes.ENCASED_SHAFT.get(state.getValue(AXIS));
    }

    /** Follows the signal level as Create's gearshift follows on/off: off the network, then back on next tick. */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
        @Nullable Orientation orientation, boolean isMoving) {
        if (level.isClientSide())
            return;
        int signal = level.getBestNeighborSignal(pos);
        if (signal != state.getValue(POWER)) {
            detachKinetics(level, pos);
            level.setBlock(pos, state.setValue(POWER, signal), UPDATE_CLIENTS);
        }
    }

    private void detachKinetics(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic))
            return;
        RotationPropagator.handleRemoved(level, pos, kinetic);
        level.scheduleTick(pos, this, 1, TickPriority.EXTREMELY_HIGH);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof KineticBlockEntity kinetic)
            RotationPropagator.handleAdded(level, pos, kinetic);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(AllBlocks.CLUTCH);
    }

    @Override
    public Class<OozeClutchBlockEntity> getBlockEntityClass() {
        return OozeClutchBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends OozeClutchBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.OOZE_CLUTCH;
    }
}
