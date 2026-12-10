package io.github.soryyyn.sticky.bumper;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.foundation.block.WrenchableDirectionalBlock;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * A slime pad on an andesite casing. A contraption that runs or swings into the pad bounces back: its piston, pulley,
 * gantry or bearing drives it the other way although the shaft keeps turning the same way (see {@link SlimeBumpers}). Mobs,
 * players, items and minecarts that run into the pad bounce off too, and standing on one facing up throws you up.
 */
public class SlimeBumperBlock extends WrenchableDirectionalBlock implements IBE<SlimeBumperBlockEntity> {
    /** The pad gives a pixel: what touches it sinks into it, which is how the block knows it was touched. */
    private static final Map<Direction, VoxelShape> COLLISION = new EnumMap<>(Direction.class);
    /** How hard things bounce off the side and off the top, in blocks a tick. */
    private static final double SIDE_PUSH = 0.6;
    private static final double UP_PUSH = 0.75;
    private static final double CART_PUSH = 0.5;

    static {
        COLLISION.put(Direction.UP, Block.box(0, 0, 0, 16, 15, 16));
        COLLISION.put(Direction.DOWN, Block.box(0, 1, 0, 16, 16, 16));
        COLLISION.put(Direction.NORTH, Block.box(0, 0, 1, 16, 16, 16));
        COLLISION.put(Direction.SOUTH, Block.box(0, 0, 0, 16, 16, 15));
        COLLISION.put(Direction.WEST, Block.box(1, 0, 0, 16, 16, 16));
        COLLISION.put(Direction.EAST, Block.box(0, 0, 0, 15, 16, 16));
    }

    public SlimeBumperBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.UP));
    }

    /** The pad faces the player placing it, like a dispenser. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION.get(state.getValue(FACING));
    }

    /** No fall damage on a pad facing up, like a slime block. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        if (state.getValue(FACING) == Direction.UP && !entity.isSuppressingBounce())
            entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
        else
            super.fallOn(level, state, pos, entity, fallDistance);
    }

    /** Throws back what sank into the pad. Contraptions bounce in their own machines. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
        InsideBlockEffectApplier effects, boolean precise) {
        if (entity.isSpectator() || entity.isSuppressingBounce() || entity instanceof AbstractContraptionEntity)
            return;
        Direction facing = state.getValue(FACING);
        Vec3 pad = Vec3.atLowerCornerOf(facing.getUnitVec3i());
        // only from the pad's side: its middle is out past the pad
        if (entity.getBoundingBox().getCenter().subtract(Vec3.atCenterOf(pos)).dot(pad) < 0.5)
            return;
        Vec3 motion = entity.getDeltaMovement();
        double along = motion.dot(pad);
        double push = entity instanceof AbstractMinecart ? CART_PUSH : facing == Direction.UP ? UP_PUSH : SIDE_PUSH;
        if (along >= push)
            return;
        Vec3 bounced = motion.subtract(pad.scale(along)).add(pad.scale(Math.max(push, -along)));
        if (facing.getAxis().isHorizontal() && !(entity instanceof AbstractMinecart))
            bounced = new Vec3(bounced.x, Math.max(bounced.y, 0.25), bounced.z);
        entity.setDeltaMovement(bounced);
        entity.resetFallDistance();
        if (!level.isClientSide()) {
            entity.needsSync = !(entity instanceof net.minecraft.world.entity.player.Player);
            SlimeBumpers.bounce(level, pos);
        }
    }

    @Override
    public Class<SlimeBumperBlockEntity> getBlockEntityClass() {
        return SlimeBumperBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SlimeBumperBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.SLIME_BUMPER;
    }
}
