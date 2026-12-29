package io.github.soryyyn.elsewhere.gametest;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumGaugeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.Seed;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.MachineParts;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import io.github.soryyyn.elsewhere.unstablematter.Cloning;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.ObjIntConsumer;
import java.util.stream.Stream;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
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
    private static final BlockPos LUNG = station(5), TANK = station(6), CHAMBER = station(7);
    private static final BlockPos SNOW = station(8).above(2), CANISTERS = station(10), RACKS = station(12), REGULATOR = station(9), GAUGES = new BlockPos(860, -59, 0);
    private static final BlockPos RIG = new BlockPos(520, 14, 0), VALVE = new BlockPos(560, -490, 0), WEAK = new BlockPos(600, -40, 0), MATTER = new BlockPos(640, 60, 0);
    private static final BlockPos INDICATORS = new BlockPos(700, -59, 0), CELLS = new BlockPos(740, -59, 0), DUST = new BlockPos(780, -59, 0),
        VALVES = new BlockPos(820, -59, 0), TRACK = new BlockPos(920, -60, 0);
    private static final int[] STRENGTHS = {1, 4, 7, 10};
    private static final int FILLS = 100;

    private static BlockPos station(int number) {
        return new BlockPos(APART * number, -59, 0);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (WANTED.isEmpty() || TestFilter.skip(getClass()))
            return;
        Map<String, BiConsumer<ClientGameTestContext, TestServerContext>> films = new LinkedHashMap<>();
        films.put("engine", PressureFilmsClientGameTest::engine);
        films.put("destabilizer", PressureFilmsClientGameTest::destabilizer);
        films.put("condenser", PressureFilmsClientGameTest::condenser);
        films.put("pump", PressureFilmsClientGameTest::pump);
        films.put("line", PressureFilmsClientGameTest::line);
        films.put("lung", PressureFilmsClientGameTest::lung);
        films.put("tank", PressureFilmsClientGameTest::tank);
        films.put("chamber", PressureFilmsClientGameTest::chamber);
        films.put("canisters", PressureFilmsClientGameTest::canisters);
        films.put("racks", PressureFilmsClientGameTest::racks);
        films.put("snow", PressureFilmsClientGameTest::snow);
        films.put("regulator", PressureFilmsClientGameTest::regulator);
        films.put("gauge", PressureFilmsClientGameTest::gauge);
        films.put("rig", PressureFilmsClientGameTest::rig);
        films.put("valve", PressureFilmsClientGameTest::valve);
        films.put("shakes", PressureFilmsClientGameTest::shakes);
        films.put("matter", PressureFilmsClientGameTest::matter);
        films.put("valves", PressureFilmsClientGameTest::valves);
        films.put("indicators", PressureFilmsClientGameTest::indicators);
        films.put("cells", PressureFilmsClientGameTest::cells);
        films.put("dust", PressureFilmsClientGameTest::dust);
        films.put("train", PressureFilmsClientGameTest::train);
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamemode spectator @a", "time set noon", "gamerule advance_time false", "gamerule spawn_mobs false"))
                server.runCommand(command);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                for (BlockPos floor : BlockPos.betweenClosed(ENGINE.offset(-8, -1, -8), RACKS.offset(12, -1, 8)))
                    level.setBlock(floor, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            });
            context.waitTicks(20);
            List<String> wanted = List.of(WANTED.split(","));
            films.forEach((name, film) -> {
                if (WANTED.equals("all") || wanted.contains(name))
                    film.accept(context, server);
            });
        }
    }

    /** The particles of Unstable Matter: specks, drips and an arc under a pool, and a copy that is hurt and dies. */
    private static void matter(ClientGameTestContext context, TestServerContext server) {
        look(context, server, MATTER, new Vec3(3.7, 2.4, -0.5), new Vec3(3.8, 2.75, 2.5));
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (BlockPos at : BlockPos.betweenClosed(MATTER, MATTER.offset(6, 5, 6)))
                level.setBlock(at, (at.getY() == MATTER.getY() + 5 || at.getY() == MATTER.getY() || at.getZ() == 6 ? Blocks.END_STONE_BRICKS
                    : at.getY() == MATTER.getY() + 4 ? ElsewhereFluids.UNSTABLE_MATTER.defaultFluidState().createLegacyBlock().getBlock() : Blocks.AIR)
                    .defaultBlockState(), Block.UPDATE_CLIENTS);
            Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
            pig.setNoAi(true);
            pig.snapTo(MATTER.getX() + 5, MATTER.getY() + 1, MATTER.getZ() + 3.2, 120, 0);
            Cloning.markCopy(pig);
            level.addFreshEntity(pig);
        });
        Vec3 pool = Vec3.atLowerCornerOf(MATTER).add(0, 4.1, 0);
        film(context, server, "matter", 170, (level, tick) -> {
            if (tick % 3 == 0)
                level.sendParticles(ElsewhereParticleTypes.UNSTABLE_MATTER_RISE, pool.x + 3.5, pool.y - 0.6, pool.z + 3, 1, 1.4, 0.2, 1, 0);
            if (tick == 5 || tick == 80)
                level.sendParticles(ElsewhereParticleTypes.UNSTABLE_MATTER_DRIP, pool.x + 2.2 + tick / 100.0, pool.y, pool.z + 1.6, 0, 0, 0, 0, 0);
            if (tick == 25 || tick == 100)
                level.sendParticles(ElsewhereParticleTypes.UNSTABLE_MATTER_ARC, pool.x + 2.8, pool.y, pool.z + 2, 0, 1.5, -0.8, 0.2, 1);
            if (tick == 50 || tick == 75 || tick == 120)
                level.getEntitiesOfClass(Pig.class, new AABB(MATTER).inflate(8))
                    .forEach(pig -> pig.hurtServer(level, level.damageSources().generic(), tick == 120 ? 100 : 1));
        });
    }

    private static void valves(ClientGameTestContext context, TestServerContext server) {
        look(context, server, VALVES, new Vec3(2.9, 2.6, 3.4), new Vec3(2.9, 1.3, 0.5));
        server.runOnServer(s -> {
            floor(s.overworld(), VALVES);
            MachinePartsClientGameTest.valveLine(s.overworld(), VALVES, 3);
        });
        film(context, server, "valves", 200, (level, tick) -> {
            if (tick % 50 == 0 && tick < 150)
                MachinePartsClientGameTest.drop(level, VALVES, new ItemStack(AllItems.COPPER_SHEET));
        });
    }

    private static void indicators(ClientGameTestContext context, TestServerContext server) {
        look(context, server, INDICATORS, new Vec3(3.4, 3.4, 3.7), new Vec3(3.4, 1.2, 0.5));
        server.runOnServer(s -> {
            floor(s.overworld(), INDICATORS);
            MachinePartsClientGameTest.indicatorLine(s.overworld(), INDICATORS, 3);
        });
        film(context, server, "indicators", 240, (level, tick) -> {
            if (tick % 60 == 0 && tick < 180)
                MachinePartsClientGameTest.drop(level, INDICATORS, new ItemStack(AllItems.IRON_SHEET));
        });
    }

    private static void cells(ClientGameTestContext context, TestServerContext server) {
        look(context, server, CELLS, new Vec3(3.9, 3, 4.2), new Vec3(3.9, 1.3, 0.5));
        server.runOnServer(s -> {
            floor(s.overworld(), CELLS);
            MachinePartsClientGameTest.matterCellLine(s.overworld(), CELLS, 3);
        });
        film(context, server, "cells", 240, (level, tick) -> {
            if (tick % 60 == 0 && tick < 180)
                MachinePartsClientGameTest.drop(level, CELLS, new ItemStack(MachineParts.DRIFTSILVER_SHEET));
        });
    }

    private static void dust(ClientGameTestContext context, TestServerContext server) {
        look(context, server, DUST, new Vec3(6.4, 4.6, 6.2), new Vec3(6.2, 2.6, 0.5));
        server.runOnServer(s -> {
            floor(s.overworld(), DUST);
            for (BlockPos step : BlockPos.betweenClosed(DUST.offset(1, 0, -2), DUST.offset(9, 0, 0)))
                s.overworld().setBlock(step, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            MachinePartsClientGameTest.stabilizedMatterLine(s.overworld(), DUST);
        });
        film(context, server, "dust", 300, (level, tick) -> {
            if (tick % 15 == 0 && tick < 180)
                MachinePartsClientGameTest.drop(level, DUST.above(5), new ItemStack(Items.END_STONE));
        });
    }

    private static void floor(ServerLevel level, BlockPos at) {
        for (BlockPos floor : BlockPos.betweenClosed(at.offset(-8, -1, -8), at.offset(16, -1, 8)))
            level.setBlock(floor, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    /** One that was placed with its front to the tank, in the line of an Intake, and is turned down to 4 after three seconds. */
    private static void regulator(ClientGameTestContext context, TestServerContext server) {
        look(context, server, REGULATOR, new Vec3(0.5, 2.6, -3.2), new Vec3(0.5, 0.4, 0.5));
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            put(level, REGULATOR.east(3), PressureBlocks.CREATIVE_VACUUM_TANK);
            level.setBlockAndUpdate(REGULATOR, PressureBlocks.VACUUM_REGULATOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
            put(level, REGULATOR.west(2), block("create_elsewhere:intake"), Direction.NORTH);
            for (BlockPos line : List.of(REGULATOR.east(2), REGULATOR.east(), REGULATOR.west()))
                level.setBlockAndUpdate(line, Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), level, line));
        });
        film(context, server, "regulator", 200, (level, tick) -> {
            if (tick == 60)
                ((VacuumRegulatorBlockEntity) level.getBlockEntity(REGULATOR)).set(4);
        });
    }

    /** One before and one behind a regulator that is set to 4. The tank at the start is filled after a second and is empty four seconds later. */
    private static void gauge(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            floor(level, GAUGES);
            put(level, GAUGES, PressureBlocks.VACUUM_TANK);
            for (int east : new int[] {2, 4})
                level.setBlockAndUpdate(GAUGES.east(east), PressureBlocks.VACUUM_GAUGE.defaultBlockState().setValue(VacuumGaugeBlock.ALONG_FIRST, true));
            put(level, GAUGES.east(3), PressureBlocks.VACUUM_REGULATOR, Direction.EAST);
            ((VacuumRegulatorBlockEntity) level.getBlockEntity(GAUGES.east(3))).set(4);
            lines(level, GAUGES.east(), GAUGES.east(5));
        });
        look(context, server, GAUGES, new Vec3(2.9, 1.5, 3.6), new Vec3(3.05, 0.55, 0.5));
        film(context, server, "gauge", 160, (level, tick) -> {
            PressureHolder tank = holder(level, GAUGES);
            if (tick == 20)
                tank.fill(Held.BOTTOM, 80, false);
            if (tick > 20 && tick < 100)
                tank.drain(Held.BOTTOM, 1, false);
            if (tick == 100)
                tank.drain(Held.BOTTOM, 80, false);
        });
    }

    private static void engine(ClientGameTestContext context, TestServerContext server) {
        look(context, server, ENGINE, new Vec3(-0.7, 1.15, 1.75), new Vec3(0.2, 0.4, 0.5));
        server.runOnServer(s -> {
            put(s.overworld(), ENGINE.east(), PressureBlocks.VACUUM_TANK);
            holder(s.overworld(), ENGINE.east()).fill(Held.BOTTOM, 80, false);
            put(s.overworld(), ENGINE, PressureBlocks.ATMOSPHERIC_ENGINE, Direction.WEST);
            s.overworld().setBlockAndUpdate(ENGINE.west(), block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS,
                Direction.Axis.X));
        });
        film(context, server, "engine", 80, (level, tick) -> {
        });
    }

    private static void destabilizer(ClientGameTestContext context, TestServerContext server) {
        look(context, server, BASIN, new Vec3(-0.8, 2.1, 3.3), new Vec3(0.5, 1.5, 0.5));
        server.runOnServer(s -> {
            put(s.overworld(), BASIN, block("create:basin"));
            ((BasinBlockEntity) s.overworld().getBlockEntity(BASIN)).itemCapability.setItem(0, new ItemStack(Items.ENDER_PEARL, 9));
            put(s.overworld(), BASIN.above(2), PressureMachines.DESTABILIZER);
        });
        film(context, server, "destabilizer", 150, (level, tick) -> holder(level, BASIN.above(2)).fill(Held.BOTTOM, 10, false));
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

    /** Four lines at rest, each with a pump that stands still, behind one another: vacuum of strength 10 in front, then 7, 4 and 1. */
    private static void line(ClientGameTestContext context, TestServerContext server) {
        look(context, server, ICING, new Vec3(2.6, 5, 5), new Vec3(2.6, 0, -0.5));
        server.runOnServer(s -> {
            for (int i = 0; i < STRENGTHS.length; i++) {
                BlockPos tank = ICING.offset(0, 0, 2 * i - 4);
                put(s.overworld(), tank, PressureBlocks.VACUUM_TANK);
                holder(s.overworld(), tank).fill(STRENGTHS[i], 80, false);
                lines(s.overworld(), tank.east(), tank.east(2), tank.east(3));
                s.overworld().setBlockAndUpdate(tank.east(4), PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
            }
        });
        film(context, server, "line", 140, (level, tick) -> {
        });
        List<Integer> frosts = server.computeOnServer(s -> IntStream.range(0, STRENGTHS.length)
            .mapToObj(i -> s.overworld().getBlockState(ICING.offset(1, 0, 2 * i - 4)).getValue(Frost.LEVEL)).toList());
        if (!frosts.equals(List.of(0, 1, 2, 3)))
            throw new AssertionError("the stronger the vacuum, the thicker the frost at the end of the film: " + frosts);
    }

    private static void lung(ClientGameTestContext context, TestServerContext server) {
        look(context, server, LUNG, new Vec3(-1.35, 1.45, 1.75), new Vec3(0.5, 0.45, 0.45));
        server.runOnServer(s -> put(s.overworld(), LUNG, PressureBlocks.VOID_LUNG, Direction.NORTH));
        fills(context, server, "lung", LUNG);
    }

    private static void tank(ClientGameTestContext context, TestServerContext server) {
        look(context, server, TANK, new Vec3(0, 1.7, 3.8), new Vec3(1, 0.95, 1));
        server.runOnServer(s -> {
            for (BlockPos part : BlockPos.betweenClosed(TANK, TANK.offset(1, 1, 1)))
                put(s.overworld(), part, PressureBlocks.VACUUM_TANK);
        });
        fills(context, server, "tank", TANK);
    }

    /** Two racks run empty 30 times as fast as a Vacuum Pump at 256 RPM would. One arm brings full canisters off a belt, one takes the empty ones to the next. */
    private static void racks(ClientGameTestContext context, TestServerContext server) {
        look(context, server, RACKS, new Vec3(1.3, 2.9, -4.4), new Vec3(0.45, 1.05, 0.5));
        BlockPos from = RACKS.west(4), to = RACKS.east(4), top = RACKS.above(2);
        List<BlockPos> wall = List.of(RACKS, RACKS.above());
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            VacuumCanisterClientGameTest.rack(level, RACKS, VacuumCanisterClientGameTest.canister(14, Held.BOTTOM));
            VacuumCanisterClientGameTest.rack(level, RACKS.above(), VacuumCanisterClientGameTest.canister(40, Held.BOTTOM));
            VacuumCanisterClientGameTest.line(s, new VacuumCanisterClientGameTest.Site(top, true), false, 0, Held.BOTTOM, 256);
            lines(level, top);
            put(level, from, block("create:depot"));
            VacuumCanisterClientGameTest.belt(level, from.west(5), from.west(), 32);
            VacuumCanisterClientGameTest.belt(level, to, to.east(5), 32);
            VacuumCanisterClientGameTest.arm(level, RACKS.west(2), List.of(from), wall);
            VacuumCanisterClientGameTest.arm(level, RACKS.east(2), wall, List.of(to));
        });
        film(context, server, "racks", 420, (level, tick) -> {
            if (tick == 0 || tick == 100 || tick == 200)
                BlockEntityBehaviour.get(level, from.west(3), DirectBeltInputBehaviour.TYPE)
                    .handleInsertion(VacuumCanisterClientGameTest.canister(40, Held.BOTTOM), Direction.UP, false);
            holder(level, RACKS).drain(Held.BOTTOM, 0.35F, false);
        });
    }

    /** Two empty canisters that arms carry from a belt into a Canister Pump and on to the next belt, filled 15 times as fast as a Vacuum Pump at 256 RPM would. */
    private static void canisters(ClientGameTestContext context, TestServerContext server) {
        look(context, server, CANISTERS, new Vec3(1.2, 2.9, -4.7), new Vec3(0.4, 0.55, 0.5));
        BlockPos from = CANISTERS.west(4), to = CANISTERS.east(4);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            VacuumCanisterClientGameTest.place(level, CANISTERS);
            VacuumCanisterClientGameTest.line(s, new VacuumCanisterClientGameTest.Site(CANISTERS, true), true, 80, Held.BOTTOM, 256);
            VacuumCanisterClientGameTest.belt(level, from.west(5), from, 32);
            VacuumCanisterClientGameTest.belt(level, to, to.east(5), 32);
            VacuumCanisterClientGameTest.arm(level, CANISTERS.west(2), from, CANISTERS);
            VacuumCanisterClientGameTest.arm(level, CANISTERS.east(2), CANISTERS, to);
        });
        film(context, server, "canisters", 420, (level, tick) -> {
            if (tick == 0 || tick == 100)
                BlockEntityBehaviour.get(level, from.west(3), DirectBeltInputBehaviour.TYPE)
                    .handleInsertion(new ItemStack(PressureBlocks.VACUUM_CANISTER), Direction.UP, false);
            if (((CanisterPumpBlockEntity) level.getBlockEntity(CANISTERS)).grips())
                holder(level, CANISTERS).fill(Held.BOTTOM, 0.4F, false);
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
        lit(context, server, VALVE, new Vec3(-0.9, 1.5, 3.9), new Vec3(0.5, 0.3, 0.5));
        BlockPos top = VALVE.above(6);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            RigClientGameTest.string(end, top, 6);
            RigClientGameTest.use(s.getPlayerList().getPlayers().getFirst(), top, new ItemStack(DepthsItems.UMBRITE_CABLE));
            put(end, VALVE, PressureBlocks.FOOT_VALVE);
            RigClientGameTest.pump(end, top);
        });
        film(context, server, "valve", 260, (level, tick) -> {
            if (tick == 40 || tick == 200)
                ((CreativeMotorBlockEntity) level.getServer().getLevel(Level.END).getBlockEntity(top.west())).generatedSpeed.setValue(tick == 40 ? 256 : 0);
        });
    }

    /** The last seconds of a line without a cable, and beside it one that has one. */
    private static void shakes(ClientGameTestContext context, TestServerContext server) {
        BlockPos middle = WEAK.below(12);
        lit(context, server, middle, new Vec3(1.1, 0.8, 3), new Vec3(1.3, 0.5, 0.5));
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos top : List.of(WEAK, WEAK.east(2)))
                RigClientGameTest.string(end, top, 25);
            RigClientGameTest.use(s.getPlayerList().getPlayers().getFirst(), WEAK.east(2), new ItemStack(DepthsItems.LITTORITE_CABLE));
        });
        context.waitTicks(210);
        film(context, server, "shakes", 180, (level, tick) -> {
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

    /** Frost as thick as it gets on lines and a pump, and none on the Intake and the regulator between them. */
    private static void snow(ClientGameTestContext context, TestServerContext server) {
        look(context, server, SNOW, new Vec3(0.2, 0.5, 5.3), new Vec3(0.2, -0.2, 0.5));
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (BlockPos wall : BlockPos.betweenClosed(SNOW.offset(-9, -2, -3), SNOW.offset(9, 5, -3)))
                level.setBlock(wall, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
            pump(level, SNOW, SNOW.east(4), 256);
            put(level, SNOW.west(3), PressureBlocks.CREATIVE_VACUUM_TANK);
            put(level, SNOW.offset(-3, -1, 0), PressureMachines.INTAKE, Direction.SOUTH);
            put(level, SNOW.east(2), PressureBlocks.VACUUM_REGULATOR, Direction.EAST);
            ((VacuumRegulatorBlockEntity) level.getBlockEntity(SNOW.east(2))).set(10);
            lines(level, SNOW.west(), SNOW.west(2), SNOW.east(), SNOW.east(3));
        });
        context.waitTicks(180);
        film(context, server, "snow", 160, (level, tick) -> {
        });
        List<Integer> frosts = server.computeOnServer(s -> Stream.of(SNOW.west(2), SNOW, SNOW.east(3))
            .map(at -> s.overworld().getBlockState(at).getValue(Frost.LEVEL)).toList());
        if (!frosts.stream().allMatch(frost -> frost == Frost.THICKEST))
            throw new AssertionError("lines and pump frosted over: " + frosts);
    }

    /** Films a holder's needle from empty to full, and a while there. */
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

    /** A train with a wall of nine Intakes strips the trees beside its track. */
    private static void train(ClientGameTestContext context, TestServerContext server) {
        look(context, server, TRACK, new Vec3(20, 9, 1), new Vec3(4, 2.5, 4.5));
        Rails.lay(context, server, TRACK, 90);
        BlockPos bogey = TRACK.offset(1, 1, 0), mouth = bogey.offset(2, 1, 2);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int x = 16; x < 80; x += 6)
                tree(level, TRACK.offset(x, 0, 10));
            for (int x = 0; x <= 6; x += 6)
                level.setBlockAndUpdate(bogey.east(x), block("create:small_bogey").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            for (BlockPos at : BlockPos.betweenClosed(bogey.offset(-1, 1, -1), bogey.offset(7, 1, 1)))
                put(level, at, block("create:railway_casing"));
            for (BlockPos at : BlockPos.betweenClosed(bogey.offset(5, 2, -1), bogey.offset(7, 4, 1)))
                put(level, at, at.getY() == bogey.getY() + 4 || at.getX() != bogey.getX() + 6 && at.getZ() != 0 || at.getY() == bogey.getY() + 2
                    ? block("create:industrial_iron_block") : at.getX() == bogey.getX() + 5 || at.getX() == bogey.getX() + 6 && at.getZ() == 0 ? Blocks.AIR : block("create:framed_glass"));
            level.setBlockAndUpdate(bogey.offset(6, 2, 0), block("create:controls").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            for (BlockPos at : BlockPos.betweenClosed(bogey.offset(-1, 2, -1), bogey.offset(3, 3, 0)))
                level.setBlockAndUpdate(at, block("create:item_vault").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            for (BlockPos at : BlockPos.betweenClosed(mouth.offset(-2, 1, -1), mouth.offset(-1, 2, 0)))
                put(level, at, PressureBlocks.VACUUM_TANK);
            for (BlockPos at : BlockPos.betweenClosed(mouth, mouth.offset(2, 2, 0)))
                put(level, at, PressureMachines.INTAKE, Direction.SOUTH);
            level.addFreshEntity(new SuperGlueEntity(level, SuperGlueEntity.span(bogey.offset(-1, 0, -1), bogey.offset(7, 4, 2))));
        });
        context.waitTicks(40);
        server.runOnServer(s -> {
            holder(s.overworld(), mouth.offset(-1, 1, 0)).fill(Held.BOTTOM, 1000, false);
            String trouble = Rails.assemble(s.overworld(), TRACK);
            if (!trouble.isEmpty())
                throw new IllegalStateException(trouble);
        });
        context.waitTicks(90);
        film(context, server, "train", 240, (level, tick) -> {
            Rails.drive(0.2);
            Vec3 at = new Vec3(Rails.at() + 12.5, TRACK.getY() + 9, TRACK.getZ() + 7);
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> mc.player.snapTo(at.x, at.y, at.z, 97, 37));
        });
    }

    private static void tree(ServerLevel level, BlockPos at) {
        for (BlockPos leaf : BlockPos.betweenClosed(at.offset(-2, 2, -2), at.offset(2, 5, 2))) {
            int out = leaf.distManhattan(at.atY(leaf.getY()));
            if (leaf.getY() < at.getY() + 4 ? out < 4 : out < 2)
                level.setBlock(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.DISTANCE, 1), Block.UPDATE_CLIENTS);
        }
        for (int y = 0; y < 4; y++)
            put(level, at.above(y), Blocks.OAK_LOG);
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

    /** A pump that draws from a full tank to the west for the holder at {@code to}, turned from a motor out of the picture. */
    private static void pump(ServerLevel level, BlockPos pump, BlockPos to, int rpm) {
        put(level, pump.west(3), PressureBlocks.VACUUM_TANK);
        holder(level, pump.west(3)).fill(Held.BOTTOM, 80, false);
        put(level, to, PressureBlocks.VACUUM_TANK);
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
