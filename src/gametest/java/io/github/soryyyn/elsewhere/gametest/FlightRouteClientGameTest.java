package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.flight.DroneFlights;
import io.github.soryyyn.elsewhere.flight.WaxDrone;
import io.github.soryyyn.elsewhere.flight.FlightSpace;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.droneport.DroneportInventory;
import io.github.soryyyn.elsewhere.droneport.PortModule;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Drones fly clear of what is built when a higher arc does it: over a wall. Where nothing does (a port under a roof, a
 * player shut in a glass room), they melt through it as wax: a splat going in, a splat coming out. Films every scene
 * a screenshot a tick (only with -PonlyTest=FlightRoute).
 */
public class FlightRouteClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos HOME = new BlockPos(0, Y1, 0);
    private static final BlockPos SHED = new BlockPos(0, Y1, -12);
    private static final BlockPos BARN = new BlockPos(20, Y1, 0);
    private static final Vec3 ROOM_FEET = new Vec3(-17.5, Y1, 23.5);

    private final List<String> failures = new ArrayList<>();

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
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode creative @a",
                "fill -26 " + Y + " -20 30 " + Y + " 30 minecraft:smooth_stone",
                "fill -26 " + Y1 + " -20 30 " + (Y + 30) + " 30 minecraft:air",
                at("create_elsewhere:droneport", HOME), at("create_elsewhere:droneport", SHED), at("create_elsewhere:droneport", BARN),
                // a tall wall between home and the barn
                "fill 10 " + Y1 + " -6 10 " + (Y1 + 8) + " 6 minecraft:bricks",
                // a roof over the shed port
                "fill -3 " + (Y1 + 2) + " -15 3 " + (Y1 + 2) + " -9 minecraft:dark_oak_planks",
                // a glass room, shut all round
                "fill -20 " + Y + " 20 -14 " + (Y1 + 3) + " 26 minecraft:glass hollow",
                "tp @a 5 " + Y1 + " 10"))
                server.runCommand(command);
            context.waitTicks(20);
            String name = server.computeOnServer(s -> player(s).getGameProfile().name());
            server.runOnServer(s -> {
                for (BlockPos pos : List.of(HOME, SHED)) {
                    DroneportBlockEntity port = port(s.overworld(), pos);
                    for (int i = 0; i < 4; i++)
                        port.inventory.putDrone();
                    for (PortModule module : PortModule.values())
                        port.inventory.setItem(DroneportInventory.slotOf(module), new ItemStack(module.item()));
                    port.wax().fill(4000);
                }
                port(s.overworld(), HOME).setAddress("Home");
                port(s.overworld(), SHED).setAddress("Shed");
                port(s.overworld(), BARN).setAddress("Barn");
            });
            context.waitTicks(10);

            // over the wall: a higher arc clears it, no melting
            int[] inside = {0};
            // close up: it comes out of the port as wax and sets into brass
            server.runOnServer(s -> look(player(s), Vec3.atBottomCenterOf(HOME).add(2.6, 0.4, 2.6),
                Vec3.atBottomCenterOf(HOME).add(0, 1.4, 0)));
            context.waitTicks(3);
            send(context, server, HOME, "Barn", new ItemStack(Items.WHEAT, 32));
            film(context, server, "port", 40, Vec3.atBottomCenterOf(HOME).add(2.6, 0.4, 2.6),
                Vec3.atBottomCenterOf(HOME).add(0, 1.4, 0), false, inside);
            film(context, server, "wall", 100, new Vec3(3.5, Y1 + 3, 9.5), new Vec3(5, Y1 + 4, 0), true, inside);
            check(inside[0] == 0, "the drone over the wall never melts through a block (" + inside[0] + " ticks did)");

            // out from under the roof: every arc hits it, so the drone melts up through it
            inside[0] = 0;
            send(context, server, SHED, "Barn", new ItemStack(Items.WHEAT, 32));
            film(context, server, "roof", 70, new Vec3(-4.5, Y1 + 3.5, -5.5), new Vec3(0, Y1 + 2.5, -12), true,
                inside);
            check(inside[0] > 0, "the drone from under the roof melts through it (" + inside[0] + " ticks)");
            // the wax stain it left on top of the roof
            film(context, server, "roof_stain", 25, new Vec3(-2.5, Y1 + 4.5, -7.5), new Vec3(0.8, Y1 + 3, -12),
                false, new int[1]);

            // into a shut glass room: the drone melts in through the glass and hands the emeralds over
            server.runOnServer(s -> look(player(s), ROOM_FEET, new Vec3(-10, Y1 + 3, 10)));
            context.waitTicks(5);
            inside[0] = 0;
            send(context, server, HOME, "@" + name, new ItemStack(Items.EMERALD, 5));
            // film it from close by, looking up at it through the glass
            waitUntil(context, server, s -> emeraldDroneWithin(s, 14), 400, "the drone comes close to the glass room");
            film(context, server, "room", 110, ROOM_FEET, new Vec3(-10, Y1 + 3, 10), true, inside);
            check(inside[0] > 0, "the drone melts into the glass room (" + inside[0] + " ticks)");
            waitUntil(context, server, s -> player(s).getInventory().countItem(Items.EMERALD) >= 5, 200,
                "the player in the glass room gets the emeralds");
            // the wax stains on the glass roof, where it came in and went out
            context.waitTicks(40);
            film(context, server, "room_stain", 30, ROOM_FEET, ROOM_FEET.add(1, 10, -1), false, new int[1]);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Flight route test failed: " + String.join("; ", failures));
        LOGGER.info("Flight route test passed");
    }

    /** Puts a package for {@code address} in the port at {@code from} and waits for its drone to leave. */
    private void send(ClientGameTestContext context, TestServerContext server, BlockPos from, String address,
        ItemStack stack) {
        // its own port's flight out with this stack: counting flights misses it when a drone lands meanwhile
        GlobalPos port = GlobalPos.of(Level.OVERWORLD, from);
        server.runOnServer(s -> {
            ItemStack box = PackageItem.containing(List.of(stack));
            PackageItem.addAddress(box, address);
            port(s.overworld(), from).inventory.wait(box);
        });
        waitUntil(context, server, s -> DroneFlights.get(s).from(port).stream().anyMatch(flight -> !flight.returning()
            && flight.address().equals(address) && flight.cargo().is(stack.getItem())), 300, "a drone leaves for " + address);
    }

    /**
     * {@code frames} screenshots, one a tick, from a camera standing at {@code feet} looking at {@code target}, or
     * ({@code follow}) turning after the nearest flying drone. Counts the ticks a drone was inside a block in
     * {@code inside}.
     */
    private static boolean emeraldDroneWithin(MinecraftServer s, double distance) {
        return !s.overworld().getEntitiesOfClass(WaxDrone.class, new AABB(ROOM_FEET, ROOM_FEET).inflate(distance),
            drone -> drone.cargo().is(Items.EMERALD) && drone.position().distanceTo(ROOM_FEET) <= distance).isEmpty();
    }

    private static void film(ClientGameTestContext context, TestServerContext server, String scene, int frames,
        Vec3 feet, Vec3 target, boolean follow, int[] inside) {
        Vec3[] aim = {target};
        server.runOnServer(s -> look(player(s), feet, target));
        for (int i = 0; i < frames; i++) {
            server.runOnServer(s -> {
                List<WaxDrone> drones = s.overworld().getEntitiesOfClass(WaxDrone.class,
                    new AABB(feet, feet).inflate(60));
                for (WaxDrone drone : drones)
                    if (FlightSpace.inside(s.overworld(), drone.position())) {
                        inside[0]++;
                        LOGGER.info("drone inside a block at {}", drone.position());
                    }
                if (!follow || drones.isEmpty())
                    return;
                Vec3 drone = drones.stream().min(Comparator.comparingDouble(b -> b.distanceToSqr(feet))).get()
                    .position().add(0, 0.3, 0);
                aim[0] = aim[0].lerp(drone, 0.35);
                look(player(s), feet, aim[0]);
            });
            // a screenshot runs a tick itself
            context.takeScreenshot(String.format("flight_%s_%03d", scene, i));
        }
    }

    private void waitUntil(ClientGameTestContext context, TestServerContext server,
        Function<MinecraftServer, Boolean> condition, int maxTicks, String what) {
        for (int waited = 0; waited <= maxTicks; waited++) {
            if (server.computeOnServer(condition::apply)) {
                LOGGER.info("ok: {} ({} ticks)", what, waited);
                return;
            }
            context.waitTick();
        }
        LOGGER.error("FAILED: {}", what);
        failures.add(what);
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }

    private static String at(String block, BlockPos pos) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static DroneportBlockEntity port(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof DroneportBlockEntity port ? port : null;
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
