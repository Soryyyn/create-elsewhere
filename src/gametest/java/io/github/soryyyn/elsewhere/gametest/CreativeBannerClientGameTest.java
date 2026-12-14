package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.client.mixin.CreativeModeInventoryScreenAccessor;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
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
 * The banners over the mod's creative tab, one per section: the first row is left empty for the drones banner and the
 * drone items start on the second; the drones section's last row is filled up and a row left empty for the Gloam banner
 * before the Gloam items, and the same again before the End's blocks. Other tabs are left as they are. Screenshot: creative_banner.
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
            checkBannerRow(failures, items, 0, ElsewhereItems.DRONEPORT, "drones");
            int gloam = indexOf(items, ElsewhereItems.CLONING_CHAMBER);
            check(failures, gloam % 9 == 0, "the Gloam items start a row: index " + gloam);
            checkBannerRow(failures, items, gloam / 9 - 1, ElsewhereItems.CLONING_CHAMBER, "gloam");
            int lastDrones = indexOf(items, io.github.soryyyn.elsewhere.fluid.ElsewhereFluids.GLOAM_BUCKET.asItem());
            check(failures, lastDrones >= 0 && lastDrones < gloam - 9
                    && items.subList(lastDrones + 1, gloam).stream().allMatch(ItemStack::isEmpty),
                "only empty slots between the drone and the Gloam items: " + lastDrones + " to " + gloam);
            int end = indexOf(items, ElsewhereItems.UMBRA_GRASS);
            check(failures, end > gloam && end % 9 == 0, "the End's blocks start a row after the Gloam items: index " + end);
            checkBannerRow(failures, items, end / 9 - 1, ElsewhereItems.UMBRA_GRASS, "elsewhere");
            int lastGloam = end - 1;
            while (lastGloam > gloam && items.get(lastGloam).isEmpty())
                lastGloam--;
            check(failures, lastGloam > gloam && lastGloam < end - 9,
                "a banner row between the Gloam items and the End's blocks: " + lastGloam + " to " + end);
            context.takeScreenshot("creative_banner");
            // open it again: the same rows, none added
            List<ItemStack> again = open(context, ours);
            check(failures, again.size() == items.size() && indexOf(again, ElsewhereItems.CLONING_CHAMBER) == gloam,
                "the same rows after reopening: " + again.size() + " slots, was " + items.size());
            List<ItemStack> other = open(context, CreativeModeTabs.getDefaultTab());
            check(failures, !other.isEmpty() && !other.getFirst().isEmpty(), "other tabs keep their first row");
            context.runOnClient(mc -> mc.gui.setScreen(null));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Creative banner test failed: " + failures);
        LOGGER.info("Creative banner test passed");
    }

    /** Checks {@code row} is empty, for a banner, and {@code first} starts the row after it. */
    private static void checkBannerRow(List<String> failures, List<ItemStack> items, int row, Item first, String name) {
        int start = row * 9;
        boolean fits = row >= 0 && items.size() > start + 9;
        check(failures, fits && items.subList(start, start + 9).stream().allMatch(ItemStack::isEmpty),
            name + ": row " + row + " is empty for the banner");
        check(failures, fits && items.get(start + 9).is(first),
            name + ": the items start on the row after it: " + (fits ? items.get(start + 9) : "none"));
    }

    private static int indexOf(List<ItemStack> items, Item item) {
        for (int i = 0; i < items.size(); i++)
            if (items.get(i).is(item))
                return i;
        return -1;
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
