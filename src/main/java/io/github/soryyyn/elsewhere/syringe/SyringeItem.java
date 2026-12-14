package io.github.soryyyn.elsewhere.syringe;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * A syringe of something that goes into machines: it holds {@link #DOSES} doses (a data component of its own), its bar
 * shows how many are left, and an empty one stays a syringe with 0 doses until a recipe fills it again. The tooltip
 * line is the item's lang key + {@code .uses}.
 */
public abstract class SyringeItem extends Item {
    public static final int DOSES = 5;

    private final DataComponentType<Integer> doses;
    private final int barColor;
    private final ChatFormatting tooltipColor;

    protected SyringeItem(Properties properties, DataComponentType<Integer> doses, int barColor,
        ChatFormatting tooltipColor) {
        super(properties.stacksTo(1).component(doses, DOSES));
        this.doses = doses;
        this.barColor = barColor;
        this.tooltipColor = tooltipColor;
    }

    public int dosesIn(ItemStack stack) {
        return stack.getOrDefault(doses, DOSES);
    }

    /** The syringe after one dose: one less, empty after the last. */
    public ItemStack lessOne(ItemStack stack) {
        ItemStack used = stack.copy();
        used.set(doses, Math.max(0, dosesIn(stack) - 1));
        return used;
    }

    /** An empty syringe, as crafted. */
    public ItemStack emptyOne() {
        ItemStack stack = new ItemStack(this);
        stack.set(doses, 0);
        return stack;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return dosesIn(stack) < DOSES;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * dosesIn(stack) / DOSES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return barColor;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable(getDescriptionId() + ".uses", dosesIn(stack), DOSES)
            .withStyle(tooltipColor));
    }
}
