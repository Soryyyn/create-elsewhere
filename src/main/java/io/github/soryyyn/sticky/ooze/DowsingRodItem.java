package io.github.soryyyn.sticky.ooze;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * The Dowsing Rod: two sticks with sticky tips. Used, it tells whether there is slime (a slime chunk) or magma (the
 * basalt deltas) under you, where an Ooze Well would pump; real dowsers looked for water and oil the same way.
 */
public class DowsingRodItem extends Item {
    /** A second between uses. */
    private static final int COOLDOWN = 20;

    public DowsingRodItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof ServerLevel server) {
            OozeSource source = OozeSource.at(server, player.blockPosition());
            ChatFormatting color = switch (source) {
                case SLIME -> ChatFormatting.GREEN;
                case MAGMA -> ChatFormatting.GOLD;
                case NONE -> ChatFormatting.GRAY;
            };
            player.sendOverlayMessage(Component.translatable("create_sticky.dowsing_rod."
                + source.name().toLowerCase(java.util.Locale.ROOT)).withStyle(color));
            server.playSound(null, player.getX(), player.getY(), player.getZ(), switch (source) {
                case SLIME -> SoundEvents.SLIME_SQUISH_SMALL;
                case MAGMA -> SoundEvents.MAGMA_CUBE_SQUISH_SMALL;
                case NONE -> SoundEvents.SCAFFOLDING_HIT;
            }, SoundSource.PLAYERS, 0.8f, 1);
            if (source != OozeSource.NONE)
                server.sendParticles(source == OozeSource.SLIME ? ParticleTypes.ITEM_SLIME : ParticleTypes.LAVA,
                    player.getX(), player.getY() + 0.1, player.getZ(), 8, 0.4, 0.05, 0.4, 0);
            player.getCooldowns().addCooldown(player.getItemInHand(hand), COOLDOWN);
        }
        return InteractionResult.SUCCESS;
    }
}
