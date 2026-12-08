package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.tracks.HoneyedTracks;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * A look at honeyed track, for the screenshots: the honey should sit on the rails, on straight, diagonal, sloped and
 * crossing track, and thin out where it runs on into plain track; with a plain straight track to compare.
 */
public class TrackLookClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            List<String> commands = new ArrayList<>(List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "fill -10 " + Y + " -12 10 " + Y + " 10 minecraft:smooth_stone",
                "fill -10 " + Y1 + " -12 10 " + (Y + 10) + " 10 minecraft:air",
                // straight: honeyed in the middle, running on into plain track both ways, and plain behind it
                "fill -3 " + Y1 + " -4 3 " + Y1 + " -4 create:track[shape=xo]",
                "fill -1 " + Y1 + " -8 1 " + Y1 + " -8 create:track[shape=xo]",
                // a slope up to the north
                "setblock 6 " + Y1 + " 1 create:track[shape=an]",
                "setblock 6 " + (Y1 + 1) + " 0 create:track[shape=an]",
                "fill 5 " + Y1 + " -1 7 " + Y1 + " -1 minecraft:smooth_stone",
                "setblock 6 " + (Y1 + 1) + " -1 create:track[shape=zo]",
                // a crossing
                "setblock 0 " + Y1 + " 4 create:track[shape=cr_o]"));
            // a diagonal, honeyed in the middle
            for (int i = -2; i <= 2; i++)
                commands.add("setblock " + (-6 + i) + " " + Y1 + " " + i + " create:track[shape=pd]");
            commands.forEach(server::runCommand);
            context.waitTicks(10);
            server.runOnServer(s -> {
                List<BlockPos> honey = new ArrayList<>();
                for (int x = -1; x <= 1; x++)
                    honey.add(new BlockPos(x, Y1, -4));
                honey.add(new BlockPos(6, Y1, 1));
                honey.add(new BlockPos(6, Y1 + 1, 0));
                honey.add(new BlockPos(6, Y1 + 1, -1));
                honey.add(new BlockPos(0, Y1, 4));
                for (int i = -1; i <= 1; i++)
                    honey.add(new BlockPos(-6 + i, Y1, i));
                for (BlockPos pos : honey)
                    check(HoneyedTracks.add(s.overworld(), pos), "honeys the track at " + pos.toShortString());
            });
            context.waitTicks(10);
            shot(context, server, "track_overview", new Vec3(0.5, Y1 + 6, 11), new Vec3(0, Y1, -1));
            shot(context, server, "track_straight", new Vec3(0.5, Y1 + 1.5, -1.5), new Vec3(0.5, Y1, -4.5));
            shot(context, server, "track_straight_close", new Vec3(2.8, Y1 + 0.8, -2.6), new Vec3(1.5, Y1 + 0.3, -3.6));
            shot(context, server, "track_diagonal", new Vec3(-3, Y1 + 2, 3.5), new Vec3(-6, Y1, 0.5));
            shot(context, server, "track_slope", new Vec3(9.5, Y1 + 2, 3.5), new Vec3(6.5, Y1 + 0.8, 0.5));
            shot(context, server, "track_crossing", new Vec3(2.5, Y1 + 2.5, 7.5), new Vec3(0.5, Y1, 4.5));
        }
        LOGGER.info("Track look test passed");
    }

    private static void check(boolean ok, String what) {
        if (!ok)
            throw new AssertionError(what);
    }

    private static void shot(ClientGameTestContext context, TestServerContext server, String name, Vec3 feet,
        Vec3 target) {
        server.runOnServer(s -> {
            ServerPlayer player = player(s);
            Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
            Vec3 d = target.subtract(eye);
            float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
            float pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
        });
        context.waitTicks(30);
        context.takeScreenshot(name);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }
}
