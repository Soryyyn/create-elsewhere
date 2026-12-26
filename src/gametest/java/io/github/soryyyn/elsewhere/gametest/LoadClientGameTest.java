package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.sun.management.ThreadMXBean;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.fluids.pump.PumpBlock;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.Seed;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import io.github.soryyyn.elsewhere.unstablematter.CloningChamberBlockEntity;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Not a test: measures what many machines at work cost the server and the client, ours beside Create's. Runs only with
 * {@code -Pload=all}, or {@code -Pload=intakes,pumps} for some. Every scene is run twice, and only the second run counts, so that the code is warm.
 */
public class LoadClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String WANTED = System.getProperty("create_elsewhere.load", "");
    private static final BlockPos CORNER = new BlockPos(0, -59, 0);
    private static final int SETTLES = 60, GROWS = 200, WARMS = 20, MEASURES = 200, CLEARS = 5;
    private static final ThreadMXBean THREADS = (ThreadMXBean) ManagementFactory.getThreadMXBean();

    /** So many of it, in rows of so many, so far apart. */
    private record Scene(int count, int row, int east, int south, int settles, BiConsumer<ServerLevel, BlockPos> place) {
        Scene(int count, int row, int east, int south, BiConsumer<ServerLevel, BlockPos> place) {
            this(count, row, east, south, SETTLES, place);
        }

        BlockPos at(int number) {
            return CORNER.offset(number % row * east, 0, number / row * south);
        }
    }

    /** Nanoseconds of each server tick, client tick and frame, and the bytes each took from the heap. */
    private static final class Times {
        private final List<Long> server = new ArrayList<>(), client = new ArrayList<>(), frame = new ArrayList<>(), serverBytes = new ArrayList<>(), clientBytes = new ArrayList<>();
    }

    private static volatile Times times;
    private static long serverStart, serverHeap, clientStart, clientHeap;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (WANTED.isEmpty() || TestFilter.skip(getClass()))
            return;
        listen();
        Map<String, Scene> scenes = scenes();
        if (!WANTED.equals("all"))
            scenes.keySet().removeIf(name -> !name.equals("empty") && Arrays.stream(WANTED.split(",")).noneMatch(name::contains));
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamemode spectator @a", "time set noon", "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false"))
                server.runCommand(command);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 20, -28, -6, Set.of(), 0, 52, true));
            context.runOnClient(mc -> mc.options.framerateLimit().set(260));
            context.waitTicks(100);
            for (Map.Entry<String, Scene> scene : scenes.entrySet())
                run(context, server, scene.getKey(), scene.getValue(), WARMS);
            Map<String, double[]> found = new LinkedHashMap<>();
            try (Recording recording = profile()) {
                for (Map.Entry<String, Scene> scene : scenes.entrySet())
                    found.put(scene.getKey(), run(context, server, scene.getKey(), scene.getValue(), MEASURES));
            }
            double[] empty = found.get("empty"), again = run(context, server, "empty", scenes.get("empty"), MEASURES);
            for (int i = 0; i < empty.length; i++)
                empty[i] = Math.min(empty[i], again[i]);
            LOGGER.info("LOAD {} server={} worst={} client={} frame={} (microseconds)", String.format("%-18s", "empty"), micros(empty[0]), micros(empty[1]), micros(empty[3]), micros(empty[4]));
            found.forEach((name, all) -> {
                int count = scenes.get(name).count;
                if (count > 0)
                    LOGGER.info("LOAD {} n={} each: server={} worst={} client={} frame={} heap={}B clientHeap={}B, all: server={} client={} frame={}", String.format("%-18s", name), count,
                        micros((all[0] - empty[0]) / count), micros((all[1] - empty[1]) / count), micros((all[3] - empty[3]) / count), micros((all[4] - empty[4]) / count),
                        Math.round((all[2] - empty[2]) / count), Math.round((all[5] - empty[5]) / count), micros(all[0] - empty[0]), micros(all[3] - empty[3]), micros(all[4] - empty[4]));
            });
        }
    }

    private static @Nullable Recording profile() {
        String file = System.getProperty("create_elsewhere.profile");
        if (file == null)
            return null;
        try {
            Recording recording = new Recording(Configuration.getConfiguration("profile"));
            recording.setDestination(Path.of(file));
            recording.start();
            return recording;
        } catch (IOException | ParseException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String micros(double nanos) {
        return String.format("%.1f", nanos / 1000);
    }

    private static void listen() {
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            serverHeap = THREADS.getCurrentThreadAllocatedBytes();
            serverStart = System.nanoTime();
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            long took = System.nanoTime() - serverStart, heap = THREADS.getCurrentThreadAllocatedBytes() - serverHeap;
            if (times != null) {
                times.server.add(took);
                times.serverBytes.add(heap);
            }
        });
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            long heap = THREADS.getCurrentThreadAllocatedBytes();
            if (times != null) {
                times.frame.add(client.getFrameTimeNs());
                times.clientBytes.add(heap - clientHeap);
            }
            clientHeap = heap;
            clientStart = System.nanoTime();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (times != null)
                times.client.add(System.nanoTime() - clientStart);
        });
    }

    private static double[] run(ClientGameTestContext context, TestServerContext server, String name, Scene scene, int ticks) {
        server.runOnServer(s -> {
            for (int i = 0; i < scene.count; i++)
                scene.place.accept(s.overworld(), scene.at(i));
        });
        context.waitTicks(scene.settles);
        context.waitFor(mc -> mc.levelRenderer.hasRenderedAllSections(), 2400);
        times = new Times();
        context.waitTicks(ticks);
        Times all = times;
        times = null;
        if (ticks == MEASURES)
            context.takeScreenshot(TestScreenshotOptions.of("load_" + name.replace(' ', '_')).withSize(1280, 720).disableCounterPrefix());
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (BlockPos pos : BlockPos.betweenClosed(CORNER.offset(-6, 0, -6), CORNER.offset(60, 12, 80)))
                if (!level.getBlockState(pos).isAir())
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
            level.getEntities((net.minecraft.world.entity.Entity) null, new AABB(CORNER).inflate(120), entity -> !(entity instanceof net.minecraft.world.entity.player.Player))
                .forEach(net.minecraft.world.entity.Entity::discard);
        });
        context.waitTicks(CLEARS);
        return new double[] {mean(all.server), high(all.server), mean(all.serverBytes), mean(all.client), mean(all.frame), mean(all.clientBytes)};
    }

    /** Without the slowest hundredth, which is the garbage collector or the computer. */
    private static double mean(List<Long> all) {
        return all.stream().sorted().limit(all.size() - all.size() / 100).mapToLong(Long::longValue).average().orElse(0);
    }

    /** What one tick of 40 takes longer than: work that comes once a second is in it. */
    private static double high(List<Long> all) {
        return all.stream().sorted().skip(all.size() - all.size() / 40).findFirst().orElse(0L);
    }

    private static Map<String, Scene> scenes() {
        Map<String, Scene> all = new LinkedHashMap<>();
        all.put("empty", new Scene(0, 1, 1, 1, (level, at) -> {
        }));
        all.put("create pumps", new Scene(64, 4, 11, 3, (level, at) -> {
            for (BlockPos end : List.of(at, at.east(8)))
                put(level, end, AllBlocks.CREATIVE_FLUID_TANK);
            ((FluidTankBlockEntity) level.getBlockEntity(at)).getTankInventory().setFluid(new FluidStack(Fluids.WATER, 81000));
            for (int i : new int[] {1, 2, 3, 5, 6, 7})
                level.setBlockAndUpdate(at.east(i), AllBlocks.FLUID_PIPE.defaultBlockState().setValue(BlockStateProperties.EAST, true).setValue(BlockStateProperties.WEST, true)
                    .setValue(BlockStateProperties.NORTH, false).setValue(BlockStateProperties.SOUTH, false).setValue(BlockStateProperties.UP, false).setValue(BlockStateProperties.DOWN, false));
            level.setBlockAndUpdate(at.east(4), AllBlocks.MECHANICAL_PUMP.defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
            cog(level, at.east(4), 64);
        }));
        all.put("create mixers", new Scene(64, 8, 4, 4, (level, at) -> {
            put(level, at, AllBlocks.BASIN);
            put(level, at.above(2), AllBlocks.MECHANICAL_MIXER);
            level.setBlockAndUpdate(at.above(2).east(), AllBlocks.COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
            motor(level, at.above().east(), Direction.UP, 64);
        }));
        all.put("create presses", new Scene(64, 8, 4, 4, (level, at) -> {
            put(level, at, AllBlocks.BASIN);
            level.setBlockAndUpdate(at.above(2), AllBlocks.MECHANICAL_PRESS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
            motor(level, at.above(2).east(), Direction.WEST, 64);
        }));
        all.put("create fans", new Scene(64, 8, 4, 4, (level, at) -> {
            motor(level, at, Direction.UP, 64);
            level.setBlockAndUpdate(at.above(), AllBlocks.ENCASED_FAN.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        }));
        all.put("create belts", new Scene(64, 4, 11, 3, (level, at) -> belt(level, at)));
        all.put("create arms", new Scene(64, 8, 5, 5, (level, at) -> {
            for (BlockPos end : List.of(at.west(), at.east()))
                put(level, end, AllBlocks.DEPOT);
            VacuumCanisterClientGameTest.arm(level, at.above(), at.west(), at.east());
        }));
        all.put("create pipes", new Scene(1024, 32, 1, 2, (level, at) -> level.setBlockAndUpdate(at, Block.updateFromNeighbourShapes(AllBlocks.FLUID_PIPE.defaultBlockState(), level, at))));
        all.put("create tanks", new Scene(64, 8, 4, 4, (level, at) -> put(level, at, AllBlocks.FLUID_TANK)));
        all.put("pumps", new Scene(64, 4, 11, 3, (level, at) -> {
            put(level, at, PressureBlocks.CREATIVE_VACUUM_TANK);
            put(level, at.east(8), PressureBlocks.VACUUM_TANK);
            level.setBlockAndUpdate(at.east(4), PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
            cog(level, at.east(4), 64);
            for (int i : new int[] {1, 2, 3, 5, 6, 7})
                line(level, at.east(i));
        }));
        all.put("regulators", new Scene(64, 4, 11, 3, (level, at) -> {
            put(level, at, PressureBlocks.CREATIVE_VACUUM_TANK);
            put(level, at.east(8), PressureBlocks.ATMOSPHERIC_ENGINE, Direction.EAST);
            put(level, at.east(4), PressureBlocks.VACUUM_REGULATOR, Direction.EAST);
            ((VacuumRegulatorBlockEntity) level.getBlockEntity(at.east(4))).set(5);
            put(level, at.east(7), PressureBlocks.VACUUM_TANK);
            for (int i : new int[] {1, 2, 3, 5, 6})
                line(level, at.east(i));
        }));
        all.put("engines", new Scene(64, 8, 4, 4, (level, at) -> {
            put(level, at, PressureBlocks.CREATIVE_VACUUM_TANK);
            put(level, at.east(), PressureBlocks.ATMOSPHERIC_ENGINE, Direction.EAST);
        }));
        all.put("lines", new Scene(1024, 32, 1, 2, LoadClientGameTest::line));
        all.put("tanks", new Scene(64, 8, 4, 4, (level, at) -> put(level, at, PressureBlocks.VACUUM_TANK)));
        all.put("big tanks", new Scene(8, 4, 6, 6, (level, at) -> {
            for (BlockPos part : BlockPos.betweenClosed(at, at.offset(2, 7, 2)))
                put(level, part, PressureBlocks.VACUUM_TANK);
        }));
        all.put("lungs", new Scene(64, 8, 4, 4, (level, at) -> put(level, at, PressureBlocks.VOID_LUNG, Direction.NORTH)));
        all.put("intakes", new Scene(64, 8, 4, 4, (level, at) -> {
            put(level, at.west(), PressureBlocks.CREATIVE_VACUUM_TANK);
            put(level, at, PressureMachines.INTAKE, Direction.UP);
        }));
        all.put("intake wall", new Scene(1, 1, 1, 1, (level, at) -> {
            put(level, at.west(), PressureBlocks.CREATIVE_VACUUM_TANK);
            for (BlockPos part : BlockPos.betweenClosed(at, at.offset(8, 0, 8)))
                put(level, part, PressureMachines.INTAKE, Direction.UP);
        }));
        all.put("decompressors", new Scene(64, 8, 4, 4, (level, at) -> {
            put(level, at, AllBlocks.BASIN);
            ((BasinBlockEntity) level.getBlockEntity(at)).itemCapability.setItem(0, new ItemStack(Items.ENDER_PEARL, 16));
            put(level, at.above(2), PressureMachines.DECOMPRESSOR);
            put(level, at.above(3), PressureBlocks.CREATIVE_VACUUM_TANK);
            PressureHolder.at(level, at.above(2)).fill(Held.BOTTOM, 10, false);
        }));
        all.put("condensers", new Scene(64, 8, 4, 4, (level, at) -> {
            level.setBlockAndUpdate(at, AllBlocks.BLAZE_BURNER.defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
            ((BlazeBurnerBlockEntity) level.getBlockEntity(at)).isCreative = true;
            put(level, at.above(), PressureMachines.CONDENSER);
            ((CondenserBlockEntity) level.getBlockEntity(at.above())).addPotion(PotionContents.createItemStack(Items.POTION, Potions.SLOW_FALLING));
        }));
        all.put("create burners", new Scene(64, 8, 4, 4, (level, at) -> {
            level.setBlockAndUpdate(at, AllBlocks.BLAZE_BURNER.defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
            ((BlazeBurnerBlockEntity) level.getBlockEntity(at)).isCreative = true;
        }));
        all.put("chambers", new Scene(64, 8, 4, 4, (level, at) -> {
            put(level, at, PressureMachines.CRYSTALLIZATION_CHAMBER);
            CrystallizationChamberBlockEntity chamber = (CrystallizationChamberBlockEntity) level.getBlockEntity(at);
            chamber.water().fill(CrystallizationChamberBlockEntity.WATER);
            chamber.add(new ItemStack(Seed.HADALITE.dust().orElseThrow(), 1));
            chamber.fill(Held.BOTTOM, chamber.capacity(), false);
        }));
        all.put("canister pumps", new Scene(64, 8, 4, 4, (level, at) -> {
            VacuumCanisterClientGameTest.place(level, at);
            put(level, at.above(2), PressureBlocks.VACUUM_TANK);
            ((CanisterPumpBlockEntity) level.getBlockEntity(at)).seat().setItem(0, new ItemStack(PressureBlocks.VACUUM_CANISTER));
            PressureHolder.at(level, at).fill(Held.BOTTOM, 1, false);
        }));
        all.put("racks", new Scene(8, 4, 10, 6, (level, at) -> {
            for (BlockPos part : BlockPos.betweenClosed(at, at.offset(7, 0, 0)))
                VacuumCanisterClientGameTest.rack(level, part, VacuumCanisterClientGameTest.canister(40, Held.BOTTOM));
        }));
        all.put("voidports", new Scene(64, 4, 11, 3, (level, at) -> {
            belt(level, at);
            level.setBlockAndUpdate(at.offset(4, 1, 0), Block.updateFromNeighbourShapes(PressureMachines.VOIDPORT.defaultBlockState(), level, at.offset(4, 1, 0)));
        }));
        all.put("cloning chambers", new Scene(16, 4, 6, 6, (level, at) -> {
            put(level, at, ElsewhereBlocks.CLONING_CHAMBER);
            ((CloningChamberBlockEntity) level.getBlockEntity(at)).tank().fill(2000);
        }));
        all.put("dome growing", new Scene(1, 1, 1, 1, 0, (level, at) -> dome(level, at.offset(20, 0, 24), 256)));
        all.put("dome slow", new Scene(1, 1, 1, 1, GROWS, (level, at) -> dome(level, at.offset(20, 0, 24), 64)));
        all.put("dome fast", new Scene(1, 1, 1, 1, GROWS, (level, at) -> dome(level, at.offset(20, 0, 24), 256)));
        all.put("domes joined", new Scene(4, 2, 24, 24, GROWS, (level, at) -> dome(level, at.offset(8, 0, 12), 256)));
        return all;
    }

    private static void dome(ServerLevel level, BlockPos at, int rpm) {
        motor(level, at, Direction.UP, rpm);
        put(level, at.above(), PressureMachines.VOID_DOME, Direction.UP);
    }

    private static void belt(ServerLevel level, BlockPos at) {
        VacuumCanisterClientGameTest.belt(level, at, at.east(8), 32);
    }

    private static void cog(ServerLevel level, BlockPos pump, int rpm) {
        level.setBlockAndUpdate(pump.north(), AllBlocks.COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        motor(level, pump.north().west(), Direction.EAST, rpm);
    }

    private static void motor(ServerLevel level, BlockPos at, Direction facing, int rpm) {
        put(level, at, AllBlocks.CREATIVE_MOTOR, facing);
        ((CreativeMotorBlockEntity) level.getBlockEntity(at)).generatedSpeed.setValue(rpm);
    }

    private static void line(ServerLevel level, BlockPos at) {
        level.setBlockAndUpdate(at, Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), level, at));
    }

    private static void put(Level level, BlockPos at, Block block) {
        level.setBlockAndUpdate(at, block.defaultBlockState());
    }

    private static void put(Level level, BlockPos at, Block block, Direction facing) {
        level.setBlockAndUpdate(at, block.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
    }
}
