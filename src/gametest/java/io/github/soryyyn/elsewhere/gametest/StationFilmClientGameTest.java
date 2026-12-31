package io.github.soryyyn.elsewhere.gametest;

import com.mojang.blaze3d.systems.RenderSystem;
import com.zurrtum.create.AllSchedules;
import com.zurrtum.create.Create;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.content.trains.graph.EdgePointType;
import com.zurrtum.create.content.trains.graph.TrackGraph;
import com.zurrtum.create.content.trains.schedule.Schedule;
import com.zurrtum.create.content.trains.schedule.ScheduleEntry;
import com.zurrtum.create.content.trains.schedule.condition.ScheduleWaitCondition;
import com.zurrtum.create.content.trains.schedule.condition.ScheduledDelay;
import com.zurrtum.create.content.trains.schedule.destination.DestinationInstruction;
import com.zurrtum.create.content.trains.schedule.destination.ScheduleInstruction;
import com.zurrtum.create.content.trains.station.GlobalStation;
import com.zurrtum.create.content.trains.station.StationBlockEntity;
import com.zurrtum.create.content.trains.track.TrackBlock;
import com.zurrtum.create.content.trains.track.TrackShape;
import io.github.soryyyn.elsewhere.depths.pressure.station.Crossing;
import io.github.soryyyn.elsewhere.depths.pressure.station.TeleportInstruction;
import io.github.soryyyn.elsewhere.depths.pressure.station.UnstableStationBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.function.IntConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Not a test: films a train at an Unstable Station: film_station_leaves_000 and so on. {@code -Pfilms=station} films all scenes with two pictures a tick,
 * {@code -Pfilms=station:leaves+rides} only those, and {@code station:quick} with one picture a tick.
 */
