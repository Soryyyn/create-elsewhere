package io.github.soryyyn.sticky.rebound;

import com.zurrtum.create.content.logistics.depot.EjectorItem;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

/** Create's ejector item, so sneak-clicking picks the target before placing; with a tooltip saying so. */
public class SlimeRebounderItem extends EjectorItem {
    public SlimeRebounderItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("block.create_sticky.slime_rebounder.tooltip")
            .withStyle(ChatFormatting.GRAY));
    }
}
