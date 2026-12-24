package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.client.mixin.CreativeModeInventoryScreenAccessor;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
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
 * The banner over the mod's creative tab: the first row is left empty for it and the items start on the second, with no
 * gap between them. Other tabs are left as they are. Screenshots: creative_banner, creative_end.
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
            CreativeModeTab ours = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(ElsewhereCreativeTab.MAIN);
            List<ItemStack> items = open(context, ours);
            Item first = ElsewhereCreativeTab.UNSTABLE_MATTER.getFirst().asItem();
            check(failures, items.size() > 9 && items.subList(0, 9).stream().allMatch(ItemStack::isEmpty),
                "the first row is empty for the banner");
            check(failures, items.size() > 9 && items.get(9).is(first), "the items start on the row after it");
            check(failures, items.size() == 9 + ElsewhereCreativeTab.shown().size()
                    && items.subList(9, items.size()).stream().noneMatch(ItemStack::isEmpty),
                "all items are there, with no gap: " + items);
            context.takeScreenshot("creative_banner");
            context.runOnClient(mc -> ((CreativeModeInventoryScreen) mc.gui.screen()).getMenu().scrollTo(1));
            context.waitTicks(2);
            context.takeScreenshot("creative_end");
            // open it again: the same rows, none added
            List<ItemStack> again = open(context, ours);
            check(failures, again.size() == items.size() && again.get(9).is(first),
                "the same rows after reopening: " + again.size() + " slots, was " + items.size());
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
            CreativeModeInventoryScreenAccessor.createElsewhere$setSelectedTab(tab);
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
