package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.client.compat.jei.StickyJeiPlugin;
import io.github.soryyyn.sticky.honey.BulkWaxing;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

/**
 * The JEI pages: bulk waxing has a page for everything waxing makes, cloning one for every mob with a spawn egg but
 * the bosses. Screenshots of both, and of Quick Ox's recipes (filled with Swiftness). Needs JEI: run with {@code -Pwith_jei} (skipped without it).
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
            context.waitFor(mc -> StickyJeiPlugin.pages("bulk_waxing") >= 0, 600);
            long waxing = context.computeOnClient(mc -> StickyJeiPlugin.pages("bulk_waxing"));
            long cloning = context.computeOnClient(mc -> StickyJeiPlugin.pages("cloning"));
            int made = BulkWaxing.recipes().size();
            check(failures, waxing == made && made >= 40, "a waxing page for everything waxing makes: " + waxing
                + " of " + made);
            check(failures, cloning >= 50, "a cloning page for every mob: " + cloning);
            String undrawn = context.computeOnClient(mc -> io.github.soryyyn.sticky.client.compat.jei.CloningCategory
                .recipes().stream().map(clone -> {
                    String problem = io.github.soryyyn.sticky.client.compat.jei.CloningCategory.drawProblem(
                        clone.type());
                    return problem == null ? null : clone.type().toShortString() + ": " + problem;
                }).filter(java.util.Objects::nonNull).toList().toString());
            check(failures, undrawn.equals("[]"), "every mob's copy can be drawn: " + undrawn);
            for (String category : List.of("bulk_waxing", "cloning")) {
                boolean shown = context.computeOnClient(mc -> StickyJeiPlugin.show(category));
                check(failures, shown, "JEI opens " + category);
                context.waitTicks(20);
                context.takeScreenshot("jei_" + category);
            }
            // Quick Ox: the spout fills it with Swiftness
            boolean ox = context.computeOnClient(mc -> StickyJeiPlugin.showRecipesOf(
                io.github.soryyyn.sticky.registry.StickyItems.QUICK_OX));
            check(failures, ox, "JEI opens the recipes for Quick Ox");
            context.waitTicks(20);
            context.takeScreenshot("jei_quick_ox");
        }
        if (!failures.isEmpty())
            throw new AssertionError("JEI test failed: " + failures);
        LOGGER.info("JEI test passed");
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
