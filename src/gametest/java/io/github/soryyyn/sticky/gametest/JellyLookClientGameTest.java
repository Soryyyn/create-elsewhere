package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.honey.StickyFluids;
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
 * A look at Royal Jelly next to honey, for the screenshots only: the Royal Jelly Block next to a honey block, a pool of
 * Royal Jelly next to a pool of Create's honey, and an apiary full of each.
 */
public class JellyLookClientGameTest implements FabricClientGameTest {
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
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "fill -8 " + Y + " -8 8 " + Y + " 8 minecraft:smooth_stone",
                "fill -8 " + Y1 + " -8 8 " + (Y + 10) + " 8 minecraft:air",
                // blocks: jelly left, honey right
                "setblock -1 " + Y1 + " 0 create_sticky:royal_jelly_block",
                "setblock 1 " + Y1 + " 0 minecraft:honey_block",
                // pools sunk into the floor, 2x2 each
                "fill -3 " + Y + " 3 -2 " + Y + " 4 create_sticky:royal_jelly",
                "fill 2 " + Y + " 3 3 " + Y + " 4 create:honey",
                // an apiary of each, 2 high
                "fill -4 " + Y1 + " -3 -4 " + (Y1 + 1) + " -3 create_sticky:apiary",
                "fill 4 " + Y1 + " -3 4 " + (Y1 + 1) + " -3 create_sticky:apiary",
                // falls from a ledge, to see the flowing texture
                "fill -7 " + Y1 + " 0 -7 " + (Y1 + 2) + " 0 minecraft:smooth_stone",
                "setblock -7 " + (Y1 + 3) + " 0 create_sticky:royal_jelly",
                "fill 7 " + Y1 + " 0 7 " + (Y1 + 2) + " 0 minecraft:smooth_stone",
                "setblock 7 " + (Y1 + 3) + " 0 create:honey",
                // the buckets, in item frames on a wall
                "fill -1 " + Y1 + " -6 1 " + (Y1 + 1) + " -6 minecraft:smooth_stone",
                "summon item_frame -1 " + (Y1 + 1) + " -5 {Facing:3b,Item:{id:\"create_sticky:royal_jelly_bucket\",count:1}}",
                "summon item_frame 1 " + (Y1 + 1) + " -5 {Facing:3b,Item:{id:\"create:honey_bucket\",count:1}}"))
                server.runCommand(command);
            context.waitTicks(20);
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(new BlockPos(-4, Y1, -3)) instanceof ApiaryBlockEntity jelly)
                    jelly.honey().fill(StickyFluids.ROYAL_JELLY, jelly.honey().capacityMillibuckets() * 3 / 4);
                if (s.overworld().getBlockEntity(new BlockPos(4, Y1, -3)) instanceof ApiaryBlockEntity honey)
                    honey.honey().fill(honey.honey().capacityMillibuckets() * 3 / 4);
            });
            context.waitTicks(10);
            boolean honeySounds = server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(-1, Y1, 0))
                .getSoundType() == net.minecraft.world.level.block.SoundType.HONEY_BLOCK);
            if (!honeySounds)
                throw new AssertionError("a Royal Jelly block sounds like a honey block");
            shot(context, server, "jelly_overview", new Vec3(0.5, Y1 + 3, 8.5), new Vec3(0.5, Y1, 0));
            shot(context, server, "jelly_blocks", new Vec3(0.5, Y1 + 1.2, 3), new Vec3(0, Y1 + 0.5, 0.5));
            shot(context, server, "jelly_pools", new Vec3(0.5, Y1 + 1.5, 7), new Vec3(0.5, Y + 0.8, 4));
            shot(context, server, "jelly_apiaries", new Vec3(0.5, Y1 + 4.5, 0.5), new Vec3(0.5, Y1 + 1.5, -2.5));
            shot(context, server, "jelly_falls", new Vec3(0.5, Y1 + 2, 6), new Vec3(0.5, Y1 + 1.5, 0));
            shot(context, server, "jelly_buckets", new Vec3(0.5, Y1 + 1, -3), new Vec3(0, Y1 + 1.5, -5.5));
        }
        LOGGER.info("Jelly look test passed");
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
