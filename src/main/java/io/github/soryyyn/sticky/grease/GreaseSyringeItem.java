package io.github.soryyyn.sticky.grease;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.syringe.SyringeItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A syringe of wax grease, like Create's super glue: use it on a machine to grease it (see {@link Grease}). It holds
 * {@link #USES} coats, its bar shows how many are left; an empty one fills again at a spout (Molten Wax) or with a
 * honeycomb (recipes that take only an empty syringe).
 */
public class GreaseSyringeItem extends SyringeItem {
    public static final int USES = DOSES;

    public GreaseSyringeItem(Properties properties) {
        super(properties, StickyDataComponents.GREASE_USES, 0xE8C860, ChatFormatting.GOLD);
    }

    public static int uses(ItemStack stack) {
        return StickyItems.GREASE_SYRINGE.dosesIn(stack);
    }

    /** The syringe after one coat: one less, empty after the last. */
    public static ItemStack useUp(ItemStack stack) {
        return StickyItems.GREASE_SYRINGE.lessOne(stack);
    }

    /** An empty syringe, as crafted: it greases nothing until filled. */
    public static ItemStack empty() {
        return StickyItems.GREASE_SYRINGE.emptyOne();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (uses(context.getItemInHand()) <= 0
            || !(level.getBlockEntity(context.getClickedPos()) instanceof KineticBlockEntity machine)
            || !Grease.greasable(machine))
            return InteractionResult.PASS;
        Player player = context.getPlayer();
        if (!Grease.wantsGrease(machine)) {
            if (player != null && !level.isClientSide())
                player.sendOverlayMessage(Component.translatable("create_sticky.grease.still_greased",
                    Math.round(Grease.fraction(machine) * 100)));
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            Grease.apply(machine);
            if (player != null && !player.hasInfiniteMaterials())
                player.setItemInHand(context.getHand(), useUp(context.getItemInHand()));
        }
        return InteractionResult.SUCCESS;
    }
}
