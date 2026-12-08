package io.github.soryyyn.sticky.rebound;

import com.zurrtum.create.foundation.block.IBE;
import com.zurrtum.create.infrastructure.packet.s2c.EjectorPlacementRequestPacket;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.Nullable;

/**
 * A slime pad that throws on what a Weighted Ejector throws at it. Its own target is picked like an ejector's: hold it,
 * sneak-click the target, then place it. Items, players and mobs an ejector (or another rebounder) throws at it fly on
 * to that target; anything else only lands softly on it. It needs no rotation.
 */
public class SlimeRebounderBlock extends Block implements IBE<SlimeRebounderBlockEntity> {
    /** The way it throws. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public SlimeRebounderBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FACING));
    }

    /** Faces away from the player until the target, sent by the client after placing, turns it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    /** Asks the placing player's client for the target picked beforehand, as Create's ejector does. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        if (!level.isClientSide() && by instanceof ServerPlayer player)
            player.connection.send(new EjectorPlacementRequestPacket(pos));
        super.setPlacedBy(level, pos, state, by, stack);
    }

    /** Lands softly like slime, and throws on what an ejector threw here. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        if (entity.isSuppressingBounce()) {
            super.fallOn(level, state, pos, entity, fallDistance);
            return;
        }
        entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
        if (EjectorFlight.inFlight(entity))
            withBlockEntityDo(level, pos, rebounder -> rebounder.queueLaunch(entity));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public Class<SlimeRebounderBlockEntity> getBlockEntityClass() {
        return SlimeRebounderBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SlimeRebounderBlockEntity> getBlockEntityType() {
        return StickyBlockEntityTypes.SLIME_REBOUNDER;
    }
}
