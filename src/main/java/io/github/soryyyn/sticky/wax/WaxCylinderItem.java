package io.github.soryyyn.sticky.wax;

import io.github.soryyyn.sticky.registry.StickyDataComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** A recorded Wax Cylinder: says how long it plays and how many button presses are on it. */
public class WaxCylinderItem extends Item {
    public WaxCylinderItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** m:ss of a number of ticks. */
    public static String time(int ticks) {
        int seconds = Math.max(ticks, 0) / 20;
        return seconds / 60 + ":" + String.format("%02d", seconds % 60);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        WaxRecording recording = stack.get(StickyDataComponents.WAX_RECORDING);
        if (recording != null)
            tooltip.accept(Component.translatable("item.create_sticky.wax_cylinder.recording", time(recording.length()),
                recording.presses()).withStyle(ChatFormatting.GOLD));
    }
}
