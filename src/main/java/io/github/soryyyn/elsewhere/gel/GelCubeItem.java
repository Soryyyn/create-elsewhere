package io.github.soryyyn.elsewhere.gel;

import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** A filled Gel Cube: named after its fluid ("Lava Gel Cube"), with its size and amount in the tooltip. */
public class GelCubeItem extends Item {
    public GelCubeItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public Component getName(ItemStack stack) {
        GelContents contents = stack.get(ElsewhereDataComponents.GEL_CONTENTS);
        return contents == null ? super.getName(stack)
            : Component.translatable(getDescriptionId() + ".of", contents.toStack().getName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        GelContents contents = stack.get(ElsewhereDataComponents.GEL_CONTENTS);
        if (contents != null)
            tooltip.accept(Component.translatable(getDescriptionId() + ".contents",
                Component.translatable(getDescriptionId() + ".size." + contents.size().key()),
                contents.buckets() * 1000, GelContents.MAX_BUCKETS * 1000).withStyle(ChatFormatting.GRAY));
    }
}
