package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.flight.DroneFlight;
import io.github.soryyyn.elsewhere.flight.DroneFlights;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.droneport.DroneportInventory;
import io.github.soryyyn.elsewhere.droneport.PortModule;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.flight.WaxDrone;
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
import net.minecraft.server.MinecraftServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * How a Wax Drone flight looks, filmed: a screenshot every tick ({@code flight_<scene>_<n>}) for a video. Takeoff
 * from a port, landing at another, a delivery to the player (seen through their eyes), and trips into the Nether
 * and the End: the takeoff here, and the drone coming out of the portal there, in that world's coat. Only for looking at (it checks just that the drones flew), so it runs only with
 * {@code -PonlyTest=FlightLook}.
 */
public class FlightLookClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos HOME = new BlockPos(0, Y1, 0);
    private static final BlockPos FAR = new BlockPos(48, Y1, 0);
    private static final BlockPos NETHER = new BlockPos(4000, 100, 4000);
    private static final BlockPos END = new BlockPos(100, 65, 100);
    private static final Vec3 SIDE_FEET = new Vec3(-3.5, Y1, 4.5);
    private static final Vec3 PORT_TOP = new Vec3(0.5, Y1 + 1.2, 0.5);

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
                "fill -12 " + Y + " -12 60 " + Y + " 20 minecraft:smooth_stone",
                "fill -12 " + Y1 + " -12 60 " + (Y + 24) + " 20 minecraft:air",
                "setblock " + HOME.getX() + " " + HOME.getY() + " " + HOME.getZ() + " create_elsewhere:droneport",
                "setblock " + FAR.getX() + " " + FAR.getY() + " " + FAR.getZ() + " create_elsewhere:droneport",
                "tp @a 5 " + Y1 + " 10"))
                server.runCommand(command);
            server.runOnServer(s -> {
                // open air round the ports there, on a floor, so the drones can be seen coming
                ServerLevel nether = s.getLevel(Level.NETHER);
                clearing(nether, NETHER, Blocks.NETHERRACK.defaultBlockState());
                nether.setBlockAndUpdate(NETHER, ElsewhereBlocks.DRONEPORT.defaultBlockState());
                ServerLevel end = s.getLevel(Level.END);
                clearing(end, END, Blocks.END_STONE.defaultBlockState());
                end.setBlockAndUpdate(END, ElsewhereBlocks.DRONEPORT.defaultBlockState());
            });
            context.waitTicks(20);
            server.runOnServer(s -> {
                DroneportBlockEntity home = port(s.overworld(), HOME);
                home.setAddress("Home");
                for (int i = 0; i < 4; i++)
                    home.inventory.putDrone();
                for (PortModule module : PortModule.values())
                    home.inventory.setItem(DroneportInventory.slotOf(module), new ItemStack(module.item()));
                home.wax().fill(4000);
                port(s.overworld(), FAR).setAddress("Far");
                port(s.getLevel(Level.NETHER), NETHER).setAddress("Fortress");
                port(s.getLevel(Level.END), END).setAddress("Outpost");
            });
            context.waitTicks(10);

            // port to port: the takeoff from the side, then the landing at the other port
            send(context, server, "Far", new ItemStack(Items.GOLD_INGOT, 64));
            film(context, server, "takeoff", 90, SIDE_FEET, PORT_TOP, true);
            untilLanding(context, server, 85);
            film(context, server, "landing", 95, new Vec3(FAR.getX() - 4.5, Y1, 4.5),
                Vec3.atBottomCenterOf(FAR).add(0, 1.2, 0), true);

            // to the player: what they see as the drone comes to them
            Vec3 feet = new Vec3(12.5, Y1, 12.5);
            server.runOnServer(s -> look(player(s), feet, new Vec3(0.5, Y + 5, 0.5)));
            send(context, server, "@" + server.computeOnServer(s -> player(s).getGameProfile().name()),
                new ItemStack(Items.DIAMOND, 3));
            untilLanding(context, server, 75);
            film(context, server, "player", 95, feet, new Vec3(0.5, Y + 5, 0.5), false);

            // out of the world: into the Nether, into the End, and out of the portal on the other side
            otherWorld(context, server, "nether", "Fortress", Level.NETHER, NETHER, new ItemStack(Items.GOLD_INGOT, 64));
            otherWorld(context, server, "end", "Outpost", Level.END, END, new ItemStack(Items.ENDER_PEARL, 16));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Flight look test failed: " + String.join("; ", failures));
        LOGGER.info("Flight look test done");
    }

    /**
     * A trip to the port {@code address} at {@code pos} in {@code world}: the takeoff here ({@code scene}), then the
     * landing there ({@code scene_arrive}), seen from beside that port.
     */
    private void otherWorld(ClientGameTestContext context, TestServerContext server, String scene, String address,
        ResourceKey<Level> world, BlockPos pos, ItemStack stack) {
        server.runCommand("execute in minecraft:overworld run tp @a 5 " + Y1 + " 10");
        context.waitTicks(5);
        // a long lens, to see the drone change coat far off; night vision for the dark worlds
        context.runOnClient(mc -> mc.options.fov().set(40));
        server.runCommand("effect give @a minecraft:night_vision infinite 0 true");
        send(context, server, address, stack);
        film(context, server, scene, 110, SIDE_FEET, PORT_TOP, true);
        // a second drone, watched from the other world: the home port stays loaded to send it
        server.runCommand("execute in minecraft:overworld run forceload add -16 -16 16 16");
        Vec3 feet = Vec3.atBottomCenterOf(pos).add(-4, 0, 4);
        server.runCommand("execute in " + world.identifier() + " run tp @a " + feet.x + " " + feet.y + " " + feet.z);
        context.waitFor(mc -> mc.level != null && mc.level.dimension() == world && mc.gui.screen() == null, 200);
        context.waitTicks(5);
        // the port has four drones: wait for one to come home
        waitUntil(context, server, s -> port(s.overworld(), HOME).drones() > 0, 900, "a drone is home");
        server.runOnServer(s -> port(s.overworld(), HOME).wax().fill(4000));
        send(context, server, address, stack.copy());
        int left = server.computeOnServer(s -> {
            List<DroneFlight> out = outbound(s);
            return out.isEmpty() ? 0 : (int) (out.getLast().end() - DroneFlights.now(s));
        });
        film(context, server, scene + "_arrive", Math.min(320, left + 15), feet, Vec3.atBottomCenterOf(pos).add(0, 1.2, 0),
            true);
        server.runCommand("execute in minecraft:overworld run forceload remove all");
        context.runOnClient(mc -> mc.options.fov().set(70));
        server.runCommand("effect clear @a");
    }

    /** Air round {@code pos} in {@code level}, 28 blocks wide and 24 high, on a floor of {@code floor}. */
    private static void clearing(ServerLevel level, BlockPos pos, BlockState floor) {
        level.getChunk(pos);
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-14, -1, -14), pos.offset(14, 22, 14)))
            level.setBlock(at, at.getY() < pos.getY() ? floor : Blocks.AIR.defaultBlockState(), 2);
    }

    /** Puts a package for {@code address} in the home port and waits for its drone to leave. */
    private void send(ClientGameTestContext context, TestServerContext server, String address, ItemStack stack) {
        int before = server.computeOnServer(s -> DroneFlights.get(s).size());
        server.runOnServer(s -> {
            ItemStack box = PackageItem.containing(List.of(stack));
            PackageItem.addAddress(box, address);
            port(s.overworld(), HOME).inventory.wait(box);
        });
        waitUntil(context, server, s -> outbound(s).size() > 0 && DroneFlights.get(s).size() > before, 300,
            "a drone leaves for " + address);
    }

    /** Waits until the newest outbound drone has {@code ticks} left to fly. */
    private void untilLanding(ClientGameTestContext context, TestServerContext server, int ticks) {
        waitUntil(context, server, s -> {
            List<DroneFlight> out = outbound(s);
            return out.isEmpty() || out.getLast().end() - DroneFlights.now(s) <= ticks;
        }, 400, "the drone is about to land");
    }

    private static List<DroneFlight> outbound(MinecraftServer s) {
        return DroneFlights.get(s).from(port(s.overworld(), HOME).globalPos()).stream()
            .filter(flight -> !flight.returning()).toList();
    }

    /**
     * {@code frames} screenshots, one a tick, from a camera standing at {@code feet} looking at {@code target}, or
     * ({@code follow}) turning after the nearest flying drone.
     */
    private static void film(ClientGameTestContext context, TestServerContext server, String scene, int frames,
        Vec3 feet, Vec3 target, boolean follow) {
        Vec3[] aim = {target};
        server.runOnServer(s -> look(player(s), feet, target));
        for (int i = 0; i < frames; i++) {
            if (follow)
                server.runOnServer(s -> {
                    List<WaxDrone> drones = player(s).level().getEntitiesOfClass(WaxDrone.class,
                        new AABB(feet, feet).inflate(40));
                    if (drones.isEmpty())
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
