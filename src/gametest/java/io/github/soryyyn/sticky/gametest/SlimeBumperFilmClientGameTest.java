package io.github.soryyyn.sticky.gametest;

import static io.github.soryyyn.sticky.gametest.SlimeBumperClientGameTest.Y1;

import com.mojang.logging.LogUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Slime Bumper's machines filmed, a screenshot a tick ({@code bumper_<scene>_<n>}) for a video: the piston, the
 * rope pulley, the gantry, the bearing wiper and the minecart. Runs only when {@code -PonlyTest} names it.
 */
public class SlimeBumperFilmClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skipUnlessNamed(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            SlimeBumperClientGameTest.build(context, server);
            film(context, server, "piston", 140, new Vec3(7.5, Y1 + 1.6, -2.2), new Vec3(7.5, Y1 + 0.3, 2.5));
            film(context, server, "pulley", 120, new Vec3(18.8, Y1 + 2.8, -2.6), new Vec3(14.5, Y1 + 2.6, 2.5));
            film(context, server, "gantry", 140, new Vec3(7.0, Y1 + 3.2, 16.0), new Vec3(7.0, Y1 + 1.4, 10.5));
            film(context, server, "bearing", 120, new Vec3(24.5, Y1 + 5.5, 18.0), new Vec3(24.5, Y1 + 0.8, 12.5));
            server.runCommand("summon minecraft:minecart 25.5 " + Y1 + " 20.5 {Motion:[0.5d,0.0d,0.0d]}");
            film(context, server, "minecart", 70, new Vec3(26.5, Y1 + 2.4, 25.0), new Vec3(28.0, Y1 + 0.2, 20.5));
        }
        LOGGER.info("Slime Bumper film done");
    }

    /** {@code frames} screenshots, one a tick, from a camera standing at {@code feet} looking at {@code target}. */
    private static void film(ClientGameTestContext context, TestServerContext server, String scene, int frames,
        Vec3 feet, Vec3 target) {
        server.runOnServer(s -> SlimeBumperClientGameTest.look(SlimeBumperClientGameTest.player(s), feet, target));
        context.waitTicks(2);
        for (int i = 0; i < frames; i++)
            // a screenshot runs a tick itself
            context.takeScreenshot(String.format("bumper_%s_%03d", scene, i));
    }
}
