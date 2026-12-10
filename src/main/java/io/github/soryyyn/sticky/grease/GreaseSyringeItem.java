package io.github.soryyyn.sticky.grease;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A syringe of wax grease, like Create's super glue: use it on a machine to grease it (see {@link Grease}). It holds
 * {@link #USES} coats, its bar shows how many are left; an empty one fills again at a spout (Molten Wax) or with a
 * honeycomb (recipes that take only an empty syringe).
 */
public class GreaseSyringeItem extends Item {
    public static final int USES = 5;

    public GreaseSyringeItem(Properties properties) {
        super(properties.stacksTo(1).component(StickyDataComponents.GREASE_USES, USES));
    }

    public static int uses(ItemStack stack) {
        return stack.getOrDefault(StickyDataComponents.GREASE_USES, USES);
    }

    /** The syringe after one coat: one less, empty after the last. */
    public static ItemStack useUp(ItemStack stack) {
        ItemStack used = stack.copy();
        used.set(StickyDataComponents.GREASE_USES, Math.max(0, uses(stack) - 1));
        return used;
    }

    /** An empty syringe, as crafted: it greases nothing until filled. */
    public static ItemStack empty() {
        ItemStack stack = new ItemStack(StickyItems.GREASE_SYRINGE);
        stack.set(StickyDataComponents.GREASE_USES, 0);
        return stack;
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

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return uses(stack) < USES;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * uses(stack) / USES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xE8C860;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.create_sticky.grease_syringe.uses", uses(stack), USES)
            .withStyle(ChatFormatting.GOLD));
    }
}
