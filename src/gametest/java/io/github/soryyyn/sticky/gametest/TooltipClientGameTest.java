package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.catnip.lang.FontHelper;
import com.zurrtum.create.client.foundation.item.ItemDescription;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.slf4j.Logger;

/**
 * Item tooltips as Create's: every item has a description in the lang file, its tooltip shows "Hold [Shift] for
 * Summary" instead of the text, and no line is too wide. Screenshots of the Sticky Belt's and the Droneport's tooltip,
 * plain and with Shift (the Shift lines are put in by hand: the test can't hold the key).
 */
public class TooltipClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_WIDTH = 220;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        List<String> failures = new ArrayList<>();
        List<Item> items = List.of(StickyItems.DRONEPORT, StickyItems.WAX_DRONE, StickyItems.BLAZE_MODULE,
            StickyItems.CHORUS_MODULE, StickyItems.COMPASS_MODULE,
            StickyItems.BUZZER, StickyItems.GREASE_SYRINGE, StickyItems.OOZE_SYRINGE, StickyItems.CLONING_CHAMBER,
            StickyItems.SLIME_SHEET, StickyItems.EMPTY_GEL_CUBE, StickyItems.GEL_CUBE);
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            context.waitTicks(20);
            context.runOnClient(mc -> {
                for (Item item : items) {
                    String name = item.getDescriptionId();
                    if (!Language.getInstance().has(name + ".tooltip.summary"))
                        failures.add(name + " has no summary");
                    List<Component> lines = tooltip(mc, item);
                    if (lines.stream().noneMatch(line -> line.getString().contains("for Summary")))
                        failures.add(name + " doesn't say to hold Shift: " + lines);
                    List<Component> shift = new ArrayList<>(lines);
                    shift.addAll(ItemDescription.create(item, FontHelper.Palette.STANDARD_CREATE).linesOnShift());
                    for (Component line : shift)
                        if (mc.font.width(line) > MAX_WIDTH)
                            failures.add(name + ": too wide (" + mc.font.width(line) + "): " + line.getString());
                    LOGGER.info("Tooltip test: {} {} lines, {} with Shift", name, lines.size(), shift.size());
                }
            });
            for (Item item : List.of(StickyItems.DRONEPORT)) {
                String id = item.getDescriptionId().substring(item.getDescriptionId().lastIndexOf('.') + 1);
                show(context, mc -> tooltip(mc, item));
                context.takeScreenshot("tooltip_" + id);
                show(context, mc -> {
                    List<Component> lines = tooltip(mc, item);
                    ItemDescription description = ItemDescription.create(item, FontHelper.Palette.STANDARD_CREATE);
                    lines.removeAll(description.lines());
                    lines.addAll(1, description.linesOnShift());
                    return lines;
                });
                context.takeScreenshot("tooltip_" + id + "_shift");
            }
            context.setScreen(() -> null);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Tooltip test failed: " + failures);
        LOGGER.info("Tooltip test passed");
    }

    private static List<Component> tooltip(Minecraft mc, Item item) {
        return new ArrayList<>(new ItemStack(item).getTooltipLines(Item.TooltipContext.of(mc.level), mc.player,
            TooltipFlag.NORMAL));
    }

    /** A blank screen showing {@code lines} as a tooltip. */
    private static void show(ClientGameTestContext context, java.util.function.Function<Minecraft, List<Component>> lines) {
        List<Component> shown = context.computeOnClient(lines::apply);
        context.setScreen(() -> new Screen(Component.empty()) {
            @Override
            public void extractRenderState(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
                super.extractRenderState(graphics, mx, my, delta);
                graphics.setTooltipForNextFrame(font, shown, Optional.empty(), 20, 30);
            }
        });
        context.waitTicks(5);
    }
}
