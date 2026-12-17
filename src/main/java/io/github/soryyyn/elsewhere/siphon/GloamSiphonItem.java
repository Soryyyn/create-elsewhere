package io.github.soryyyn.elsewhere.siphon;

import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * A click on a Gloam Siphon that is set up copies its {@link SiphonSettings} here, for the next one that is placed. It
 * glints while it has any; a sneaking click in the air takes them off again.
 */
public class GloamSiphonItem extends BlockItem {
    public GloamSiphonItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        InteractionResult result = super.place(context);
        if (result.consumesAction())
            context.getItemInHand().remove(ElsewhereDataComponents.SIPHON_SETTINGS);
        return result;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || !stack.has(ElsewhereDataComponents.SIPHON_SETTINGS))
            return super.use(level, player, hand);
        stack.remove(ElsewhereDataComponents.SIPHON_SETTINGS);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ElsewhereDataComponents.SIPHON_SETTINGS) || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        SiphonSettings copied = stack.get(ElsewhereDataComponents.SIPHON_SETTINGS);
        if (copied == null)
            return;
        MutableComponent form = Component.translatable("create_elsewhere.siphon." + (copied.receives() ? "receives" : "sends"));
        if (copied.filter().isPresent())
            form.append(": ").append(copied.filterItem().getHoverName());
        tooltip.accept(form.withStyle(ChatFormatting.GRAY));
        if (!copied.link().isEmpty())
            tooltip.accept(name(copied.link().first().getStack()).append(" + ")
                .append(name(copied.link().last().getStack())).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private static MutableComponent name(ItemStack stack) {
        return stack.isEmpty() ? Component.translatable("create_elsewhere.tether.empty_slot") : stack.getHoverName().copy();
    }
}
