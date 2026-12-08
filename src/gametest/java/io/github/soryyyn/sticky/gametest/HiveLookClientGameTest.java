package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.client.hive.HiveCTBehaviour;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.honey.StickyFluids;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Joined hive blocks look like one hive (connected textures, like Create's fluid tanks): a 3x3x2 hive, a lone hive
 * pushed against it that must not join it, a 1x1x3 tower and a lone hive. Checks which way each face joins on the
 * client, takes screenshots, then breaks a corner off the big hive and screenshots how it splits.
 */
public class HiveLookClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos BIG = new BlockPos(0, Y1, 0);
    private static final BlockPos AGAINST = new BlockPos(3, Y1, 2);
    private static final BlockPos TOWER = new BlockPos(6, Y1, 1);
    private static final BlockPos LONE = new BlockPos(9, Y1, 1);

    private final List<String> failures = new ArrayList<>();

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
            for (String command : scene())
                server.runCommand(command);
            context.waitTicks(20);
            // pushed against the big hive once it has formed: a lone block can't make it 4 wide, so it stays apart
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(AGAINST,
                StickyBlocks.APIARY.defaultBlockState()));
            context.waitTicks(20);

            server.runOnServer(s -> {
                ApiaryBlockEntity big = hive(s, BIG);
                check(big != null && big.isController() && big.getWidth() == 3 && big.getHeight() == 2,
                    "big hive is 3x3x2: " + size(big));
                ApiaryBlockEntity against = hive(s, AGAINST);
                check(against != null && against.isController() && against.getWidth() == 1,
                    "hive pushed against it stays alone: " + size(against));
                ApiaryBlockEntity tower = hive(s, TOWER);
                check(tower != null && tower.isController() && tower.getWidth() == 1 && tower.getHeight() == 3,
                    "tower is 1x1x3: " + size(tower));
            });

            // how many ways each face joins: the client must see the hive as one block per face
            context.runOnClient(mc -> {
                joins(mc, BIG.offset(1, 1, 1), Direction.UP, 4, "big hive's top middle joins all four ways");
                joins(mc, BIG.offset(0, 1, 0), Direction.UP, 2, "big hive's top corner joins two ways");
                joins(mc, BIG.offset(1, 0, 2), Direction.SOUTH, 3, "big hive's bottom middle (south) joins three ways");
                joins(mc, BIG.offset(1, 1, 2), Direction.SOUTH, 3, "big hive's top middle (south) joins three ways");
                joins(mc, BIG.offset(2, 0, 2), Direction.SOUTH, 2,
                    "big hive's corner next to the other hive joins only its own blocks");
                joins(mc, BIG.offset(0, 0, 0), Direction.DOWN, 2, "big hive's bottom corner joins two ways");
                joins(mc, AGAINST, Direction.SOUTH, 0, "hive pushed against the big one doesn't join it (south)");
                joins(mc, AGAINST, Direction.UP, 0, "hive pushed against the big one doesn't join it (top)");
                joins(mc, TOWER.above(), Direction.SOUTH, 2, "tower middle joins up and down");
                joins(mc, TOWER.above(2), Direction.SOUTH, 1, "tower top joins down");
                joins(mc, TOWER.above(2), Direction.UP, 0, "tower top face is a plain hive top");
                joins(mc, LONE, Direction.SOUTH, 0, "lone hive side is plain");
                joins(mc, LONE, Direction.UP, 0, "lone hive top is plain");
            });
            shot(context, server, "hive_joined", new Vec3(5, Y + 4, 10), new Vec3(4.5, Y1 + 0.5, 1.5));
            shot(context, server, "hive_joined_top", new Vec3(1.5, Y + 8, 7), new Vec3(1.5, Y1 + 2, 1.5));

            // the honey inside shows through the glass lid and the windows, like the fluid in a Create tank
            server.runOnServer(s -> {
                ApiaryBlockEntity big = hive(s, BIG);
                ApiaryBlockEntity tower = hive(s, TOWER);
                check(big != null && big.honey().fill(big.honey().capacityMillibuckets() / 2) > 0, "big hive half full");
                check(tower != null && tower.honey().fill(StickyFluids.ROYAL_JELLY,
                    tower.honey().capacityMillibuckets() * 3 / 4) > 0, "tower three quarters full of jelly");
            });
            // a hive sends its honey to clients on every tenth game tick
            context.waitTicks(30);
            context.runOnClient(mc -> {
                check(mc.level.getBlockEntity(BIG) instanceof ApiaryBlockEntity big && big.isController()
                    && big.honey().millibuckets() > 0, "client sees the big hive's honey");
                check(mc.level.getBlockEntity(TOWER) instanceof ApiaryBlockEntity tower && tower.isController()
                    && tower.honey().royalJelly(), "client sees the tower's jelly");
            });
            shot(context, server, "hive_honey", new Vec3(5, Y + 4, 10), new Vec3(4.5, Y1 + 0.5, 1.5));
            shot(context, server, "hive_honey_top", new Vec3(1.5, Y + 8, 7), new Vec3(1.5, Y1 + 2, 1.5));
            shot(context, server, "hive_honey_close", new Vec3(1.5, Y1 + 0.2, 5), new Vec3(1.5, Y1 + 0.6, 1.5));

            // a corner broken off: the big hive splits and every piece looks like its own hive again
            server.runOnServer(s -> s.overworld().destroyBlock(BIG.offset(2, 1, 2), false));
            context.waitTicks(20);
            server.runOnServer(s -> {
                ApiaryBlockEntity big = hive(s, BIG);
                check(big != null && !(big.getWidth() == 3 && big.getHeight() == 2), "big hive split: " + size(big));
                Set<BlockPos> pieces = new java.util.LinkedHashSet<>();
                for (BlockPos pos : BlockPos.betweenClosed(BIG, BIG.offset(2, 1, 2))) {
                    ApiaryBlockEntity piece = hive(s, pos);
                    if (piece != null && pieces.add(piece.getBlockPos().immutable()))
                        LOGGER.info("piece at {}: {}", piece.getBlockPos(), size(piece));
                }
            });
            shot(context, server, "hive_split", new Vec3(5, Y + 4, 10), new Vec3(4.5, Y1 + 0.5, 1.5));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Hive look test failed: " + failures);
        LOGGER.info("Hive look test passed");
    }

    /** Checks in how many directions (up, down, left, right) a face of the hive block at pos joins its neighbours. */
    private void joins(Minecraft mc, BlockPos pos, Direction face, int expected, String what) {
        HiveCTBehaviour ct = new HiveCTBehaviour();
        BlockState state = mc.level.getBlockState(pos);
        int context = ct.buildContext(mc.level, pos, state, face, ct.getDataType(mc.level, pos, state, face));
        int ways = Integer.bitCount(context & 15);
        check(state.is(StickyBlocks.APIARY) && ways == expected, what + ": " + ways + " (context " + context
            + ", " + state + ")");
    }

    private static String size(ApiaryBlockEntity hive) {
        return hive == null ? "none" : hive.getWidth() + "x" + hive.getWidth() + "x" + hive.getHeight();
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }

    private static ApiaryBlockEntity hive(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockEntity(pos) instanceof ApiaryBlockEntity hive ? hive.getControllerBE() : null;
    }

    private static List<String> scene() {
        List<String> c = new ArrayList<>(List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -6 " + Y + " -6 16 " + Y + " 14 minecraft:smooth_stone",
            "fill -6 " + Y1 + " -6 16 " + (Y + 12) + " 14 minecraft:air"));
        for (BlockPos pos : BlockPos.betweenClosed(BIG, BIG.offset(2, 1, 2)))
            c.add(setblock(pos));
        for (int up = 0; up < 3; up++)
            c.add(setblock(TOWER.above(up)));
        c.add(setblock(LONE));
        c.add("tp @a 5 " + Y1 + " 10");
        return c;
    }

    private static String setblock(BlockPos pos) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " create_sticky:apiary";
    }

    private static void shot(ClientGameTestContext context, TestServerContext server, String name, Vec3 feet,
        Vec3 target) {
        server.runOnServer(s -> look(player(s), feet, target));
        context.waitTicks(30);
        context.takeScreenshot(name);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
    }
}
