package io.github.soryyyn.elsewhere.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllMapDecorationTypes;
import com.zurrtum.create.AllSchedules;
import com.zurrtum.create.Create;
import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.content.trains.schedule.ScheduleScreen;
import com.zurrtum.create.client.content.trains.station.AssemblyScreen;
import com.zurrtum.create.client.content.trains.station.StationScreen;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.trains.entity.Carriage;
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
import io.github.soryyyn.elsewhere.client.pressure.station.PassageView;
import io.github.soryyyn.elsewhere.client.pressure.station.RiderView;
import io.github.soryyyn.elsewhere.client.pressure.station.UnstableStationClient;
import io.github.soryyyn.elsewhere.pressure.station.Crossing;
import io.github.soryyyn.elsewhere.pressure.station.Step;
import io.github.soryyyn.elsewhere.pressure.station.TeleportInstruction;
import io.github.soryyyn.elsewhere.pressure.station.UnstableStationBlockEntity;
import io.github.soryyyn.elsewhere.pressure.station.WagonPlace;
import io.github.soryyyn.elsewhere.pressure.station.Wait;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A whole train goes to a station in any dimension, with the player, the animals and the cargo in it. An Unstable Station does that when
 * the train's schedule says so and it has the vacuum and matter for it.
 */
public class UnstableStationClientGameTest implements FabricClientGameTest {
    private static final BlockPos HOME = new BlockPos(0, -60, 0), FAR = new BlockPos(1200, -60, 0), END = new BlockPos(1200, 90, 1200), SHORT = new BlockPos(1200, 90, 1230);
    /** The Unstable Stations. A train that goes on from one drives west, to a lower x. */
    private static final BlockPos LEAVES = FAR.west(25), ARRIVES = END.east(20), RETURNS = END.west(25), BACK = HOME.east(20);
    private static final int LENGTH = 40;
    /** A map in the hand is drawn, and its marks are checked, a sixteenth a tick. */
    private static final int MAP_DRAWN = 40;

