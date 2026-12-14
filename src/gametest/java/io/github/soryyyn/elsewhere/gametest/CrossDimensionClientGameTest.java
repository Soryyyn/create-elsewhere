package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.client.buzzer.BuzzerScreen;
import io.github.soryyyn.elsewhere.flight.DroneFlight;
import io.github.soryyyn.elsewhere.flight.DroneFlights;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.droneport.DroneportInventory;
import io.github.soryyyn.elsewhere.droneport.PortModule;
import io.github.soryyyn.elsewhere.buzzer.LinkedPort;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.ticker.PortEta;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.slf4j.Logger;

/**
 * Drones between dimensions. A port in the Overworld sends a stack to a port in the End (only with Chorus Module,
 * in 40 s, and the drone comes back), then to its player standing in the Nether (only with Blaze Module, 30 s).
 * From the Nether, the player orders from the Overworld network through a Buzzer, while nobody is near the
 * Overworld port.
 */
public class CrossDimensionClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos CHEST = new BlockPos(0, Y1, 0);
    private static final BlockPos PACKAGER = CHEST.east();
    private static final BlockPos HOME = PACKAGER.east();
    private static final BlockPos OUTPOST = new BlockPos(100, 65, 100);
    private static final BlockPos NETHER_SPOT = new BlockPos(8, 101, 8);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode creative @a",
                "fill -6 " + Y + " -6 10 " + Y + " 10 minecraft:smooth_stone",
                "fill -6 " + Y1 + " -6 10 " + (Y + 8) + " 10 minecraft:air",
                "tp @a 2 " + Y1 + " 4",
                // a platform in the End for the outpost port, a room in the Nether for the player
                "execute in minecraft:the_end run fill 97 64 97 103 64 103 minecraft:end_stone",
                "execute in minecraft:the_nether run fill 4 100 4 12 100 12 minecraft:netherrack",
                "execute in minecraft:the_nether run fill 4 101 4 12 104 12 minecraft:air"))
                server.runCommand(command);
            context.waitTicks(10);

            // the Overworld base: emeralds in a chest, a packager with a stock link, the Home port with a drone that
            // finds players
            UUID network = UUID.randomUUID();
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
                if (level.getBlockEntity(CHEST) instanceof ChestBlockEntity chest)
                    chest.setItem(0, new ItemStack(Items.EMERALD, 32));
                level.setBlockAndUpdate(PACKAGER, block("create:packager").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST));
                level.setBlockAndUpdate(PACKAGER.above(), block("create:stock_link").defaultBlockState()
                    .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
                level.setBlockAndUpdate(HOME, ElsewhereBlocks.DRONEPORT.defaultBlockState());
                ServerLevel end = s.getLevel(Level.END);
                end.setBlockAndUpdate(OUTPOST, ElsewhereBlocks.DRONEPORT.defaultBlockState());
            });
            context.waitTicks(4);
            server.runOnServer(s -> {
                ((PackagerLinkBlockEntity) s.overworld().getBlockEntity(PACKAGER.above())).behaviour.freqId = network;
                DroneportBlockEntity home = port(s, Level.OVERWORLD, HOME);
                home.setAddress("Home");
                home.inventory.putDrone();
                fit(home, PortModule.COMPASS_MODULE);
                home.wax().fill(2000);
                DroneportBlockEntity outpost = port(s, Level.END, OUTPOST);
                check(outpost != null, "End port placed");
                outpost.setAddress("Outpost");
                home.inventory.wait(box(new ItemStack(Items.GOLD_INGOT, 5), "Outpost"));
            });

            // into the End: not without Chorus Module, with them in 40 s, and back out
            context.waitTicks(40);
            server.runOnServer(s -> check(DroneFlights.get(s).size() == 0
                && port(s, Level.OVERWORLD, HOME).packagesWaiting() == 1,
                "no drone flies to the End without Chorus Module: flights " + DroneFlights.get(s).size()));
            server.runOnServer(s -> fit(port(s, Level.OVERWORLD, HOME), PortModule.CHORUS_MODULE));
            waitUntil(context, server, s -> DroneFlights.get(s).size() == 1, 40, "the drone leaves for the End");
            long[] left = new long[2];
            server.runOnServer(s -> leaves(s, left));
            waitUntil(context, server, s -> arrived(port(s, Level.END, OUTPOST), Items.GOLD_INGOT) == 5, 840,
                "the gold arrives in the End port");
            server.runOnServer(s -> {
                long took = DroneFlights.now(s) - left[0];
                int trip = ElsewhereConfig.END_TICKS;
                check(onTime(trip, left[1], took), "End trip takes " + trip + " ticks (this drone " + left[1]
                    + "): " + took);
            });
            waitUntil(context, server, s -> port(s, Level.OVERWORLD, HOME).drones() == 1, 840,
                "the drone flies back out of the End");

            // the player goes to the Nether (the base stays loaded for now): a stack to them needs Blaze Module
            server.runCommand("forceload add -16 -16 16 16");
            server.runCommand("execute in minecraft:the_nether run tp @a " + NETHER_SPOT.getX() + " " + NETHER_SPOT.getY()
                + " " + NETHER_SPOT.getZ());
            context.waitTicks(40);
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                check(player.level().dimension() == Level.NETHER, "player is in the Nether");
                DroneportBlockEntity home = port(s, Level.OVERWORLD, HOME);
                home.wax().fill(2000);
                home.inventory.wait(box(new ItemStack(Items.DIAMOND, 3), "@" + player.getGameProfile().name()));
                PortEta.Estimate eta = PortEta.estimate(home, player);
                check(eta.problem() == PortEta.Problem.NO_MODULE && eta.needed() == PortModule.BLAZE_MODULE,
                    "the time shown asks for Blaze Module: " + eta);
            });
            context.waitTicks(40);
            server.runOnServer(s -> check(DroneFlights.get(s).size() == 0,
                "no drone flies to a player in the Nether without Blaze Module: " + DroneFlights.get(s).size()));
            server.runOnServer(s -> fit(port(s, Level.OVERWORLD, HOME), PortModule.BLAZE_MODULE));
            // the drone may still rest from the End trip (10 s)
            waitUntil(context, server, s -> DroneFlights.get(s).size() == 1, 260, "the drone leaves for the Nether");
            server.runOnServer(s -> leaves(s, left));
            waitUntil(context, server, s -> DroneFlights.get(s).from(GlobalPos.of(Level.OVERWORLD, HOME)).stream()
                .anyMatch(DroneFlight::waiting), 640, "the drone waits in front of the player in the Nether");
            server.runOnServer(s -> {
                long took = DroneFlights.now(s) - left[0];
                int trip = ElsewhereConfig.NETHER_TICKS;
                check(onTime(trip, left[1], took), "trip to the Nether player takes " + trip + " ticks (this drone "
                    + left[1] + "): " + took);
            });
            // left alone, it gives them the stack after waiting
            waitUntil(context, server, s -> holds(player(s), Items.DIAMOND), ElsewhereConfig.PLAYER_WAIT_TICKS + 20,
                "the player in the Nether gets it");
            waitUntil(context, server, s -> DroneFlights.get(s).size() == 0, 640, "the drone flies home from the Nether");

            // ordering from the Nether with a Buzzer, nobody near the Overworld base any more
            server.runCommand("forceload remove all");
            context.waitTicks(100);
            server.runOnServer(s -> LOGGER.info("Overworld base still loaded after forceload removal: {}",
                s.overworld().isLoaded(HOME)));
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                ItemStack link = new ItemStack(ElsewhereItems.BUZZER);
                link.set(ElsewhereDataComponents.LINKED_PORTS,
                    List.of(new LinkedPort(GlobalPos.of(Level.OVERWORLD, HOME), "Home")));
                player.setItemInHand(InteractionHand.MAIN_HAND, link);
                link.use(player.level(), player, InteractionHand.MAIN_HAND);
            });
            waitUntilClient(context, mc -> mc.gui.screen() instanceof BuzzerScreen screen
                && screen.state() != null && !screen.shown().isEmpty(), 100,
                "the Buzzer screen in the Nether shows the Overworld stock");
            String[] eta = {""};
            boolean sent = context.computeOnClient(mc -> {
                if (!(mc.gui.screen() instanceof BuzzerScreen screen) || screen.state() == null)
                    return false;
                boolean emeralds = screen.shown().stream().anyMatch(e -> e.stack().is(Items.EMERALD) && !e.greyed());
                eta[0] = screen.etaText();
                screen.changeOrder(new ItemStack(Items.EMERALD), 3);
                return emeralds && eta[0].contains("arrives") && screen.send();
            });
            check(sent, "order of 3 emeralds sent from the Nether: " + eta[0]);
            context.runOnClient(mc -> mc.gui.setScreen(null));
            waitUntil(context, server, s -> count(player(s), Items.EMERALD) == 3, 1100,
                "the emeralds come to the Nether by drone");
        }
        if (!failures.isEmpty())
            throw new AssertionError("Cross dimension test failed: " + failures);
        LOGGER.info("Cross dimension test passed");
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

    private void waitUntilClient(ClientGameTestContext context, Function<Minecraft, Boolean> condition, int maxTicks,
        String what) {
        for (int waited = 0; waited <= maxTicks; waited += 2) {
            if (context.computeOnClient(condition::apply)) {
                check(true, what + " (" + waited + " ticks)");
                return;
            }
            context.waitTicks(2);
        }
        check(false, what + " (not within " + maxTicks + " ticks)");
    }

    private static ItemStack box(ItemStack stack, String address) {
        ItemStack box = PackageItem.containing(List.of(stack));
        PackageItem.addAddress(box, address);
        return box;
    }

    private static void fit(DroneportBlockEntity port, PortModule module) {
        port.inventory.setItem(DroneportInventory.slotOf(module), new ItemStack(module.item()));
    }

    /** How many of {@code item} arrived at {@code port}; -1 without a port. */
    private static int arrived(DroneportBlockEntity port, Item item) {
        if (port == null)
            return -1;
        int count = 0;
        for (int slot = DroneportInventory.ARRIVED; slot < DroneportInventory.SIZE; slot++)
            if (port.inventory.getItem(slot).is(item))
                count += port.inventory.getItem(slot).getCount();
        return count;
    }

    /** When the home port's only drone left, and how many ticks its trip is planned to take. */
    private static void leaves(MinecraftServer server, long[] left) {
        left[0] = DroneFlights.now(server);
        left[1] = DroneFlights.get(server).from(GlobalPos.of(Level.OVERWORLD, HOME)).getFirst().end() - left[0];
    }

    /**
     * Whether a trip to another dimension took its planned time: the dimension's time, or longer when the drone needs
     * longer to be seen taking off and landing (each drone flies its own shape, up to 15% bigger).
     */
    static boolean onTime(int trip, long planned, long took) {
        return planned >= trip - 10 && took >= planned - 10 && took <= planned + 20;
    }

    private static boolean holds(ServerPlayer player, Item item) {
        return count(player, item) > 0;
    }

    /** How many of {@code item} the player has, loose or in packages. */
    private static int count(ServerPlayer player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory())
            if (stack.is(item))
                count += stack.getCount();
            else if (PackageItem.isPackage(stack))
                for (ItemStack inside : stack.getOrDefault(AllDataComponents.PACKAGE_CONTENTS,
                    ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList())
                    if (inside.is(item))
                        count += inside.getCount();
        return count;
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private static DroneportBlockEntity port(MinecraftServer s, ResourceKey<Level> dimension, BlockPos pos) {
        ServerLevel level = s.getLevel(dimension);
        level.getChunk(pos);
        return level.getBlockEntity(pos) instanceof DroneportBlockEntity port ? port : null;
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }
}