public class StationFilmClientGameTest implements FabricClientGameTest {
    private static final BlockPos YARD = new BlockPos(0, -60, 0), MEADOW = YARD.west(45), ISLAND = new BlockPos(1200, 90, 1200), AWAY = ISLAND.west(70);
    private static final int WAGONS = 2;
    private static final String WANTED = System.getProperty("create_elsewhere.films", "");
    private static final int A_TICK = WANTED.contains("quick") ? 1 : 2;
    private final ExecutorService writers = Executors.newFixedThreadPool(4);
    /** Pictures that wait to be written, at most: each takes 4 MB. */
    private final Semaphore room = new Semaphore(24);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!WANTED.contains("station"))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamerule random_tick_speed 0", "gamemode spectator @a", "time set 12600"))
                server.runCommand(command);
            context.runOnClient(mc -> mc.options.fov().set(45));
            build(context, server);

            if (wants("leaves")) {
                look(context, server, Level.OVERWORLD, MEADOW);
                schedule(server);
                for (int tick = 0; tick < 600 && !server.computeOnServer(s -> Rails.at() < MEADOW.getX() + 8); tick++)
                    context.waitTick();
                film(context, "leaves", 185, tick -> {
                });
                context.waitTicks(150);
            }
            if (wants("lamps")) {
                back(context, server);
                server.runCommand("time set 14500");
                server.runCommand("fill %d -60 -5 %d -60 -5 minecraft:redstone_lamp".formatted(MEADOW.getX(), MEADOW.getX() + 14));
                server.runCommand("fill %d -59 -5 %d -59 -5 minecraft:redstone_wire".formatted(MEADOW.getX(), MEADOW.getX() + 14));
                look(context, server, Level.OVERWORLD, MEADOW);
                film(context, "lamps", 170, tick -> {
                    if (tick == 5)
                        schedule(server);
                });
                server.runCommand("fill %d -59 -5 %d -59 -5 minecraft:air".formatted(MEADOW.getX(), MEADOW.getX() + 14));
                server.runCommand("time set 12600");
                context.waitTicks(100);
            }
            if (wants("arrives")) {
                back(context, server);
                look(context, server, Level.END, ISLAND);
                film(context, "arrives", 215, tick -> {
                    if (tick == 5)
                        schedule(server);
                });
                context.waitTicks(100);
            }
            if (wants("late")) {
                back(context, server);
                look(context, server, Level.OVERWORLD, MEADOW);
                schedule(server);
                for (int tick = 0; tick < 600 && !server.computeOnServer(s -> Rails.at() > ISLAND.getX() - 20); tick++)
                    context.waitTick();
                context.waitTicks(30);
                film(context, "late", 60, tick -> {
                    if (tick == 5)
                        server.runOnServer(s -> stand(s, Level.END, ISLAND));
                });
                context.waitTicks(100);
            }
            for (String ride : List.of("rides", "slow"))
                if (wants(ride)) {
                    SlowLoad.on = ride.equals("slow");
                    ride(context, server, ride);
                }
        } finally {
            SlowLoad.on = false;
            writers.close();
        }
    }

    private void ride(ClientGameTestContext context, TestServerContext server, String name) {
        back(context, server);
        server.runCommand("gamemode creative @a");
        server.runCommand("time set 5000");
        context.runOnClient(mc -> mc.options.fov().set(70));
        server.runOnServer(s -> {
            player(s).teleportTo(s.overworld(), MEADOW.getX() + 4, MEADOW.getY() + 3, -3, Set.of(), 180, 5, true);
            ((CarriageContraptionEntity) train().carriages.getFirst().anyAvailableEntity()).addSittingPassenger(player(s), 1);
        });
        context.waitTicks(40);
        film(context, name, 215, tick -> {
            if (tick == 5)
                schedule(server);
        });
        context.waitTicks(100);
    }

    private static boolean wants(String scene) {
        return !WANTED.contains(":") || WANTED.endsWith(":quick") || WANTED.contains(scene);
    }

    /** Only one tick for a tick's pictures: Fabric's own screenshots take one or two each. Which sounds played when goes to a text file next to them. */
    private void film(ClientGameTestContext context, String name, int ticks, IntConsumer each) {
        Path folder = FabricLoader.getInstance().getGameDir().resolve("screenshots");
        int[] before = context.computeOnClient(mc -> new int[] {mc.getWindow().getWidth(), mc.getWindow().getHeight()});
        context.runOnClient(mc -> size(mc, 1200, 900));
        List<String> sounds = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            int tick = i;
            each.accept(tick);
            HeardSounds.CLIENT.clear();
            context.waitTick();
            context.runOnClient(mc -> {
                Vec3 ear = mc.gameRenderer.mainCamera().position();
                HeardSounds.CLIENT.forEach(sound -> sounds.add("%d %s %.3f %.3f %.1f".formatted(tick, sound.sound(), sound.volume(), sound.pitch(), sound.at().distanceTo(ear))));
                for (int part = 0; part < A_TICK; part++) {
                    Path file = folder.resolve("film_station_%s_%03d.png".formatted(name, tick * A_TICK + part));
                    DeltaTracker at = new Fixed((part + 1F) / A_TICK);
                    mc.gameRenderer.update(at);
                    mc.gameRenderer.extract(at, true);
                    mc.gameRenderer.render();
                    RenderSystem.getDevice().createCommandEncoder().submit();
                    Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), picture -> {
                        room.acquireUninterruptibly();
                        writers.execute(() -> {
                            try (picture) {
                                picture.writeToFile(file);
                            } catch (IOException e) {
                                throw new UncheckedIOException(e);
                            } finally {
                                room.release();
                            }
                        });
                    });
                }
            });
        }
        context.waitTicks(5);
        context.runOnClient(mc -> size(mc, before[0], before[1]));
        try {
            Files.write(folder.resolve("film_station_" + name + ".sounds"), sounds);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void size(Minecraft mc, int width, int height) {
        mc.getWindow().setWidth(width);
        mc.getWindow().setHeight(height);
        mc.gameRenderer.resize(width, height);
        mc.resizeGui();
    }

    /** That far into a tick. */
    private record Fixed(float part) implements DeltaTracker {
        @Override
        public float getGameTimeDeltaTicks() {
            return part;
        }

        @Override
        public float getGameTimeDeltaPartialTick(boolean ignoreFrozenGame) {
            return part;
        }

        @Override
        public float getRealtimeDeltaTicks() {
            return part;
        }
    }

    private static void build(ClientGameTestContext context, TestServerContext server) {
        String end = "execute in minecraft:the_end run ";
        server.runCommand("forceload add -120 -24 60 24");
        server.runCommand(end + "forceload add %d %d %d %d".formatted(AWAY.getX() - 20, ISLAND.getZ() - 32, ISLAND.getX() + 50, ISLAND.getZ() + 32));
        context.waitTicks(100);
        server.runCommand("fill -120 -61 -2 60 -61 2 minecraft:gravel");
        server.runCommand("fill %d -60 -5 %d -60 -3 minecraft:polished_andesite".formatted(MEADOW.getX() - 6, MEADOW.getX() + 24));
        server.runCommand("fill %d -60 -3 %d -60 -3 minecraft:smooth_stone".formatted(MEADOW.getX() - 6, MEADOW.getX() + 24));
        for (int from = AWAY.getX() - 20; from < ISLAND.getX() + 50; from += 40)
            server.runCommand(end + "fill %d 86 %d %d 89 %d minecraft:end_stone".formatted(from, ISLAND.getZ() - 28, from + 39, ISLAND.getZ() + 30));
        server.runCommand(end + "fill %d 90 %d %d 90 %d minecraft:end_stone_bricks".formatted(ISLAND.getX() - 6, ISLAND.getZ() - 5, ISLAND.getX() + 24, ISLAND.getZ() - 3));
        server.runCommand(end + "fill %d 90 %d %d 90 %d minecraft:purpur_block".formatted(ISLAND.getX() - 6, ISLAND.getZ() - 3, ISLAND.getX() + 24, ISLAND.getZ() - 3));
        server.runOnServer(s -> {
            track(s.overworld(), YARD, -110, 45);
            track(s.getLevel(Level.END), ISLAND, -80, 45);
        });
        context.waitTicks(40);
        station(server, Level.OVERWORLD, "create:track_station", YARD, new BlockPos(0, 0, -3));
        station(server, Level.OVERWORLD, "create_elsewhere:unstable_station", MEADOW, new BlockPos(0, 1, -4));
        station(server, Level.END, "create_elsewhere:unstable_station", ISLAND, new BlockPos(0, 1, -4));
        station(server, Level.END, "create:track_station", AWAY, new BlockPos(0, 0, -3));
        context.waitTicks(40);
        server.runOnServer(s -> {
            name(s, Level.OVERWORLD, YARD.offset(0, 0, -3), "Yard");
            name(s, Level.OVERWORLD, MEADOW.offset(0, 1, -4), "Meadow");
            name(s, Level.END, ISLAND.offset(0, 1, -4), "Island");
            name(s, Level.END, AWAY.offset(0, 0, -3), "Away");
            for (ServerLevel level : List.of(s.overworld(), s.getLevel(Level.END))) {
                BlockPos at = (level == s.overworld() ? MEADOW : ISLAND).offset(0, 1, -4);
                for (int x = 1; x <= 2; x++)
                    level.setBlockAndUpdate(at.west(x), block("create_elsewhere:vacuum_line"));
                for (int y = 0; y <= 1; y++)
                    level.setBlockAndUpdate(at.offset(-3, y, 0), block("create_elsewhere:vacuum_tank"));
            }
            for (int wagon = 0; wagon < WAGONS; wagon++)
                wagon(s.overworld(), YARD.offset(1 + wagon * 9, 1, 0), wagon == 0);
        });
        context.waitTicks(40);
        String wrong = server.computeOnServer(s -> {
            String trouble = Rails.assemble(s.overworld(), YARD);
            ((StationBlockEntity) s.overworld().getBlockEntity(YARD.north(3))).exitAssemblyMode();
            return trouble;
        });
        if (!wrong.isEmpty())
            throw new AssertionError(wrong);
        context.waitTicks(20);
        server.runOnServer(s -> {
            Entity villager = EntityTypes.VILLAGER.create(s.overworld(), EntitySpawnReason.COMMAND);
            CarriageContraptionEntity last = train().carriages.getLast().anyAvailableEntity();
            villager.setPos(last.position());
            s.overworld().addFreshEntity(villager);
            last.addSittingPassenger(villager, 0);
        });
        context.waitTicks(20);
    }

    private static void track(ServerLevel level, BlockPos start, int from, int to) {
        for (int x = from; x <= to; x++)
            level.setBlockAndUpdate(start.east(x), block("create:track").setValue(TrackBlock.SHAPE, TrackShape.XO));
    }

    private static void station(TestServerContext server, ResourceKey<Level> dimension, String id, BlockPos start, BlockPos off) {
        BlockPos at = start.offset(off);
        server.runCommand("execute in %s run setblock %d %d %d %s{TargetTrack:[I;%d,%d,%d],TargetDirection:1b}"
            .formatted(dimension.identifier(), at.getX(), at.getY(), at.getZ(), id, -off.getX(), -off.getY(), -off.getZ()));
    }

    private static void name(MinecraftServer server, ResourceKey<Level> dimension, BlockPos at, String name) {
        ((StationBlockEntity) server.getLevel(dimension).getBlockEntity(at)).updateName(name);
    }

    /** Seven long and four high, with its front to the west. The first one is copper and brass and has the driver. */
    private static void wagon(ServerLevel level, BlockPos bogey, boolean first) {
        for (int x = 0; x <= 4; x += 4)
            level.setBlockAndUpdate(bogey.east(x), block("create:small_bogey").setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        for (int x = 0; x < 7; x++) {
            String side = first ? x < 2 ? "create:brass_casing" : "create:copper_casing" : x % 3 == 0 ? "minecraft:stripped_dark_oak_log" : "minecraft:dark_oak_planks";
            boolean window = first ? x == 1 || x == 5 : x % 3 == 1;
            for (int z = -1; z <= 1; z++) {
                put(level, bogey.offset(x - 1, 1, z), "create:railway_casing");
                put(level, bogey.offset(x - 1, 4, z), first ? "create:brass_casing" : "create:railway_casing");
                if (z == 0 && x > 0 && x < 6)
                    continue;
                put(level, bogey.offset(x - 1, 2, z), side);
                put(level, bogey.offset(x - 1, 3, z), window && z != 0 ? "minecraft:glass" : side);
            }
        }
        if (first) {
            level.setBlockAndUpdate(bogey.offset(1, 2, 0), block("create:controls").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            level.setBlockAndUpdate(bogey.offset(2, 2, 0), block("create:blaze_burner").setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING));
        }
        put(level, bogey.offset(first ? 0 : 3, 2, 0), "create:white_seat");
        put(level, bogey.offset(4, 2, 0), "create:red_seat");
        level.addFreshEntity(new SuperGlueEntity(level, SuperGlueEntity.span(bogey.offset(-1, 0, -1), bogey.offset(5, 4, 1))));
    }

    private static void put(ServerLevel level, BlockPos pos, String id) {
        level.setBlockAndUpdate(pos, block(id));
    }

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)).defaultBlockState();
    }

    /** From the platform's side, a little above. */
    private static void look(ClientGameTestContext context, TestServerContext server, ResourceKey<Level> dimension, BlockPos start) {
        server.runOnServer(s -> stand(s, dimension, start));
        context.waitTicks(60);
    }

    private static void stand(MinecraftServer server, ResourceKey<Level> dimension, BlockPos start) {
        Vec3 eye = Vec3.atLowerCornerOf(start).add(-3.2, 5.2, -15.5), to = Vec3.atLowerCornerOf(start).add(6.2, 2.5, 0.5).subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        player(server).teleportTo(server.getLevel(dimension), eye.x, eye.y - 1.62, eye.z, Set.of(), yaw, pitch, true);
    }

    /** Fills the station in the meadow and sends the train there, to the island and away from it. */
    private static void schedule(TestServerContext server) {
        server.runOnServer(s -> {
            BlockPos at = MEADOW.offset(0, 1, -4);
            Vacuums.put(s.overworld(), at, 10, 40);
            UnstableStationBlockEntity station = (UnstableStationBlockEntity) s.overworld().getBlockEntity(at);
            station.matter().load(new ItemStack(ElsewhereItems.STABILIZED_MATTER, 8));
            train().runtime.setSchedule(new Schedule(List.of(entry(new TeleportInstruction(TeleportInstruction.ID), "Island", List.of()), travel("Away")), false, 0), false);
        });
    }

    private static void back(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            train().runtime.discardSchedule();
            for (TrackGraph graph : Create.RAILWAYS.trackNetworks.values())
                for (GlobalStation station : graph.getPoints(EdgePointType.STATION))
                    if (station.name.equals("Meadow"))
                        Crossing.to(s, train(), graph, station).go(s);
        });
        context.waitTicks(100);
    }

    private static ScheduleEntry travel(String to) {
        ScheduledDelay delay = new ScheduledDelay(AllSchedules.DELAY);
        delay.getData().putInt("Value", 1);
        return entry(new DestinationInstruction(AllSchedules.DESTINATION), to, List.of(List.of(delay)));
    }

    private static ScheduleEntry entry(ScheduleInstruction instruction, String to, List<List<ScheduleWaitCondition>> conditions) {
        instruction.getData().putString("Text", to);
        return new ScheduleEntry(instruction, conditions);
    }

    private static Train train() {
        return Create.RAILWAYS.trains.values().iterator().next();
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }
}
