package io.github.soryyyn.elsewhere.gametest;

import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Collar;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.Seed;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.ObjIntConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Not a test: films each pressure machine on its own, a picture a tick: film_NAME_000 and so on. Runs only with
 * {@code -Pfilms=all}, or {@code -Pfilms=engine,line} for some.
 */
public class PressureFilmsClientGameTest implements FabricClientGameTest {
    private static final String WANTED = System.getProperty("create_elsewhere.films", "");
    /** Far enough apart that no machine is in another one's film. */
    private static final int APART = 14;
    private static final BlockPos ENGINE = station(0), BASIN = station(1), BURNER = station(2), PUMP = station(3), ICING = station(4);
    private static final BlockPos LUNG = station(5), TANK = station(6), CHAMBER = station(7), CHARGE = station(10);
    private static final BlockPos RIG = new BlockPos(520, 14, 0), VALVE = new BlockPos(560, -490, 0), COLLAR = new BlockPos(600, -40, 0);
    private static final int[] SPEEDS = {32, 64, 128, 256};
    private static final int EACH_SPEED = 80, FILLS = 100;

    private static BlockPos station(int number) {
        return new BlockPos(APART * number, -59, 0);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (WANTED.isEmpty() || TestFilter.skip(getClass()))
            return;
        Map<String, BiConsumer<ClientGameTestContext, TestServerContext>> films = new LinkedHashMap<>();
        films.put("engine", PressureFilmsClientGameTest::engine);
        films.put("decompressor", PressureFilmsClientGameTest::decompressor);
        films.put("condenser", PressureFilmsClientGameTest::condenser);
        films.put("pump", PressureFilmsClientGameTest::pump);
        films.put("line", PressureFilmsClientGameTest::line);
        films.put("lung", PressureFilmsClientGameTest::lung);
        films.put("receiver", PressureFilmsClientGameTest::receiver);
        films.put("chamber", PressureFilmsClientGameTest::chamber);
        films.put("charge", PressureFilmsClientGameTest::charge);
        films.put("rig", PressureFilmsClientGameTest::rig);
        films.put("valve", PressureFilmsClientGameTest::valve);
        films.put("collar", PressureFilmsClientGameTest::collar);
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamemode spectator @a", "time set noon", "gamerule advance_time false", "gamerule spawn_mobs false"))
                server.runCommand(command);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                for (BlockPos floor : BlockPos.betweenClosed(ENGINE.offset(-8, -1, -8), CHAMBER.offset(8, -1, 8)))
                    level.setBlock(floor, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            });
            context.waitTicks(20);
            context.runOnClient(mc -> {
                mc.gui.hud.toggle();
                mc.gui.hud.getChat().clearMessages(true);
            });
            List<String> wanted = List.of(WANTED.split(","));
            films.forEach((name, film) -> {
                if (WANTED.equals("all") || wanted.contains(name))
                    film.accept(context, server);
            });
        }
    }

    private static void engine(ClientGameTestContext context, TestServerContext server) {
        look(context, server, ENGINE, new Vec3(-0.7, 1.15, 1.75), new Vec3(0.2, 0.4, 0.5));
        server.runOnServer(s -> {
            put(s.overworld(), ENGINE.east(), PressureBlocks.VACUUM_RECEIVER);
            holder(s.overworld(), ENGINE.east()).fill(Held.BOTTOM, 80, false);
            put(s.overworld(), ENGINE, PressureBlocks.ATMOSPHERIC_ENGINE, Direction.WEST);
            s.overworld().setBlockAndUpdate(ENGINE.west(), block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS,
                Direction.Axis.X));
        });
        film(context, server, "engine", 80, (level, tick) -> {
        });
    }

    private static void decompressor(ClientGameTestContext context, TestServerContext server) {
        look(context, server, BASIN, new Vec3(-0.8, 2.1, 3.3), new Vec3(0.5, 1.5, 0.5));
        server.runOnServer(s -> {
            put(s.overworld(), BASIN, block("create:basin"));
            ((BasinBlockEntity) s.overworld().getBlockEntity(BASIN)).itemCapability.setItem(0, new ItemStack(Items.ENDER_PEARL, 9));
            put(s.overworld(), BASIN.above(2), PressureMachines.DECOMPRESSOR);
        });
        film(context, server, "decompressor", 150, (level, tick) -> holder(level, BASIN.above(2)).fill(Held.BOTTOM, 10, false));
    }

    private static void condenser(ClientGameTestContext context, TestServerContext server) {
        look(context, server, BURNER, new Vec3(-0.2, 2.8, 2.1), new Vec3(0.5, 1.35, 0.5));
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(BURNER, block("create:blaze_burner").defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL,
                HeatLevel.KINDLED));
            ((BlazeBurnerBlockEntity) s.overworld().getBlockEntity(BURNER)).isCreative = true;
            put(s.overworld(), BURNER.above(), PressureMachines.CONDENSER);
            ((CondenserBlockEntity) s.overworld().getBlockEntity(BURNER.above())).addPotion(PotionContents.createItemStack(Items.POTION,
                Potions.SLOW_FALLING));
        });
        film(context, server, "condenser", 120, (level, tick) -> {
        });
    }

    /** At 64 RPM. */
    private static void pump(ClientGameTestContext context, TestServerContext server) {
        look(context, server, PUMP, new Vec3(-0.3, 1.15, 2.2), new Vec3(0.5, 0.45, 0.5));
        server.runOnServer(s -> {
            pump(s.overworld(), PUMP, PUMP.east(3), 64);
            lines(s.overworld(), PUMP.east(), PUMP.east(2));
        });
        context.waitTicks(80);
        film(context, server, "pump", 80, (level, tick) -> {
        });
    }

    /** Its pump goes from 32 to 256 RPM while both ice over. */
    private static void line(ClientGameTestContext context, TestServerContext server) {
        look(context, server, ICING, new Vec3(0.9, 1.1, 2.7), new Vec3(1, 0.75, 0.5));
        server.runOnServer(s -> {
            pump(s.overworld(), ICING, ICING.offset(2, 3, 0), 0);
            lines(s.overworld(), ICING.east(), ICING.east(2), ICING.offset(2, 1, 0), ICING.offset(2, 2, 0));
        });
        film(context, server, "line", SPEEDS.length * EACH_SPEED + 20, (level, tick) -> {
            if (tick % EACH_SPEED == 0 && tick / EACH_SPEED < SPEEDS.length)
                motor(level, ICING).generatedSpeed.setValue(SPEEDS[tick / EACH_SPEED]);
        });
        int frost = server.computeOnServer(s -> s.overworld().getBlockState(ICING.east()).getValue(Frost.LEVEL));
        if (frost != Frost.THICKEST)
            throw new AssertionError("the line iced over by the end of its film: " + frost);
    }

    private static void lung(ClientGameTestContext context, TestServerContext server) {
        look(context, server, LUNG, new Vec3(-0.1, 1.3, 1.95), new Vec3(0.5, 0.6, 0.5));
        server.runOnServer(s -> put(s.overworld(), LUNG, PressureBlocks.VOID_LUNG));
        fills(context, server, "lung", LUNG);
    }

    private static void receiver(ClientGameTestContext context, TestServerContext server) {
        look(context, server, TANK, new Vec3(0, 1.7, 3.8), new Vec3(1, 0.95, 1));
        server.runOnServer(s -> {
            for (BlockPos part : BlockPos.betweenClosed(TANK, TANK.offset(1, 1, 1)))
                put(s.overworld(), part, PressureBlocks.VACUUM_RECEIVER);
        });
        fills(context, server, "receiver", TANK);
    }

    /** In the foot of a hill, at -7 atm, with a cow that stands too close. */
    private static void charge(ClientGameTestContext context, TestServerContext server) {
        look(context, server, CHARGE, new Vec3(-3, 6, 8), new Vec3(0.8, 0.2, -0.5));
        server.runOnServer(s -> {
            Block[] rock = {Blocks.STONE, Blocks.STONE, Blocks.STONE, Blocks.ANDESITE, Blocks.COAL_ORE, Blocks.STONE, Blocks.IRON_ORE};
            for (BlockPos pos : BlockPos.betweenClosed(CHARGE.offset(-9, 0, -10), CHARGE.offset(9, 7, -1))) {
                double height = 7.5 - pos.distToCenterSqr(CHARGE.getX() + 0.5, pos.getY() + 0.5, CHARGE.getZ() - 4.5) / 11;
                int up = pos.getY() - CHARGE.getY();
                if (up <= height)
                    s.overworld().setBlock(pos, (up + 1 > height ? Blocks.GRASS_BLOCK : up + 3 > height ? Blocks.DIRT
                        : rock[Math.floorMod(pos.hashCode() * 31 >> 4, rock.length)]).defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            put(s.overworld(), CHARGE, PressureBlocks.CHARGE);
            holder(s.overworld(), CHARGE).fill(Held.BOTTOM, 7, false);
            Cow cow = EntityTypes.COW.create(s.overworld(), EntitySpawnReason.COMMAND);
            cow.setPos(Vec3.atBottomCenterOf(CHARGE.offset(3, 0, 3)));
            s.overworld().addFreshEntity(cow);
        });
        film(context, server, "charge", 100, (level, tick) -> {
            if (tick == 15)
                level.setBlockAndUpdate(CHARGE.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        });
    }

    /** A gondola that builds a rig, from y -38 to -68, with the camera beside it. */
    private static void rig(ClientGameTestContext context, TestServerContext server) {
        for (String command : List.of("gamerule advance_weather false", "elsewhere weather clear 900"))
            server.runCommand(command);
        server.runOnServer(s -> beside(s.getLevel(Level.END), RIG.getY() - 2));
        context.waitTicks(100);
        server.runOnServer(s -> RigClientGameTest.gondola(s.getLevel(Level.END), RIG));
        context.waitTicks(20);
        server.runOnServer(s -> ((CreativeMotorBlockEntity) s.getLevel(Level.END).getBlockEntity(RIG.west())).generatedSpeed.setValue(64));
        while (server.computeOnServer(s -> hangs(s.getLevel(Level.END))) > -38)
            context.waitTicks(1);
        film(context, server, "rig", 240, (level, tick) -> {
            ServerLevel end = level.getServer().getLevel(Level.END);
            beside(end, hangs(end) + 1);
        });
    }

    /** A Foot Valve at the bottom of the void while the pump over it starts, runs and stops. */
    private static void valve(ClientGameTestContext context, TestServerContext server) {
        lit(context, server, VALVE, new Vec3(-1.1, 1.9, 3.6), new Vec3(0.5, 1.35, 0.5));
        BlockPos top = VALVE.above(6);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            RigClientGameTest.string(end, top, 6);
            end.setBlockAndUpdate(VALVE.above(2), end.getBlockState(VALVE.above(2)).setValue(VacuumLineBlock.COLLAR, Collar.UMBRITE));
            put(end, VALVE, PressureBlocks.FOOT_VALVE);
            RigClientGameTest.pump(end, top);
        });
        film(context, server, "valve", 260, (level, tick) -> {
            if (tick == 40 || tick == 200)
                ((CreativeMotorBlockEntity) level.getServer().getLevel(Level.END).getBlockEntity(top.west())).generatedSpeed.setValue(tick == 40 ? 256 : 0);
        });
    }

    /** The last seconds of a line without a collar, and beside it one that has one. */
    private static void collar(ClientGameTestContext context, TestServerContext server) {
        BlockPos middle = COLLAR.below(12);
        lit(context, server, middle, new Vec3(1.5, 0.9, 5), new Vec3(1.5, 0.5, 0.5));
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos top : List.of(COLLAR, COLLAR.east(2)))
                RigClientGameTest.string(end, top, 25);
            end.setBlockAndUpdate(middle.east(2), end.getBlockState(middle.east(2)).setValue(VacuumLineBlock.COLLAR, Collar.LITTORITE));
        });
        context.waitTicks(270);
        film(context, server, "collar", 180, (level, tick) -> {
        });
    }

    /** Looks at a place in the void, with light on it. */
    private static void lit(ClientGameTestContext context, TestServerContext server, BlockPos at, Vec3 eye, Vec3 target) {
        for (String command : List.of("gamerule advance_weather false", "elsewhere weather clear 900", "effect give @a night_vision infinite 0 true"))
            server.runCommand(command);
        look(context, server, Level.END, at, eye, target);
        context.waitTicks(80);
        server.runOnServer(s -> {
            for (BlockPos light : List.of(at.offset(-2, 1, 2), at.offset(3, 1, 2), at.offset(0, 3, 2)))
                put(s.getLevel(Level.END), light, Blocks.LIGHT);
        });
    }

    private static double hangs(ServerLevel end) {
        return RIG.getY() - ((PulleyBlockEntity) end.getBlockEntity(RIG)).offset;
    }

    private static void beside(ServerLevel end, double y) {
        end.getServer().getPlayerList().getPlayers().getFirst().teleportTo(end, RIG.getX() + 5.5, y, RIG.getZ() + 9.5, Set.of(), 158, 14, true);
    }

    /** Two high, its crystal growing 20 times as fast as it does. */
    private static void chamber(ClientGameTestContext context, TestServerContext server) {
        look(context, server, CHAMBER, new Vec3(-0.4, 1.8, 2.5), new Vec3(0.5, 1, 0.5));
        server.runOnServer(s -> {
            for (BlockPos layer : List.of(CHAMBER, CHAMBER.above()))
                s.overworld().setBlockAndUpdate(layer, Block.updateFromNeighbourShapes(PressureMachines.CRYSTALLIZATION_CHAMBER.defaultBlockState(),
                    s.overworld(), layer));
        });
        context.waitTicks(5);
        server.runOnServer(s -> {
            CrystallizationChamberBlockEntity chamber = (CrystallizationChamberBlockEntity) s.overworld().getBlockEntity(CHAMBER);
            chamber.water().fill(2 * CrystallizationChamberBlockEntity.WATER);
            chamber.add(new ItemStack(Seed.HADALITE.dust().orElseThrow(), 2));
            chamber.fill(Held.BOTTOM, holder(s.overworld(), CHAMBER).capacity(), false);
        });
        film(context, server, "chamber", 140, (level, tick) -> grow(level, Math.min(120, tick) * (CrystallizationChamberBlockEntity.CYCLE - 1) / 120));
    }

    /** Films a holder's needle from 0 to -10 atm, and a while there. */
    private static void fills(ClientGameTestContext context, TestServerContext server, String name, BlockPos at) {
        film(context, server, name, FILLS + 40, (level, tick) -> {
            PressureHolder holder = holder(level, at);
            holder.fill(Held.BOTTOM, holder.capacity() / FILLS, false);
        });
    }

    private static void grow(ServerLevel level, int progress) {
        CompoundTag saved = level.getBlockEntity(CHAMBER).saveWithFullMetadata(level.registryAccess());
        saved.putInt("Progress", progress);
        BlockEntity later = BlockEntity.loadStatic(CHAMBER, level.getBlockState(CHAMBER), saved, level.registryAccess());
        level.setBlockEntity(later);
        ((SmartBlockEntity) later).sendData();
    }

    /** Taking a picture waits a tick. */
    private static void film(ClientGameTestContext context, TestServerContext server, String name, int ticks, ObjIntConsumer<ServerLevel> each) {
        context.waitTicks(20);
        for (int i = 0; i < ticks; i++) {
            int tick = i;
            server.runOnServer(s -> each.accept(s.overworld(), tick));
            context.takeScreenshot(TestScreenshotOptions.of("film_%s_%03d".formatted(name, i)).withSize(960, 720).disableCounterPrefix());
        }
    }

    private static void look(ClientGameTestContext context, TestServerContext server, BlockPos at, Vec3 eye, Vec3 target) {
        look(context, server, Level.OVERWORLD, at, eye, target);
    }

    private static void look(ClientGameTestContext context, TestServerContext server, ResourceKey<Level> dimension, BlockPos at, Vec3 eye, Vec3 target) {
        Vec3 to = target.subtract(eye), feet = Vec3.atLowerCornerOf(at).add(eye).subtract(0, 1.62, 0);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(dimension), feet.x, feet.y, feet.z, Set.of(), yaw, pitch,
            true));
        context.waitTicks(20);
    }

    /** A pump that draws from a full receiver to the west for the holder at {@code to}, turned from a motor out of the picture. */
    private static void pump(ServerLevel level, BlockPos pump, BlockPos to, int rpm) {
        put(level, pump.west(3), PressureBlocks.VACUUM_RECEIVER);
        holder(level, pump.west(3)).fill(Held.BOTTOM, 80, false);
        put(level, to, PressureBlocks.VACUUM_RECEIVER);
        lines(level, pump.west(), pump.west(2));
        level.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
        BlockPos cog = pump.north();
        level.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        for (int i = 1; i <= 6; i++)
            level.setBlockAndUpdate(cog.east(i), block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        put(level, cog.east(7), block("create:creative_motor"), Direction.WEST);
        motor(level, pump).generatedSpeed.setValue(rpm);
    }

    private static CreativeMotorBlockEntity motor(ServerLevel level, BlockPos pump) {
        return (CreativeMotorBlockEntity) level.getBlockEntity(pump.north().east(7));
    }

    private static void lines(ServerLevel level, BlockPos... at) {
        for (BlockPos line : at)
            level.setBlockAndUpdate(line, Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), level, line));
    }

    private static PressureHolder holder(ServerLevel level, BlockPos at) {
        return PressureHolder.at(level, at);
    }

    private static void put(ServerLevel level, BlockPos at, Block block) {
        level.setBlockAndUpdate(at, block.defaultBlockState());
    }

    private static void put(ServerLevel level, BlockPos at, Block block, Direction facing) {
        level.setBlockAndUpdate(at, block.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }
}
