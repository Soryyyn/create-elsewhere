package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A block that a Phaser made a ghost of. It remembers which one it was. */
public class PhasedBlock extends HalfTransparentBlock implements IBE<PhasedBlockEntity> {
    /** Ropes and poles that a machine hangs on, among others. */
    private static final TagKey<Block> NEVER_PHASED = TagKey.create(Registries.BLOCK, CreateElsewhere.asResource("never_phased"));
    /** Nothing round it notices the change: torches stay on it, and sand over it doesn't fall. */
    static final int UNNOTICED = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_SKIP_ON_PLACE;

    public PhasedBlock(Properties properties) {
        super(properties);
    }

    /** Blocks that keep something, such as chests and machines, and those that can't be broken stay as they are. */
    static void phase(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.is(NEVER_PHASED) || state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0 || state.getCollisionShape(level, pos).isEmpty())
            return;
        level.setBlock(pos, LostMachines.PHASED_BLOCK.defaultBlockState(), UNNOTICED);
        if (level.getBlockEntity(pos) instanceof PhasedBlockEntity phased)
            phased.remember(state);
    }

    /** A contraption that stops in ghosts takes their place. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PhasedBlockEntity phased ? phased.was().getDrops(params) : List.of();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    public Class<PhasedBlockEntity> getBlockEntityClass() {
        return PhasedBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PhasedBlockEntity> getBlockEntityType() {
        return LostMachines.PHASED_BLOCK_ENTITY;
    }
}
