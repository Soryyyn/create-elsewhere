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
 * A tube of honey grease, like Create's super glue: use it on a machine to grease it (see {@link Grease}). It holds
 * {@link #USES} coats; the last one leaves an empty tube for a spout (or a honey bottle) to fill again.
 */
public class HoneyGreaseItem extends Item {
    public static final int USES = 5;

    public HoneyGreaseItem(Properties properties) {
        super(properties.stacksTo(1).component(StickyDataComponents.GREASE_USES, USES));
    }

    public static int uses(ItemStack stack) {
        return stack.getOrDefault(StickyDataComponents.GREASE_USES, USES);
    }

    /** The tube after one coat: one use less, or the empty tube after the last. */
    public static ItemStack useUp(ItemStack stack) {
        int left = uses(stack) - 1;
        if (left <= 0)
            return new ItemStack(StickyItems.GREASE_TUBE);
        ItemStack used = stack.copy();
        used.set(StickyDataComponents.GREASE_USES, left);
        return used;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!(level.getBlockEntity(context.getClickedPos()) instanceof KineticBlockEntity machine)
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
        return 0xF2B627;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.create_sticky.honey_grease.uses", uses(stack), USES)
            .withStyle(ChatFormatting.GOLD));
        tooltip.accept(Component.translatable("item.create_sticky.honey_grease.tooltip")
            .withStyle(ChatFormatting.GRAY));
    }
}
