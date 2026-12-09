package io.github.soryyyn.sticky.wax;

import io.github.soryyyn.sticky.mixin.CopperGolemAccessor;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A spray bottle of patina solution (water): ages copper one stage per spray, block by block or a 3x3 patch at once,
 * and the copper golem. Waxed copper doesn't age, as in vanilla.
 */
public class PatinaSprayItem extends WaxToolItem {
    public PatinaSprayItem(Properties properties) {
        super(properties, () -> StickyItems.SPRAY_BOTTLE, 0x4FB39A);
    }

    @Override
    protected boolean apply(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        // a door ages as one: the lower half takes the upper along
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
            && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
            state = level.getBlockState(pos);
        }
        if (!(state.getBlock() instanceof WeatheringCopper copper))
            return false;
        Optional<BlockState> next = copper.getNext(state);
        if (next.isEmpty())
            return false;
        if (!level.isClientSide()) {
            level.setBlock(pos, next.get(), 11);
            BlockPos above = pos.above();
            BlockState upper = level.getBlockState(above);
            if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && upper.is(state.getBlock()))
                level.setBlock(above, next.get().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
                    11);
            level.gameEvent(null, GameEvent.BLOCK_CHANGE, pos);
            mist(level, pos);
        }
        return true;
    }

    @Override
    protected boolean apply(Player player, InteractionHand hand, LivingEntity entity) {
        if (!(entity instanceof CopperGolem golem) || ((CopperGolemAccessor) golem).createSticky$nextWeatheringTick() == -2)
            return false;
        WeatheringCopper.WeatherState state = golem.getWeatherState();
        if (state == WeatheringCopper.WeatherState.OXIDIZED)
            return false;
        if (!player.level().isClientSide()) {
            golem.setWeatherState(WeatheringCopper.WeatherState.values()[state.ordinal() + 1]);
            mist(player.level(), golem.blockPosition());
        }
        return true;
    }

    private static void mist(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.6f, 1.6f);
        if (level instanceof ServerLevel server)
            server.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 12, 0.3,
                0.3, 0.3, 0.05);
    }
}
