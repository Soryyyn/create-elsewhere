package io.github.soryyyn.elsewhere.gametest;

import com.zurrtum.create.Create;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import com.zurrtum.create.content.trains.entity.Train;
import com.zurrtum.create.content.trains.graph.EdgePointType;
import com.zurrtum.create.content.trains.graph.TrackGraph;
import com.zurrtum.create.content.trains.station.GlobalStation;
import com.zurrtum.create.content.trains.station.StationBlockEntity;
import com.zurrtum.create.content.trains.track.TrackBlock;
import com.zurrtum.create.content.trains.track.TrackShape;
import io.github.soryyyn.elsewhere.depths.pressure.station.Crossing;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An Unstable Station sends a whole train to another one, in any dimension, with the player, the animals and the cargo in it. */
public class UnstableStationClientGameTest implements FabricClientGameTest {
    private static final BlockPos HOME = new BlockPos(0, -60, 0), FAR = new BlockPos(1200, -60, 0), END = new BlockPos(1200, 90, 1200), SHORT = new BlockPos(1200, 90, 1230);
    private static final int LENGTH = 40;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamerule random_tick_speed 0", "gamemode creative @a"))
                server.runCommand(command);
            crossing(context, server);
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

    private static void lay(ClientGameTestContext context, TestServerContext server, ResourceKey<Level> dimension, BlockPos start, int length) {
        String in = "execute in " + dimension.identifier() + " run ";
        server.runCommand(in + "forceload add %d %d %d %d".formatted(start.getX() - 8, start.getZ() - 8, start.getX() + LENGTH + 8, start.getZ() + 8));
        context.waitTicks(60);
        server.runOnServer(s -> {
            ServerLevel level = s.getLevel(dimension);
            for (BlockPos floor : BlockPos.betweenClosed(start.offset(-4, -1, -5), start.offset(length, -1, 5)))
                level.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
            for (int x = length == LENGTH ? -4 : 0; x <= length; x++)
                level.setBlockAndUpdate(start.east(x), block("create:track").setValue(TrackBlock.SHAPE, TrackShape.XO));
        });
        context.waitTicks(20);
        server.runCommand(in + "setblock %d %d %d create:track_station{TargetTrack:[I;0,0,3],TargetDirection:1b}".formatted(start.getX(), start.getY(), start.getZ() - 3));
        context.waitTicks(20);
    }

    /** A wagon on two bogeys, the first one there, with controls, two seats and a barrel with diamonds. */
    private static void wagon(ServerLevel level, BlockPos bogey) {
        for (int x = 0; x <= 4; x += 4)
            level.setBlockAndUpdate(bogey.east(x), block("create:small_bogey").setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        for (BlockPos floor : BlockPos.betweenClosed(bogey.offset(-1, 1, -1), bogey.offset(5, 1, 1)))
            level.setBlockAndUpdate(floor, block("create:railway_casing"));
        level.setBlockAndUpdate(bogey.offset(2, 2, 0), block("create:controls").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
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
                    if (way != null)
                        way.go(server);
                    return way != null;
                }
        throw new AssertionError("no station at " + start);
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
