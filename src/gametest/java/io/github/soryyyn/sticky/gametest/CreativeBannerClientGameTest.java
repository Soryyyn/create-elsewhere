package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.client.mixin.AbstractContainerScreenAccessor;
import io.github.soryyyn.sticky.client.mixin.CreativeModeInventoryScreenAccessor;
import io.github.soryyyn.sticky.registry.StickyCreativeTab;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

/**
 * The banner over the mod's creative tab: the tab's first row is left empty for it and the items start on the second,
 * other tabs are left as they are. Screenshots: creative_banner, and creative_banner_hover_NN while the mouse is
 * over it (it plays).
 */
public class CreativeBannerClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        List<String> failures = new ArrayList<>();
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            singleplayer.getServer().runCommand("gamemode creative @a");
            context.waitTicks(20);
            CreativeModeTab ours = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(StickyCreativeTab.MAIN);
            List<ItemStack> items = open(context, ours);
            check(failures, items.size() > 9 && items.subList(0, 9).stream().allMatch(ItemStack::isEmpty),
                "the first row is empty for the banner: " + items.subList(0, Math.min(9, items.size())));
            check(failures, items.size() > 9 && items.get(9).is(StickyItems.APIARY),
                "the items start on the second row: " + (items.size() > 9 ? items.get(9) : "none"));
            context.takeScreenshot("creative_banner");
            // hovered, it plays: a frame every 3 ticks
            double[] at = context.computeOnClient(mc -> {
                AbstractContainerScreenAccessor screen = (AbstractContainerScreenAccessor) mc.gui.screen();
                double scale = mc.getWindow().getGuiScale();
                return new double[] {(screen.createSticky$leftPos() + 8 + 120) * scale,
                    (screen.createSticky$topPos() + 17 + 9) * scale};
            });
            context.getInput().setCursorPos(at[0], at[1]);
            for (int frame = 0; frame < 16; frame++) {
                context.waitTicks(frame == 0 ? 1 : 2);
                context.takeScreenshot("creative_banner_hover_" + String.format("%02d", frame));
            }
            context.getInput().setCursorPos(0, 0);
            // open it again: still one empty row, not two
            items = open(context, ours);
            check(failures, items.size() > 9 && !items.get(9).isEmpty(), "one empty row after reopening");
            List<ItemStack> other = open(context, CreativeModeTabs.getDefaultTab());
            check(failures, !other.isEmpty() && !other.getFirst().isEmpty(), "other tabs keep their first row");
            context.runOnClient(mc -> mc.gui.setScreen(null));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Creative banner test failed: " + failures);
        LOGGER.info("Creative banner test passed");
    }

    /** Opens the creative screen on {@code tab} and returns its item list as the screen fills its slots from. */
    private static List<ItemStack> open(ClientGameTestContext context, CreativeModeTab tab) {
        context.runOnClient(mc -> {
            mc.gui.setScreen(null);
            CreativeModeInventoryScreenAccessor.createSticky$setSelectedTab(tab);
            mc.gui.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(),
                false));
        });
        context.waitTicks(10);
        return context.computeOnClient(mc -> mc.gui.screen() instanceof CreativeModeInventoryScreen screen
            ? List.copyOf(screen.getMenu().items) : List.of());
    }

    private static void check(List<String> failures, boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }
}
