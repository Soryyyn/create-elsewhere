package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.api.behaviour.display.DisplaySource;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.zurrtum.create.content.redstone.displayLink.DisplayLinkContext;
import com.zurrtum.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.zurrtum.create.content.trains.display.FlapDisplayBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.sticky.flight.BeeFlights;
import io.github.soryyyn.sticky.flight.FlightTimes;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.hive.ApiaryInventory;
import io.github.soryyyn.sticky.hive.HiveUpgrade;
import io.github.soryyyn.sticky.registry.StickyDisplaySources;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Apiary's flight board: a Display Link on the hive writes its bees out to a Display Board, soonest landing first,
 * with where each flies and what it carries; on a sign it's a line per bee.
 */
public class FlightBoardClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos HOME = new BlockPos(0, Y1, 0);
    private static final BlockPos FAR = new BlockPos(60, Y1, 0);
    private static final BlockPos NEAR = new BlockPos(-14, Y1, -6);
    private static final BlockPos LINK = HOME.south();
    /** The board's top left block, seen from the front (south). */
    private static final BlockPos BOARD = new BlockPos(-3, Y1 + 1, 4);
    private static final int WIDTH = 6;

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
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode creative @a",
                "fill -20 " + Y + " -10 64 " + Y + " 16 minecraft:smooth_stone",
                "fill -20 " + Y1 + " -10 64 " + (Y + 16) + " 16 minecraft:air",
                at("create_sticky:apiary", HOME), at("create_sticky:apiary", FAR), at("create_sticky:apiary", NEAR),
                at("create:display_link[facing=south]", LINK),
                // a WIDTH by 2 Display Board, facing (its front) south, turned like a cogwheel
                // by a cogwheel beside it on a creative motor
                "fill " + BOARD.getX() + " " + (Y1 + 1) + " " + BOARD.getZ() + " " + (BOARD.getX() + WIDTH - 1) + " "
                    + (Y1 + 1) + " " + BOARD.getZ() + " create:display_board[facing=south,down=true]",
                "fill " + BOARD.getX() + " " + Y1 + " " + BOARD.getZ() + " " + (BOARD.getX() + WIDTH - 1) + " "
                    + Y1 + " " + BOARD.getZ() + " create:display_board[facing=south,up=true]",
                at("create:cogwheel[axis=z]", new BlockPos(BOARD.getX() + WIDTH, Y1, BOARD.getZ())),
                at("create:creative_motor[facing=south]", new BlockPos(BOARD.getX() + WIDTH, Y1, BOARD.getZ() - 1))))
                server.runCommand(command);
            context.waitTicks(10);
            // a Display Board needs a fast turn
            server.runOnServer(s -> ((CreativeMotorBlockEntity) s.overworld()
                .getBlockEntity(BOARD.offset(WIDTH, -1, -1))).generatedSpeed.setValue(64));
            context.waitTicks(10);
            StringBuilder seen = new StringBuilder();
            for (int blocks : new int[]{0, 10, 20, 28, 29, 48, 100, 200})
                seen.append(blocks).append(" blocks: ")
                    .append(FlightTimes.plan(Level.OVERWORLD, Vec3.ZERO, Level.OVERWORLD, new Vec3(blocks, 0, 0)).ticks())
                    .append(" ticks; ");
            LOGGER.info("Overworld trip times: {}", seen);

            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ApiaryBlockEntity home = hive(level, HOME);
                home.setAddress("Home");
                for (int i = 0; i < 4; i++)
                    home.inventory.putBee();
                home.inventory.setItem(ApiaryInventory.slotOf(HiveUpgrade.COMPASS_FRAME),
                    new ItemStack(HiveUpgrade.COMPASS_FRAME.item()));
                home.honey().fill(4000);
                hive(level, FAR).setAddress("Far Farm");
                hive(level, NEAR).setAddress("Mill");
                List<DisplaySource> sources = DisplaySource.getAll(level, HOME);
                check(sources.contains(StickyDisplaySources.APIARY_FLIGHTS), "the Apiary offers its flight board");
                DisplayLinkBlockEntity link = (DisplayLinkBlockEntity) level.getBlockEntity(LINK);
                check(link.getSourcePosition().equals(HOME), "the display link reads the hive");
                link.target(BOARD);
                link.activeSource = StickyDisplaySources.APIARY_FLIGHTS;
                link.targetLine = 0;
                check(level.getBlockEntity(BOARD) instanceof FlapDisplayBlockEntity board
                    && board.isSpeedRequirementFulfilled(), "the Display Board turns");
                home.inventory.wait(box(new ItemStack(Items.COBBLESTONE, 64), "Far Farm"));
                home.inventory.wait(box(new ItemStack(Items.WHEAT, 32), "Mill"));
                home.inventory.wait(box(new ItemStack(Items.DIAMOND, 3), "@" + player(s).getGameProfile().name()));
                look(player(s), new Vec3(0, Y1, 10), new Vec3(0, Y1 + 0.8, BOARD.getZ() + 0.5));
            });
            waitUntil(context, server, s -> BeeFlights.get(s).size() == 3, 200, "three bees leave");
            server.runOnServer(s -> {
                DisplayLinkBlockEntity link = (DisplayLinkBlockEntity) s.overworld().getBlockEntity(LINK);
                link.updateGatheredData();
                List<String> lines = text(s, link);
                LOGGER.info("Flight board: {}", lines);
                check(lines.size() == 3, "a line per bee: " + lines);
                check(lines.stream().anyMatch(line -> line.contains("Far Farm") && line.contains("64 Cobblestone")),
                    "the bee to Far Farm and its cobblestone");
                check(lines.stream().anyMatch(line -> line.contains("Mill") && line.contains("32 Wheat")),
                    "the bee to the Mill and its wheat");
                check(lines.stream().anyMatch(line -> line.contains("@") && line.contains("3 Diamond")),
                    "the bee to the player and its diamonds");
                check(lines.getFirst().contains("Mill") || lines.getFirst().contains("@"),
                    "the soonest landing first: " + lines.getFirst());
            });
            context.waitTicks(25);
            context.takeScreenshot("flight_board");

            // once delivered, the bees fly home: the board says so
            waitUntil(context, server, s -> {
                DisplayLinkBlockEntity link = (DisplayLinkBlockEntity) s.overworld().getBlockEntity(LINK);
                return text(s, link).stream().anyMatch(line -> line.contains("Home") && line.contains("-"));
            }, 400, "a bee on its way home shows as Home, carrying nothing");
            context.waitTicks(30);
            context.takeScreenshot("flight_board_home");
        }
        if (!failures.isEmpty())
            throw new AssertionError("Flight board test failed: " + String.join("; ", failures));
        LOGGER.info("Flight board test passed");
    }

    /** What the board would show as plain lines (on a sign or lectern). */
    private static List<String> text(MinecraftServer s, DisplayLinkBlockEntity link) {
        DisplayLinkContext linkContext = new DisplayLinkContext(s.overworld(), link);
        List<String> lines = new ArrayList<>();
        for (MutableComponent line : StickyDisplaySources.APIARY_FLIGHTS.provideText(linkContext,
            new DisplayTargetStats(8, 40, null)))
            lines.add(line.getString());
        return lines;
    }

    private static String at(String block, BlockPos pos) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static ItemStack box(ItemStack stack, String address) {
        ItemStack box = PackageItem.containing(List.of(stack));
        PackageItem.addAddress(box, address);
        return box;
    }

    private void waitUntil(ClientGameTestContext context, TestServerContext server,
        Function<MinecraftServer, Boolean> condition, int maxTicks, String what) {
        for (int waited = 0; waited <= maxTicks; waited += 2) {
            if (server.computeOnServer(condition::apply)) {
                check(true, what + " (" + waited + " ticks)");
                return;
            }
            context.waitTicks(2);
        }
        check(false, what + " (not within " + maxTicks + " ticks)");
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }

    private static ApiaryBlockEntity hive(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ApiaryBlockEntity hive ? hive : null;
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
