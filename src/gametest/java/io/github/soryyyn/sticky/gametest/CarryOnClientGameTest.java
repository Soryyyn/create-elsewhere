package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.flight.BeeFlights;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.link.HiveLinkItem;
import io.github.soryyyn.sticky.link.LinkedHive;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyEntityTypes;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.common.carry.PickupHandler;
import tschipp.carryon.common.carry.PlacementHandler;
import tschipp.carryon.common.config.ListHandler;

/**
 * With Carry On (runClientGameTest -Pcarryon), through its own pickup and placing code: a hive of one block is
 * carried with its address, bees and honey, while one block of a bigger hive and courier bees can't be picked up.
 * While the hive is carried its bee out flying waits for it; put down somewhere else, the bee comes home there, the
 * directory and an old Hive Link find it there. Carried on into the Nether, both old spots lead to it. Without Carry
 * On there is nothing to test.
 */
public class CarryOnClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos LONE = new BlockPos(0, Y1, 0);
    private static final BlockPos TALL = new BlockPos(6, Y1, 0);
    private static final BlockPos PUT_DOWN = new BlockPos(0, Y1, 6);
    private static final BlockPos IN_NETHER = new BlockPos(0, 101, 3);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        if (!FabricLoader.getInstance().isModLoaded("carryon")) {
            LOGGER.info("Carry On test skipped: Carry On is not installed");
            return;
        }
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode creative @a",
                "fill -6 " + Y + " -6 20 " + Y + " 20 minecraft:smooth_stone",
                "fill -6 " + Y1 + " -6 20 " + (Y + 10) + " 20 minecraft:air",
                "setblock 0 " + Y1 + " 0 create_sticky:apiary",
                "setblock 6 " + Y1 + " 0 create_sticky:apiary",
                "setblock 6 " + (Y1 + 1) + " 0 create_sticky:apiary",
                "tp @a 2 " + Y1 + " 3"))
                server.runCommand(command);
            context.waitTicks(20);

            // a lone hive named Alpha, with a bee, honey and a package for the player: its bee flies off
            server.runOnServer(s -> {
                ApiaryBlockEntity hive = hive(s, LONE);
                hive.addressFilter = "Alpha";
                hive.filterChanged();
                hive.addBee(BeeVariant.COMMON);
                hive.addBee(BeeVariant.COMMON);
                hive.honey().fill(4000);
                ItemStack box = PackageItem.containing(List.of(new ItemStack(Items.DIRT, 8)));
                PackageItem.addAddress(box, "@" + player(s).getGameProfile().name());
                hive.receive(box, true);
                check(!ListHandler.isPermitted(StickyEntityTypes.COURIER_BEE.create(s.overworld(),
                    EntitySpawnReason.COMMAND)), "Carry On may not pick up courier bees");
            });
            waitUntil(context, server, s -> BeeFlights.get(s).from(global(s, LONE)).size() == 1, 60,
                "a bee flies off with the package");

            // one block of the tall hive stays; the lone hive goes into the player's arms
            server.runOnServer(s -> {
                player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                keyPressed(player(s));
            });
            // Carry On acts once a tick, and pressing the key counts as this tick's action
            context.waitTicks(1);
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                // Carry On reaches 2.5 blocks: stand next to each
                player.teleportTo(TALL.getX() + 0.5, Y1, TALL.getZ() + 1.6);
                check(!PickupHandler.tryPickUpBlock(player, TALL, s.overworld(), null)
                    && hive(s, TALL) != null, "one block of a bigger hive can't be picked up");
                player.teleportTo(LONE.getX() + 0.5, Y1, LONE.getZ() + 1.6);
                check(PickupHandler.tryPickUpBlock(player, LONE, s.overworld(), null), "the lone hive is picked up");
                check(s.overworld().getBlockState(LONE).isAir(), "it's gone from its spot");
                HiveDirectory directory = HiveDirectory.get(s);
                check(directory.get(global(s, LONE)).isEmpty(), "the directory doesn't send packages to it");
                check(directory.carriedSince(global(s, LONE)).isPresent(), "the directory knows it's carried");
            });

            // the bee delivers and comes back to the empty spot: it waits there (not released, package not dropped)
            waitUntil(context, server, s -> holds(player(s)), 200, "the bee delivers the package to the player");
            context.waitTicks(200);
            server.runOnServer(s -> check(BeeFlights.get(s).from(global(s, LONE)).size() == 1,
                "the bee waits for its carried hive"));

            // put down elsewhere: everything came along and the bee flies home there
            context.waitTicks(2);
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                check(PlacementHandler.tryPlaceBlock(player, PUT_DOWN, Direction.UP, null), "the hive is put down");
            });
            context.waitTicks(5);
            server.runOnServer(s -> {
                ApiaryBlockEntity hive = hive(s, PUT_DOWN);
                check(hive != null, "a hive where it was put down");
                if (hive == null)
                    return;
                check(hive.ownAddress().equals("Alpha"), "its address came along: " + hive.ownAddress());
                // the bee out was waiting next to the old spot: it may be home already
                int out = BeeFlights.get(s).from(global(s, PUT_DOWN)).size();
                check(hive.bees(null) + out == 2, "both its bees came along: " + hive.bees(null) + " home, " + out
                    + " out");
                // a lone hive holds 2000 mB; the trip took a little
                check(hive.honey().millibuckets() > ApiaryBlockEntity.HONEY_PER_BLOCK_MB - 100,
                    "its honey came along: " + hive.honey().millibuckets());
                HiveDirectory directory = HiveDirectory.get(s);
                check(directory.get(global(s, PUT_DOWN)).isPresent(), "the directory has it at its new spot");
                check(directory.current(global(s, LONE)).equals(global(s, PUT_DOWN)), "its old spot leads there");

                // a Hive Link linked at the old spot: linking the hive again updates that link, no second one
                ItemStack link = new ItemStack(StickyItems.HIVE_LINK);
                link.set(StickyDataComponents.LINKED_HIVES, List.of(new LinkedHive(global(s, LONE), "Alpha")));
                player(s).setItemInHand(InteractionHand.MAIN_HAND, link);
                Vec3 at = Vec3.atCenterOf(PUT_DOWN).add(0, 0.5, 0);
                player(s).gameMode.useItemOn(player(s), s.overworld(), link, InteractionHand.MAIN_HAND,
                    new BlockHitResult(at, Direction.UP, PUT_DOWN, false));
                List<LinkedHive> hives = HiveLinkItem.hives(player(s).getMainHandItem());
                check(hives.size() == 1 && hives.getFirst().pos().equals(global(s, PUT_DOWN)),
                    "the Hive Link's old link moves along: " + hives);
                player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
            waitUntil(context, server, s -> hive(s, PUT_DOWN) != null && hive(s, PUT_DOWN).bees(null) == 2
                && BeeFlights.get(s).size() == 0, 200, "the bee lands in the hive at its new spot");

            // carried on into the Nether: still the same hive, and its first spot leads all the way there
            server.runCommand("execute in minecraft:the_nether run fill -3 100 -3 3 100 6 minecraft:netherrack");
            server.runCommand("execute in minecraft:the_nether run fill -3 101 -3 3 104 6 minecraft:air");
            server.runOnServer(s -> keyPressed(player(s)));
            context.waitTicks(1);
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.teleportTo(PUT_DOWN.getX() + 0.5, Y1, PUT_DOWN.getZ() - 0.6);
                check(PickupHandler.tryPickUpBlock(player, PUT_DOWN, s.overworld(), null), "picked up again");
            });
            server.runCommand("execute in minecraft:the_nether run tp @a 0.5 101 0.5");
            context.waitTicks(20);
            server.runOnServer(s -> check(PlacementHandler.tryPlaceBlock(player(s), IN_NETHER, Direction.UP, null),
                "put down in the Nether"));
            context.waitTicks(5);
            server.runOnServer(s -> {
                GlobalPos nether = GlobalPos.of(Level.NETHER, IN_NETHER);
                ApiaryBlockEntity hive = s.getLevel(Level.NETHER).getBlockEntity(IN_NETHER)
                    instanceof ApiaryBlockEntity h ? h : null;
                check(hive != null && hive.ownAddress().equals("Alpha") && hive.bees(null) == 2,
                    "the hive in the Nether kept its address and bees");
                HiveDirectory directory = HiveDirectory.get(s);
                check(directory.get(nether).isPresent(), "the directory has it in the Nether");
                check(directory.current(global(s, LONE)).equals(nether)
                    && directory.current(global(s, PUT_DOWN)).equals(nether),
                    "both its old spots lead to the Nether: " + directory.current(global(s, LONE)));
                check(directory.carriedSince(global(s, LONE)).isEmpty(), "it's not carried any more");
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Carry On test failed: " + failures);
        LOGGER.info("Carry On test passed");
    }

    private static void keyPressed(ServerPlayer player) {
        CarryOnData carry = CarryOnDataManager.getCarryData(player);
        carry.setKeyPressed(true);
        CarryOnDataManager.setCarryData(player, carry);
    }

    private static boolean holds(ServerPlayer player) {
        for (ItemStack stack : player.getInventory())
            if (PackageItem.isPackage(stack))
                return true;
        return false;
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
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

    private static GlobalPos global(MinecraftServer s, BlockPos pos) {
        return GlobalPos.of(Level.OVERWORLD, pos);
    }

    private static ApiaryBlockEntity hive(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockEntity(pos) instanceof ApiaryBlockEntity hive ? hive : null;
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }
}
