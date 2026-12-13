package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

/**
 * The mod's two creative tabs, honey and wax, ooze and slime, each with the banner over it: the tab's first row is left
 * empty for it and the items start on the second, each half's items in its own tab, other tabs are left as they are.
 * Screenshots: creative_banner_honey, creative_banner_ooze.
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
            CreativeModeTab honey = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(StickyCreativeTab.HONEY);
            CreativeModeTab ooze = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(StickyCreativeTab.OOZE);
            List<ItemStack> items = bannerRow(context, failures, honey, StickyItems.DRONEPORT, "honey");
            check(failures, items.stream().noneMatch(stack -> stack.is(StickyItems.CLONING_CHAMBER)),
                "no cloning in the honey tab");
            items = bannerRow(context, failures, ooze, StickyItems.CLONING_CHAMBER, "ooze");
            check(failures, items.stream().noneMatch(stack -> stack.is(StickyItems.DRONEPORT)),
                "no Droneport in the ooze tab");
            // open it again: still one empty row, not two
            items = open(context, honey);
            check(failures, items.size() > 9 && !items.get(9).isEmpty(), "one empty row after reopening");
            List<ItemStack> other = open(context, CreativeModeTabs.getDefaultTab());
            check(failures, !other.isEmpty() && !other.getFirst().isEmpty(), "other tabs keep their first row");
            context.runOnClient(mc -> mc.gui.setScreen(null));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Creative banner test failed: " + failures);
        LOGGER.info("Creative banner test passed");
    }

    /** Opens {@code tab}, checks its first row is left for the banner and {@code first} starts the second. */
    private static List<ItemStack> bannerRow(ClientGameTestContext context, List<String> failures, CreativeModeTab tab,
        Item first, String name) {
        List<ItemStack> items = open(context, tab);
        check(failures, items.size() > 9 && items.subList(0, 9).stream().allMatch(ItemStack::isEmpty),
            name + ": the first row is empty for the banner: " + items.subList(0, Math.min(9, items.size())));
        check(failures, items.size() > 9 && items.get(9).is(first),
            name + ": the items start on the second row: " + (items.size() > 9 ? items.get(9) : "none"));
        context.takeScreenshot("creative_banner_" + name);
        return items;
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