    private static List<WagonPlace> foretold = List.of();
    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        TestWorldSave save;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamerule random_tick_speed 0", "gamemode creative @a"))
                server.runCommand(command);
            crossing(context, server);
            schedule(context, server);
            onlookers(context, server);
            interrupted(context, server);
            screens(context, server);
            onMap(context, server);
            save = singleplayer.getWorldSave();
        }
        try (TestSingleplayerContext reopened = save.open()) {
            stillOnMap(context, reopened.getServer());
        }
        if (!failures.isEmpty())
            throw new AssertionError(String.join("\n", failures));
    }

    private void crossing(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        lay(context, server, Level.OVERWORLD, HOME, LENGTH);
        lay(context, server, Level.OVERWORLD, FAR, LENGTH);
        lay(context, server, Level.END, END, LENGTH);
        lay(context, server, Level.END, SHORT, 9);
        server.runOnServer(s -> player(s).teleportTo(s.overworld(), HOME.getX() + 4.5, HOME.getY() + 4, HOME.getZ() + 6.5, Set.of(), 160, 20, true));
        context.waitTicks(20);
        server.runOnServer(s -> {
            wagon(s.overworld(), HOME.offset(1, 1, 0));
            wagon(s.overworld(), HOME.offset(9, 1, 0));
        });
        context.waitTicks(20);
        String trouble = server.computeOnServer(s -> {
            String wrong = Rails.assemble(s.overworld(), HOME);
            ((StationBlockEntity) s.overworld().getBlockEntity(HOME.north(3))).exitAssemblyMode();
            return wrong;
        });
        check(trouble.isEmpty(), "a train is made of it: " + trouble);
        context.waitTicks(20);
        server.runOnServer(s -> {
            CarriageContraptionEntity wagon = wagon(s);
            ServerPlayer player = player(s);
            wagon.addSittingPassenger(player, 0);
            Entity pig = EntityTypes.PIG.create(s.overworld(), EntitySpawnReason.COMMAND);
            pig.setPos(wagon.position());
            s.overworld().addFreshEntity(pig);
            wagon.addSittingPassenger(pig, 1);
        });
        context.waitTicks(20);
        check(server.computeOnServer(s -> aboard(s, Level.OVERWORLD, HOME)), "player, pig and diamonds are in the train: " + server.computeOnServer(this::told));
        context.takeScreenshot(TestScreenshotOptions.of("crossing_home").withSize(1280, 720).disableCounterPrefix());
        server.runCommand("execute in minecraft:the_end run forceload remove all");
        context.waitTicks(100);
        check(!server.computeOnServer(s -> s.getLevel(Level.END).isLoaded(END)), "nothing is loaded at the other station");

        // Act & Assert
        check(!server.computeOnServer(s -> go(s, Level.END, SHORT)), "a track that is too short does not get the train");
        check(server.computeOnServer(s -> go(s, Level.END, END)), "the train goes to the End");
        check(!server.computeOnServer(s -> s.getLevel(Level.END).isLoaded(END.east(4))), "sending it there loads no chunk by itself");
        context.waitTicks(200);
        check(server.computeOnServer(s -> aboard(s, Level.END, END)), "player, pig and diamonds are in the End: " + server.computeOnServer(this::told));
        double off = server.computeOnServer(s -> offForetold());
        check(off < 0.05, "its wagons stand where the other station was told they would, the furthest off by " + off);
        context.takeScreenshot(TestScreenshotOptions.of("crossing_end").withSize(1280, 720).disableCounterPrefix());
        double before = server.computeOnServer(s -> Rails.at());
        for (int tick = 0; tick < 40; tick++) {
            server.runOnServer(s -> Rails.drive(0.2));
            context.waitTicks(1);
        }
        double driven = server.computeOnServer(s -> Rails.at()) - before;
        check(driven > 5, "it drives on there: " + driven);

        server.runCommand("forceload remove all");
        context.waitTicks(100);
        check(server.computeOnServer(s -> go(s, Level.OVERWORLD, HOME)), "the train goes home");
        context.waitTicks(200);
        check(server.computeOnServer(s -> aboard(s, Level.OVERWORLD, HOME)), "player, pig and diamonds are home: " + server.computeOnServer(this::told));

        check(server.computeOnServer(s -> go(s, Level.OVERWORLD, FAR)), "the train goes far away in the same dimension");
        context.waitTicks(200);
        check(server.computeOnServer(s -> aboard(s, Level.OVERWORLD, FAR)), "player, pig and diamonds are far away: " + server.computeOnServer(this::told));
        context.takeScreenshot(TestScreenshotOptions.of("crossing_far").withSize(1280, 720).disableCounterPrefix());
    }

    private void schedule(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        name(context, server, Level.OVERWORLD, FAR, "Far");
        place(context, server, Level.OVERWORLD, LEAVES, "Departure");
        server.runOnServer(s -> train().runtime.setSchedule(new Schedule(List.of(teleport("Edge*"), travel("Cellar"), teleport("Home")), false, 0), false));
        waitFor(context, server, 400, s -> station(s, Level.OVERWORLD, LEAVES).trainPresent);
        check(at("Departure"), "the train drives to the nearest Unstable Station first: " + where());

        // Act & Assert
        waits(context, server, Wait.NAME, "no Unstable Station has that name");
        String missing = goggles(context, LEAVES);
        check(missing.contains("Departure:") && missing.contains("No Unstable Station has that name"), "goggles say so: " + missing);
        lookAt(context, server, LEAVES);
        Hud.shot(context, "unstable_station_no_name");
        seat(context, server);
        server.runCommand("execute in minecraft:the_end run forceload add %d %d %d %d".formatted(END.getX() - 32, END.getZ() - 8, END.getX() + LENGTH + 8, END.getZ() + 8));
        context.waitTicks(60);
        place(context, server, Level.END, ARRIVES, "Edge of the End");
        place(context, server, Level.END, RETURNS, "Return");
        name(context, server, Level.END, END, "Cellar");
        server.runCommand("forceload add %d %d %d %d".formatted(HOME.getX(), HOME.getZ() - 8, HOME.getX() + LENGTH + 8, HOME.getZ() + 8));
        context.waitTicks(60);
        place(context, server, Level.OVERWORLD, BACK, "Home");

        waits(context, server, Wait.VACUUM, "it has no vacuum");
        String empty = goggles(context, LEAVES);
        check(empty.contains("Needs vacuum 10"), "goggles say which it needs: " + empty);
        server.runOnServer(s -> Vacuums.put(s.overworld(), LEAVES.north(3), 10, 7));
        waits(context, server, Wait.VACUUM, "7 are not enough for two wagons");
        context.waitTicks(10);
        String little = goggles(context, LEAVES);
        check(little.contains("Vacuum: 10") && little.contains("Needs more vacuum for this train"), "goggles say so: " + little);
        server.runOnServer(s -> Vacuums.put(s.overworld(), LEAVES.north(3), 10, 9));
        waits(context, server, Wait.MATTER, "it has no matter");
        int left = server.computeOnServer(s -> DirectBeltInputBehaviour.get(s.overworld(), LEAVES.north(3), DirectBeltInputBehaviour.TYPE)
            .handleInsertion(new ItemStack(ElsewhereItems.STABILIZED_MATTER, 1), Direction.SOUTH, false).getCount());
        check(left == 0, "a belt brings it a piece");
        waits(context, server, Wait.MATTER, "one piece is not enough for two wagons");
        String one = goggles(context, LEAVES);
        check(one.contains("Stabilized Matter: 1") && one.contains("Needs 2 Stabilized Matter for this train"), "goggles say so: " + one);
        server.runOnServer(s -> station(s, Level.END, ARRIVES).getStation().assembling = true);
        server.runCommand("setblock %d %d %d minecraft:hopper[facing=down]{Items:[{Slot:0b,id:\"create_elsewhere:stabilized_matter\",count:4}]}"
            .formatted(LEAVES.getX(), LEAVES.getY() + 1, LEAVES.getZ() - 3));
        waitFor(context, server, 100, s -> station(s, Level.OVERWORLD, LEAVES).matter().pieces() == 5);
        check(server.computeOnServer(s -> station(s, Level.OVERWORLD, LEAVES).matter().pieces()) == 5, "a hopper brings it four more");
        waits(context, server, Wait.ROOM, "a train is being built at the other one");

        server.runCommand("setblock %d %d %d minecraft:air".formatted(LEAVES.getX(), LEAVES.getY() + 1, LEAVES.getZ() - 3));
        server.runOnServer(s -> station(s, Level.END, ARRIVES).getStation().assembling = false);
        waits(context, server, Wait.NONE, "it lacks nothing");
        context.waitTicks(Step.LEAVES.ticks / 2);
        server.runOnServer(s -> train().runtime.paused = true);
        context.waitTicks(100);
        check(at("Departure") && server.computeOnServer(s -> station(s, Level.OVERWORLD, LEAVES).amount()) == 9, "without its schedule it stays and pays nothing: " + where());
        server.runOnServer(s -> train().runtime.paused = false);
        waitFor(context, server, 400, s -> at("Edge of the End"));
        check(at("Edge of the End"), "with it, it goes: " + where());
        check(server.computeOnServer(s -> station(s, Level.OVERWORLD, LEAVES).matter().pieces() == 3 && Math.abs(station(s, Level.OVERWORLD, LEAVES).amount() - 1) < 0.01),
            "the station it left paid 2 matter and 8 vacuum");
        waitFor(context, server, 60, s -> aboard(s, Level.END, ARRIVES));
        check(server.computeOnServer(s -> aboard(s, Level.END, ARRIVES)), "player, pig and diamonds came along: " + server.computeOnServer(this::told));

        server.runOnServer(s -> {
            Vacuums.put(s.getLevel(Level.END), RETURNS.north(3), 10, 40);
            station(s, Level.END, RETURNS).matter().load(new ItemStack(ElsewhereItems.STABILIZED_MATTER, 2));
        });
        waitFor(context, server, 600, s -> at("Cellar"));
        check(at("Cellar"), "it drives on with the next entry: " + where());
        waitFor(context, server, 1200, s -> at("Return"));
        check(at("Return"), "it drives to the station that sends it home: " + where());
        waitFor(context, server, 600, s -> at("Home"));
        waitFor(context, server, 60, s -> aboard(s, Level.OVERWORLD, BACK));
        check(at("Home") && server.computeOnServer(s -> aboard(s, Level.OVERWORLD, BACK)), "and it is home again: " + server.computeOnServer(this::told));
    }

    /** The train goes without the player, who comes after it, and then waits for it at the other station. */
    private void onlookers(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        stock(server);
        standBy(context, server, Level.OVERWORLD, BACK);

        // Act
        sendTo(server, "Edge*");
        waitFor(context, server, 200, s -> at("Edge of the End"));
        context.waitTicks(30);
        standBy(context, server, Level.END, ARRIVES);
        List<Integer> late = watch(context, 60);

        // Assert
        check(late.getFirst() < 20 && late.get(1) == 0, "who comes after a train finds it there: first seen, ticks hidden, most specks " + late);
        check(late.getLast() < 60, "and no specks: " + late);
        context.takeScreenshot(TestScreenshotOptions.of("crossing_followed").withSize(1280, 720).disableCounterPrefix());

        // Arrange
        standBy(context, server, Level.OVERWORLD, BACK);

        // Act
        sendTo(server, "Home");
        List<Integer> signals = new ArrayList<>();
        waitFor(context, server, 200, s -> {
            signals.add(signal(s));
            return at("Home");
        });
        List<Integer> waiting = watch(context, 80);

        // Assert
        check(waiting.get(1) > 15 && waiting.get(1) < 50 && waiting.getLast() > 60, "who waits for a train sees specks close in before it is there: " + waiting);
        check(server.computeOnServer(s -> at("Home")), "the train is home: " + where());
        check(signals.getFirst() <= 1 && signals.getLast() >= 14 && signals.equals(signals.stream().sorted().toList()), "the signal of the station it comes to only rises: " + signals);
        check(server.computeOnServer(UnstableStationClientGameTest::signal) == 0, "and ends once it is there");
    }

    /** The train is taken apart on its way, the player gets off in the dark, and nobody is left at the station it leaves. */
    private void interrupted(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        stock(server);
        standBy(context, server, Level.OVERWORLD, BACK);
        context.waitTicks(40);
        seat(context, server);
        double before = brightness(context, "crossing_seated");

        // Act
        sendTo(server, "Edge*");
        waitFor(context, server, 60, s -> signal(s) >= 12);
        double dark = brightness(context, "crossing_dark");
        Train gone = context.computeOnClient(mc -> com.zurrtum.create.client.Create.RAILWAYS.trains.remove(train().id));
        context.waitTicks(2);
        server.runOnServer(s -> train().runtime.paused = true);
        context.waitTicks(30);
        double after = brightness(context, "crossing_called_off");
        context.runOnClient(mc -> com.zurrtum.create.client.Create.RAILWAYS.trains.put(gone.id, gone));

        // Assert
        check(dark < before * 0.8, "it is darker in a train that leaves: %.1f, then %.1f".formatted(before, dark));
        check(after > before * 0.9, "and bright again once the train is taken apart: %.1f".formatted(after));
        check(at("Home"), "the train stayed: " + where());

        // Arrange
        // a client that has no train any more throws its wagons away
        standBy(context, server, Level.END, ARRIVES);
        standBy(context, server, Level.OVERWORLD, BACK);
        context.waitTicks(40);
        seat(context, server);

        // Act
        server.runOnServer(s -> train().runtime.paused = false);
        context.waitFor(mc -> RiderView.holdsAll(), 200);
        server.runOnServer(s -> player(s).stopRiding());
        waitFor(context, server, 200, s -> at("Edge of the End"));
        server.runOnServer(s -> player(s).stopRiding());
        int held = 0;
        while (held < 200 && context.computeOnClient(mc -> RiderView.holdsAll())) {
            context.waitTicks(1);
            held++;
        }

        // Assert
        check(held < 80, "who gets off in the dark sees again after ticks: " + held);

        // Arrange
        stock(server);
        standBy(context, server, Level.END, ARRIVES);
        context.waitTicks(40);
        BlockPos lamp = ARRIVES.north(3).above();
        server.runOnServer(s -> s.getLevel(Level.END).setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState()));
        seat(context, server);
        server.runCommand("execute in minecraft:the_end run forceload remove all");

        // Act
        sendTo(server, "Home");
        waitFor(context, server, 100, s -> isLit(s, lamp));
        boolean lit = server.computeOnServer(s -> isLit(s, lamp));
        waitFor(context, server, 200, s -> at("Home"));
        context.waitTicks(150);
        boolean loaded = server.computeOnServer(s -> s.getLevel(Level.END).isLoaded(lamp));
        server.runCommand("execute in minecraft:the_end run forceload add %d %d %d %d".formatted(END.getX() - 32, END.getZ() - 8, END.getX() + LENGTH + 8, END.getZ() + 8));
        context.waitTicks(60);

        // Assert
        check(lit && !loaded, "a lamp on the station lights up as the train leaves, then nobody is there any more: " + lit + ", " + loaded);
        check(!server.computeOnServer(s -> isLit(s, lamp)), "and it is dark when someone comes back");
        check(at("Home"), "the train is home: " + where());
        server.runOnServer(s -> s.getLevel(Level.END).removeBlock(lamp, false));
    }

    private static boolean isLit(MinecraftServer server, BlockPos lamp) {
        BlockState state = server.getLevel(Level.END).getBlockState(lamp);
        return state.is(Blocks.REDSTONE_LAMP) && state.getValue(BlockStateProperties.LIT);
    }

    /** How bright the middle of the screen is, from 0 to 255. */
    private static double brightness(ClientGameTestContext context, String name) {
        try (InputStream file = Files.newInputStream(context.takeScreenshot(name)); NativeImage picture = NativeImage.read(file)) {
            long sum = 0;
            int count = 0;
            for (int x = picture.getWidth() / 4; x < picture.getWidth() * 3 / 4; x += 4)
                for (int y = picture.getHeight() / 4; y < picture.getHeight() * 3 / 4; y += 4) {
                    int color = picture.getPixel(x, y);
                    sum += (color >> 16 & 255) + (color >> 8 & 255) + (color & 255);
                    count += 3;
                }
            return (double) sum / count;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Vacuum and matter for one more trip from the stations at home and in the End. */
    private static void stock(TestServerContext server) {
        server.runOnServer(s -> {
            for (UnstableStationBlockEntity station : List.of(station(s, Level.OVERWORLD, BACK), station(s, Level.END, ARRIVES))) {
                Vacuums.put(station.getLevel(), station.getBlockPos(), 10, 40);
                station.matter().load(new ItemStack(ElsewhereItems.STABILIZED_MATTER, 2));
            }
        });
    }

    /** What redstone on top of the station at home gets. */
    private static int signal(MinecraftServer server) {
        BlockPos at = station(server, Level.OVERWORLD, BACK).getBlockPos();
        return server.overworld().getSignal(at, Direction.UP);
    }

    private static void sendTo(TestServerContext server, String name) {
        server.runOnServer(s -> train().runtime.setSchedule(new Schedule(List.of(teleport(name)), false, 0), false));
    }

    private static void standBy(ClientGameTestContext context, TestServerContext server, ResourceKey<Level> dimension, BlockPos start) {
        server.runOnServer(s -> {
            player(s).stopRiding();
            Vec3 by = Vec3.atBottomCenterOf(start.offset(4, 0, -5));
            player(s).teleportTo(s.getLevel(dimension), by.x, by.y, by.z, Set.of(), 0, 10, true);
        });
        context.waitFor(mc -> mc.level != null && mc.level.dimension() == dimension, 200);
    }

    /** What the client shows in those ticks: when it first has a wagon, for how many ticks it hides one, and the most particles there are. */
    private static List<Integer> watch(ClientGameTestContext context, int ticks) {
        int first = ticks, hidden = 0, most = 0;
        for (int tick = 0; tick < ticks; tick++) {
            List<Boolean> wagons = context.computeOnClient(mc -> {
                List<Boolean> seen = new ArrayList<>();
                for (Entity entity : mc.level.entitiesForRendering())
                    if (entity instanceof CarriageContraptionEntity)
                        seen.add(PassageView.hides(entity));
                return seen;
            });
            if (!wagons.isEmpty())
                first = Math.min(first, tick);
            if (wagons.contains(true))
                hidden++;
            String[] counted = context.computeOnClient(mc -> mc.particleEngine.countParticles()).trim().split(" ");
            most = Math.max(most, Integer.parseInt(counted[counted.length - 1]));
            context.waitTicks(1);
        }
        return List.of(first, hidden, most);
    }

    private void screens(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            player(s).stopRiding();
            player(s).setItemInHand(InteractionHand.MAIN_HAND, written(s, new Schedule(List.of(teleport("Edge of the End"), travel("Cellar")), true, 0)));
        });
        context.waitTicks(20);

        // Act
        use(context, null);
        context.waitFor(mc -> mc.gui.screen() instanceof ScheduleScreen, 100);
        context.waitTicks(20);
        context.takeScreenshot("unstable_station_schedule");
        int[] corner = context.computeOnClient(mc -> new int[] {((ScheduleScreen) mc.gui.screen()).getGuiLeft(), ((ScheduleScreen) mc.gui.screen()).getGuiTop()});
        context.runOnClient(mc -> mc.gui.screen().mouseClicked(new MouseButtonEvent(corner[0] + 25 + 40, corner[1] + 25 + 12, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0)), false));
        context.waitTicks(5);
        EditBox box = context.computeOnClient(mc -> (EditBox) mc.gui.screen().children().stream().filter(EditBox.class::isInstance).findFirst().orElse(null));
        check(box != null && box.getValue().equals("Edge of the End"), "the entry opens with its name in a box");
        context.runOnClient(mc -> {
            box.setFocused(true);
            box.setValue("");
        });
        context.waitTicks(10);
        context.takeScreenshot("unstable_station_schedule_names");
        context.runOnClient(mc -> mc.gui.setScreen(null));

        // Assert
        List<String> names = context.computeOnClient(mc -> com.zurrtum.create.client.Create.RAILWAYS.trackNetworks.values().stream()
            .flatMap(graph -> graph.getPoints(EdgePointType.STATION).stream()).filter(UnstableStationClient::isUnstable).map(station -> station.name).sorted().toList());
        check(names.equals(List.of("Departure", "Edge of the End", "Home", "Return")), "a client knows the unstable ones: " + names);

        // Act & Assert
        server.runOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            Vec3 by = Vec3.atBottomCenterOf(BACK.north(6));
            player(s).teleportTo(s.overworld(), by.x, by.y, by.z, Set.of(), 0, 30, true);
        });
        context.waitTicks(20);
        use(context, BACK.north(3));
        context.waitFor(mc -> mc.gui.screen() instanceof StationScreen, 100);
        context.waitTicks(20);
        context.takeScreenshot("unstable_station_screen");
        context.runOnClient(mc -> mc.gui.setScreen(null));
        // the screen that closes still tells the station to leave assembly mode
        context.waitTicks(5);
        Train crossed = train();
        String state = server.computeOnServer(s -> {
            crossed.runtime.discardSchedule();
            StringBuilder told = new StringBuilder();
            crossed.carriages.forEach(wagon -> {
                CarriageContraptionEntity entity = wagon.anyAvailableEntity();
                told.append(wagon.getPresentDimensions()).append(entity == null ? " no entity" : " yaw " + entity.yaw + " pitch " + entity.pitch).append("; ");
            });
            station(s, Level.OVERWORLD, BACK).enterAssemblyMode(player(s));
            return told + "assembling " + station(s, Level.OVERWORLD, BACK).isAssembling();
        });
        context.waitTicks(20);
        check(!Create.RAILWAYS.trains.containsValue(crossed), "a train that crossed can be taken apart: " + state);
        use(context, BACK.north(3));
        context.waitTicks(20);
        context.takeScreenshot("unstable_station_assembly");
        String seen = context.computeOnClient(mc -> {
            StationBlockEntity station = (StationBlockEntity) mc.level.getBlockEntity(BACK.north(3));
            return mc.gui.screen() + ", assembling " + station.isAssembling() + ", imminent " + station.imminentTrain + ", station " + station.getStation()
                + ", holds " + station.getAutoSchedule() + ", player at " + mc.player.position() + " with " + mc.player.getMainHandItem();
        });
        check(context.computeOnClient(mc -> mc.gui.screen() instanceof AssemblyScreen), "a train can be put together there too: " + seen);
        context.runOnClient(mc -> mc.gui.setScreen(null));
    }

    private void onMap(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND,
            MapItem.create(s.overworld(), BACK.getX(), BACK.getZ(), (byte) 0, true, false)));
        context.waitTicks(MAP_DRAWN);

        // Act & Assert
        use(context, BACK.north(3));
        context.waitTicks(MAP_DRAWN);
        check(marked(context).equals(List.of("Home")), "a map used on the station shows it with its name: " + marked(context));
        Hud.shot(context, "unstable_station_map");
        use(context, BACK.north(3));
        context.waitTicks(MAP_DRAWN);
        check(marked(context).isEmpty(), "used on it again, the map shows it no more: " + marked(context));
        use(context, BACK.north(3));
        context.waitTicks(MAP_DRAWN);
        name(context, server, Level.OVERWORLD, BACK, "Home by the sea");
        context.waitTicks(MAP_DRAWN);
        check(marked(context).equals(List.of("Home by the sea")), "a new name of the station gets onto the map: " + marked(context));
    }

    private void stillOnMap(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        context.waitTicks(MAP_DRAWN);

        // Act & Assert
        check(marked(context).equals(List.of("Home by the sea")), "the map still shows the station in a world that was opened again: " + marked(context));
        server.runOnServer(s -> s.overworld().destroyBlock(BACK.north(3), false));
        context.waitTicks(MAP_DRAWN);
        check(marked(context).isEmpty(), "a station that is broken goes off the map: " + marked(context));
    }

    /** The names of the stations on the map in the player's hand, as the player sees it. */
    private static List<String> marked(ClientGameTestContext context) {
        return context.computeOnClient(mc -> {
            List<String> names = new ArrayList<>();
            MapItemSavedData map = MapItem.getSavedData(mc.player.getMainHandItem(), mc.level);
            if (map == null)
                return List.of("no map");
            for (MapDecoration mark : map.getDecorations())
                if (mark.type().equals(AllMapDecorationTypes.STATION_MAP_DECORATION))
                    names.add(mark.name().map(Component::getString).orElse("no name"));
            return names;
        });
    }

    /** Uses what is in the hand, on that block if there is one. */
    private static void use(ClientGameTestContext context, @Nullable BlockPos at) {
        context.runOnClient(mc -> {
            if (at == null)
                mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
            else
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.NORTH, at, false));
        });
    }

    private static ItemStack written(MinecraftServer server, Schedule schedule) {
        ItemStack item = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("create:schedule")));
        TagValueOutput view = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
        schedule.write(view);
        item.set(AllDataComponents.TRAIN_SCHEDULE, view.buildResult());
        return item;
    }

    private static ScheduleEntry teleport(String to) {
        return entry(new TeleportInstruction(TeleportInstruction.ID), to, List.of());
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

    private void waits(ClientGameTestContext context, TestServerContext server, Wait why, String because) {
        waitFor(context, server, 40, s -> station(s, Level.OVERWORLD, LEAVES).waits() == why);
        Wait now = server.computeOnServer(s -> station(s, Level.OVERWORLD, LEAVES).waits());
        check(now == why && at("Departure"), "waits for " + why + ", " + because + ": " + now + ", " + where());
        context.waitTicks(5);
    }

    private static void waitFor(ClientGameTestContext context, TestServerContext server, int ticks, Predicate<MinecraftServer> until) {
        for (int tick = 0; tick < ticks && !server.computeOnServer(until::test); tick++)
            context.waitTicks(1);
    }

    private static boolean at(String name) {
        GlobalStation station = train().getCurrentStation();
        return station != null && station.name.equals(name);
    }

    private static String where() {
        return (train().getCurrentStation() == null ? "at no station" : "at " + train().getCurrentStation().name) + ", entry " + train().runtime.currentEntry
            + " " + train().runtime.state + ", x " + train().carriages.getFirst().getLeadingPoint().getPosition(train().graph).x;
    }

    private static UnstableStationBlockEntity station(MinecraftServer server, ResourceKey<Level> dimension, BlockPos start) {
        return (UnstableStationBlockEntity) server.getLevel(dimension).getBlockEntity(start.north(3));
    }

    private static String goggles(ClientGameTestContext context, BlockPos start) {
        return context.computeOnClient(mc -> {
            List<Component> tooltip = new ArrayList<>();
            ((IHaveGoggleInformation) ((UnstableStationBlockEntity) mc.level.getBlockEntity(start.north(3))).getBehaviour(TooltipBehaviour.TYPE))
                .addToGoggleTooltip(tooltip, false);
            return tooltip.stream().map(Component::getString).collect(Collectors.joining(" | "));
        });
    }

    /** Stands the player in front of that station, with goggles on. */
    private static void lookAt(ClientGameTestContext context, TestServerContext server, BlockPos start) {
        server.runOnServer(s -> {
            player(s).stopRiding();
            player(s).setItemSlot(EquipmentSlot.HEAD, new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("create:goggles"))));
            player(s).teleportTo(s.overworld(), start.getX() + 2.5, start.getY(), start.getZ() - 5.5, Set.of(), 40, 25, true);
        });
        context.waitTicks(20);
    }

    private static void seat(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            player(s).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            wagon(s).addSittingPassenger(player(s), 0);
        });
        context.waitTicks(20);
    }

    /** An Unstable Station at that track, with that name. */
    private static void place(ClientGameTestContext context, TestServerContext server, ResourceKey<Level> dimension, BlockPos start, String name) {
        server.runCommand("execute in %s run setblock %d %d %d create_elsewhere:unstable_station{TargetTrack:[I;0,0,3],TargetDirection:1b}"
            .formatted(dimension.identifier(), start.getX(), start.getY(), start.getZ() - 3));
        context.waitTicks(20);
        name(context, server, dimension, start, name);
    }

    private static void name(ClientGameTestContext context, TestServerContext server, ResourceKey<Level> dimension, BlockPos start, String name) {
        server.runOnServer(s -> ((StationBlockEntity) s.getLevel(dimension).getBlockEntity(start.north(3))).updateName(name));
        context.waitTicks(5);
    }

    private static void lay(ClientGameTestContext context, TestServerContext server, ResourceKey<Level> dimension, BlockPos start, int length) {
        String in = "execute in " + dimension.identifier() + " run ";
        server.runCommand(in + "forceload add %d %d %d %d".formatted(start.getX() - 32, start.getZ() - 8, start.getX() + LENGTH + 8, start.getZ() + 8));
        context.waitTicks(60);
        server.runOnServer(s -> {
            ServerLevel level = s.getLevel(dimension);
            int west = length == LENGTH ? -30 : 0;
            for (BlockPos floor : BlockPos.betweenClosed(start.offset(west, -1, -5), start.offset(length, -1, 5)))
                level.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
            for (int x = west; x <= length; x++)
                level.setBlockAndUpdate(start.east(x), block("create:track").setValue(TrackBlock.SHAPE, TrackShape.XO));
        });
        context.waitTicks(20);
        server.runCommand(in + "setblock %d %d %d create:track_station{TargetTrack:[I;0,0,3],TargetDirection:1b}".formatted(start.getX(), start.getY(), start.getZ() - 3));
        context.waitTicks(20);
    }

    /** A wagon on two bogeys, the first one there, with a Blaze Burner at the controls, two seats and a barrel with diamonds. */
    private static void wagon(ServerLevel level, BlockPos bogey) {
        for (int x = 0; x <= 4; x += 4)
            level.setBlockAndUpdate(bogey.east(x), block("create:small_bogey").setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        for (BlockPos floor : BlockPos.betweenClosed(bogey.offset(-1, 1, -1), bogey.offset(5, 1, 1)))
            level.setBlockAndUpdate(floor, block("create:railway_casing"));
        level.setBlockAndUpdate(bogey.offset(2, 2, 0), block("create:controls").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        level.setBlockAndUpdate(bogey.offset(3, 2, 0), block("create:blaze_burner").setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING));
        level.setBlockAndUpdate(bogey.offset(1, 2, 0), block("create:white_seat"));
        level.setBlockAndUpdate(bogey.offset(0, 2, 1), block("create:red_seat"));
        level.setBlockAndUpdate(bogey.offset(4, 2, 0), Blocks.BARREL.defaultBlockState());
        ((Container) level.getBlockEntity(bogey.offset(4, 2, 0))).setItem(0, new ItemStack(Items.DIAMOND, 7));
        level.addFreshEntity(new SuperGlueEntity(level, SuperGlueEntity.span(bogey.offset(-1, 0, -1), bogey.offset(5, 2, 1))));
    }

    private static boolean go(MinecraftServer server, ResourceKey<Level> dimension, BlockPos start) {
        for (TrackGraph graph : Create.RAILWAYS.trackNetworks.values())
            for (GlobalStation station : graph.getPoints(EdgePointType.STATION))
                if (station.getBlockEntityDimension() == dimension && start.north(3).equals(station.getBlockEntityPos())) {
                    Crossing way = Crossing.to(server, train(), graph, station);
                    if (way != null) {
                        foretold = way.stands();
                        way.go(server);
                    }
                    return way != null;
                }
        throw new AssertionError("no station at " + start);
    }

    /** How far the furthest corner of a wagon is from where it was said to be before the train went. */
    private static double offForetold() {
        double most = foretold.size() == train().carriages.size() ? 0 : Double.MAX_VALUE;
        for (int i = 0; i < foretold.size(); i++) {
            WagonPlace real = WagonPlace.of(train().carriages.get(i).anyAvailableEntity(), 1), said = foretold.get(i);
            AABB box = real.box();
            most = Math.max(most, real.place(box.minX, box.minY, box.minZ).distanceTo(said.place(box.minX, box.minY, box.minZ)));
            most = Math.max(most, real.place(box.maxX, box.maxY, box.maxZ).distanceTo(said.place(box.maxX, box.maxY, box.maxZ)));
        }
        return most;
    }

    /** Whether the wagon stands there with everything that was put in it. */
    private static boolean aboard(MinecraftServer server, ResourceKey<Level> dimension, BlockPos start) {
        CarriageContraptionEntity wagon = wagon(server);
        ServerPlayer player = player(server);
        return wagon != null && wagon.level().dimension() == dimension && wagon.position().distanceTo(Vec3.atCenterOf(start)) < 6 && player.getVehicle() == wagon
            && wagon.getPassengers().stream().filter(rider -> rider.getType() == EntityTypes.PIG).count() == 1 && diamonds() == 14
            && Math.abs(train().carriages.getLast().anyAvailableEntity().position().distanceTo(wagon.position()) - 8) < 0.1
            && server.getLevel(dimension).getEntitiesOfClass(AbstractContraptionEntity.class, new AABB(start).inflate(30)).size() == 2;
    }

    private String told(MinecraftServer server) {
        CarriageContraptionEntity wagon = wagon(server);
        ServerPlayer player = player(server);
        return "wagon " + (wagon == null ? "none" : wagon.level().dimension().identifier() + " " + wagon.position() + " with " + wagon.getPassengers())
            + ", player in " + player.level().dimension().identifier() + " at " + player.position() + ", diamonds " + diamonds();
    }

    private static int diamonds() {
        int count = 0;
        for (Carriage carriage : train().carriages) {
            Container cargo = carriage.storage.getAllItems();
            for (int slot = 0; cargo != null && slot < cargo.getContainerSize(); slot++)
                count += cargo.getItem(slot).is(Items.DIAMOND) ? cargo.getItem(slot).getCount() : 0;
        }
        return count;
    }

    private static Train train() {
        return Create.RAILWAYS.trains.values().iterator().next();
    }

    private static CarriageContraptionEntity wagon(MinecraftServer server) {
        Carriage first = train().carriages.getFirst();
        return first.anyAvailableEntity();
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)).defaultBlockState();
    }

    private void check(boolean ok, String what) {
        System.out.println("[unstable station] " + (ok ? " ok: " : "FAILED: ") + what);
        if (!ok)
            failures.add(what);
    }
}
