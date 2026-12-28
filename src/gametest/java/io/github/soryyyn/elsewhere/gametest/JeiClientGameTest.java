package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.client.compat.jei.ElsewhereJeiPlugin;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.MachineParts;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;

/**
 * The JEI pages: cloning has one for every mob with a spawn egg but the bosses, and every machine part and Liquid Rubber have one
 * that shows how they are made. A screenshot of each. Needs JEI: run with {@code -Pwith_jei} (skipped without it).
 */
public class JeiClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        if (!FabricLoader.getInstance().isModLoaded("jei")) {
            LOGGER.info("JEI test skipped: JEI isn't loaded (run with -Pwith_jei)");
            return;
        }
        List<String> failures = new ArrayList<>();
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            context.waitFor(mc -> ElsewhereJeiPlugin.pages("cloning") >= 0, 600);
            long cloning = context.computeOnClient(mc -> ElsewhereJeiPlugin.pages("cloning"));
            check(failures, cloning >= 50, "a cloning page for every mob: " + cloning);
            String undrawn = context.computeOnClient(mc -> io.github.soryyyn.elsewhere.client.compat.jei.CloningCategory
                .recipes().stream().map(clone -> {
                    String problem = io.github.soryyyn.elsewhere.client.compat.jei.CloningCategory.drawProblem(
                        clone.type());
                    return problem == null ? null : clone.type().toShortString() + ": " + problem;
                }).filter(java.util.Objects::nonNull).toList().toString());
            check(failures, undrawn.equals("[]"), "every mob's copy can be drawn: " + undrawn);
            for (String category : List.of("cloning", "destabilizing")) {
                boolean shown = context.computeOnClient(mc -> ElsewhereJeiPlugin.show(category));
                check(failures, shown, "JEI opens " + category);
                context.waitTicks(20);
                context.takeScreenshot("jei_" + category);
            }
            long destabilizing = context.computeOnClient(mc -> ElsewhereJeiPlugin.pages("destabilizing"));
            check(failures, destabilizing == 3, "a destabilizing page each for pearls, cobblestone and obsidian: " + destabilizing);
            long mixing = context.computeOnClient(mc -> ElsewhereJeiPlugin.showMixing(ElsewhereItems.STABILIZED_MATTER));
            check(failures, mixing == 1, "one mixing recipe takes Stabilized Matter: " + mixing);
            context.waitTicks(20);
            context.takeScreenshot("jei_stabilized_matter");
            machineParts(context, failures);
        }
        if (!failures.isEmpty())
            throw new AssertionError("JEI test failed: " + failures);
        LOGGER.info("JEI test passed");
    }

    private static void machineParts(ClientGameTestContext context, List<String> failures) {
        // Arrange
        Map<Item, String> made = new LinkedHashMap<>();
        made.put(DepthsBlocks.HULL_CASING.asItem(), "create:item_application");
        made.put(MachineParts.AIRTIGHT_SEAL, "create:packing");
        made.put(MachineParts.ONE_WAY_VALVE, "create:sequenced_assembly");
        made.put(MachineParts.LEATHER_PRESSURE_INDICATOR, "create:sequenced_assembly");
        made.put(MachineParts.DRIFTSILVER_SHEET, "create:pressing");
        made.put(MachineParts.MATTER_CELL, "create:sequenced_assembly");
        made.put(ElsewhereItems.END_STONE_DUST, "create:crushing");
        made.put(ElsewhereItems.STABILIZED_MATTER, "create:mixing");

        // Act & Assert
        made.forEach((part, kind) -> {
            int pages = context.computeOnClient(mc -> ElsewhereJeiPlugin.showMaking(part, kind));
            check(failures, pages == 1, "JEI shows how " + part + " is made, on a page of " + kind + ": " + pages);
            context.getInput().setCursorPos(1, 1);
            context.waitTicks(20);
            context.takeScreenshot("jei_" + BuiltInRegistries.ITEM.getKey(part).getPath());
        });
        int rubber = context.computeOnClient(mc -> ElsewhereJeiPlugin.showMaking(ElsewhereFluids.LIQUID_RUBBER, "create:mixing"));
        check(failures, rubber == 1, "JEI shows how Liquid Rubber is mixed: " + rubber);
        context.waitTicks(20);
        context.takeScreenshot("jei_liquid_rubber");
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
