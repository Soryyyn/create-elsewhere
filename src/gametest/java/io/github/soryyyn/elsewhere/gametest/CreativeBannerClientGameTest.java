package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.mixin.CreativeModeInventoryScreenAccessor;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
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
 * The banners in the mod's creative tab: the row over each section is left empty for its banner and the items start on the next, with
 * no gap between them. Every item of the mod is there once. Other tabs are left as they are. Screenshots: creative_banner,
 * creative_middle, creative_end.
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
            Item first = ElsewhereCreativeTab.shown().getFirst().asItem();
            int at = 0;
            for (ElsewhereCreativeTab.Section section : ElsewhereCreativeTab.SECTIONS) {
                int start = at + 9, end = start + section.items().size();
                check(failures, items.size() >= end && items.subList(at, start).stream().allMatch(ItemStack::isEmpty),
                    "the row over " + section.name() + " is empty for its banner");
                check(failures, items.size() >= end && IntStream.range(0, section.items().size())
                    .allMatch(i -> items.get(start + i).is(section.items().get(i).asItem())), "its items start on the row after it, with no gap");
                at = Math.ceilDiv(end, 9) * 9;
            }
            List<Item> shown = items.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::getItem).toList();
            Set<Item> missing = BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(CreateElsewhere.ID))
                .collect(Collectors.toSet());
            missing.removeAll(shown);
            check(failures, Set.copyOf(shown).size() == shown.size(), "no item is there twice: " + shown);
            check(failures, missing.isEmpty(), "no item of the mod is missing: " + missing);
            context.takeScreenshot("creative_banner");
            context.runOnClient(mc -> ((CreativeModeInventoryScreen) mc.gui.screen()).getMenu().scrollTo(0.35F));
            context.waitTicks(2);
            context.takeScreenshot("creative_middle");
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
