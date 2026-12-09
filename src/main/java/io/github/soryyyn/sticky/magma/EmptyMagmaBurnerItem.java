package io.github.soryyyn.sticky.magma;

import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** The empty Magma Burner: used on a magma cube (any size), it catches it, like an empty blaze burner a blaze. */
public class EmptyMagmaBurnerItem extends BlockItem {
    public EmptyMagmaBurnerItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack held, Player player, LivingEntity entity,
        InteractionHand hand) {
        if (!(entity instanceof MagmaCube) || entity.isRemoved())
            return InteractionResult.PASS;
        if (!(player.level() instanceof ServerLevel level))
            return InteractionResult.SUCCESS;
        BlockPos at = entity.blockPosition();
        level.sendParticles(ParticleTypes.LAVA, entity.getX(), entity.getY() + 0.3, entity.getZ(), 8, 0.3, 0.2, 0.3, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, entity.getX(), entity.getY() + 0.3, entity.getZ(), 12, 0.3, 0.2,
            0.3, 0.02);
        level.playSound(null, at, SoundEvents.MAGMA_CUBE_SQUISH, SoundSource.HOSTILE, 0.8f, 0.7f);
        level.playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 0.4f, 0.8f);
        ItemStack caught = new ItemStack(StickyItems.MAGMA_BURNER);
        if (!player.isCreative())
            held.shrink(1);
        if (held.isEmpty())
            player.setItemInHand(hand, caught);
        else
            player.getInventory().placeItemBackInInventory(caught, Prediction.SERVER_ONLY);
        entity.discard();
        return InteractionResult.SUCCESS;
    }
}
