package io.github.soryyyn.sticky.honey;

import io.github.soryyyn.sticky.flight.CourierBee;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

/**
 * Pollen comes off bees: shears on a bee full of nectar (back from a flower, dripping) take its pollen, and the bee has
 * to visit a flower again before it has more. A deployer holding shears does the same, so a bee kept with a flower
 * makes pollen on its own.
 */
public final class Pollen {
    private Pollen() {
    }

    /** What shearing the bee did, or null when it isn't shearing (no shears, no nectar): then the bee goes on as usual. */
    public static @Nullable InteractionResult shear(Bee bee, Player player, InteractionHand hand,
        Consumer<Boolean> setNectar) {
        ItemStack held = player.getItemInHand(hand);
        if (!(held.is(Items.SHEARS) || held.is(ConventionalItemTags.SHEAR_TOOLS)) || bee instanceof CourierBee
            || !bee.hasNectar())
            return null;
        if (bee.level() instanceof ServerLevel level) {
            setNectar.accept(false);
            bee.spawnAtLocation(level, new ItemStack(StickyItems.POLLEN));
            held.hurtAndBreak(1, player, hand.asEquipmentSlot());
            level.playSound(null, bee.getX(), bee.getY(), bee.getZ(), SoundEvents.BEEHIVE_SHEAR, SoundSource.NEUTRAL,
                1, 1.4f);
            bee.gameEvent(GameEvent.SHEAR, player);
        }
        return InteractionResult.SUCCESS;
    }
}
