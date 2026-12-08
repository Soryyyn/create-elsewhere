package io.github.soryyyn.sticky.bee;

import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.flight.CourierBee;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Right-clicking a bee: a Bee Cage catches it, crimson fungus makes it a crimson bee, warped fungus a warped bee
 * (both Nether bees), chorus fruit an End bee, an echo shard a Sculk bee.
 */
public final class BeeInteractions {
    private BeeInteractions() {
    }

    public static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!(entity instanceof Bee bee) || entity instanceof CourierBee || player.isSpectator())
                return InteractionResult.PASS;
            ItemStack held = player.getItemInHand(hand);
            if (held.is(StickyItems.BEE_CAGE)) {
                if (level instanceof ServerLevel server) {
                    CagedBeeItem.exchange(player, hand, held, CagedBeeItem.of(Bees.variant(bee)));
                    server.playSound(null, bee.blockPosition(), SoundEvents.BEEHIVE_ENTER, SoundSource.PLAYERS, 1, 1);
                    bee.discard();
                }
                return InteractionResult.SUCCESS;
            }
            BeeVariant fed = held.is(Items.CRIMSON_FUNGUS) ? BeeVariant.CRIMSON
                : held.is(Items.WARPED_FUNGUS) ? BeeVariant.WARPED
                : held.is(Items.CHORUS_FRUIT) ? BeeVariant.END
                : held.is(Items.ECHO_SHARD) ? BeeVariant.SCULK : null;
            if (fed == null || Bees.variant(bee) == fed)
                return InteractionResult.PASS;
            if (level instanceof ServerLevel server) {
                Bees.setVariant(bee, fed);
                held.consume(1, player);
                ParticleOptions particle = switch (fed) {
                    case CRIMSON -> ParticleTypes.CRIMSON_SPORE;
                    case WARPED -> ParticleTypes.WARPED_SPORE;
                    case SCULK -> ParticleTypes.SCULK_SOUL;
                    default -> ParticleTypes.PORTAL;
                };
                server.sendParticles(particle, bee.getX(), bee.getY() + 0.3, bee.getZ(), 16, 0.3, 0.3, 0.3, 0.02);
                server.playSound(null, bee.blockPosition(), fed == BeeVariant.SCULK ? SoundEvents.SCULK_CATALYST_BLOOM
                    : SoundEvents.BEE_POLLINATE, SoundSource.NEUTRAL, 1, 1.3f);
            }
            return InteractionResult.SUCCESS;
        });
    }
}
