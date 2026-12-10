package io.github.soryyyn.sticky.detonation;

import com.zurrtum.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.zurrtum.create.content.processing.basin.BasinBlock;
import com.zurrtum.create.foundation.block.IBE;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Detonation Hood ({@link DetonationHoodBlockEntity}): sulfur bricks round a shaft, two blocks over a basin like a
 * press or mixer, with a glass bell under it that a sulfur cube lives in. A Sulfur Cube Bucket puts the cube in, an
 * empty bucket takes it out.
 */
public class DetonationHoodBlock extends HorizontalAxisKineticBlock implements IBE<DetonationHoodBlockEntity> {
    private static final VoxelShape SHAPE = Block.box(0, 6, 0, 16, 16, 16);

    public DetonationHoodBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        // a block of room for the bell, as a press or mixer has for its head
        return !BasinBlock.isBasin(level, pos.below());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof DetonationHoodBlockEntity hood))
            return InteractionResult.PASS;
        if (stack.is(Items.SULFUR_CUBE_BUCKET)) {
            if (level.isClientSide())
                return InteractionResult.SUCCESS;
            if (hood.hasCube())
                player.sendOverlayMessage(Component.translatable("create_sticky.detonation_hood.has_cube"));
            else if (!DetonationHoodBlockEntity.grown(stack))
                player.sendOverlayMessage(Component.translatable("create_sticky.detonation_hood.baby"));
            else if (hood.putCube(stack)) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_SULFUR_CUBE, SoundSource.BLOCKS, 1, 1);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.BUCKET) && hood.hasCube()) {
            if (level.isClientSide())
                return InteractionResult.SUCCESS;
            ItemStack bucket = hood.takeCube();
            if (bucket.isEmpty())
                player.sendOverlayMessage(Component.translatable("create_sticky.detonation_hood.busy"));
            else {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, bucket));
                level.playSound(null, pos, SoundEvents.BUCKET_FILL_SULFUR_CUBE, SoundSource.BLOCKS, 1, 1);
            }
            return InteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<DetonationHoodBlockEntity> getBlockEntityClass() {
        return DetonationHoodBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends DetonationHoodBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.DETONATION_HOOD;
    }
}
