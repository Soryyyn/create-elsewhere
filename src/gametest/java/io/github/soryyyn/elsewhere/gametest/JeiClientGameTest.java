package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.client.compat.jei.ElsewhereJeiPlugin;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.unmaker.Unmaking;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

/**
 * The JEI pages: cloning has one for every mob with a spawn egg but the bosses. A screenshot of it. Needs JEI: run
 * with {@code -Pwith_jei} (skipped without it).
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
            long unmaking = context.computeOnClient(mc -> ElsewhereJeiPlugin.pages("unmaking"));
            int unmade = singleplayer.getServer().computeOnServer(s -> Unmaking.onServer().all().size());
            check(failures, unmaking == unmade, "an unmaking page for each of the " + unmade + " items that come apart: " + unmaking);
            for (String category : List.of("cloning", "unmaking")) {
                boolean shown = context.computeOnClient(mc -> ElsewhereJeiPlugin.show(category));
                check(failures, shown, "JEI opens " + category);
                context.waitTicks(20);
                context.takeScreenshot("jei_" + category);
            }
            long mixing = context.computeOnClient(mc -> ElsewhereJeiPlugin.showMixing(ElsewhereItems.COAGULATED_GLOAM));
            check(failures, mixing == 1, "one mixing recipe takes Coagulated Gloam: " + mixing);
            context.waitTicks(20);
            context.takeScreenshot("jei_coagulated_gloam");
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
