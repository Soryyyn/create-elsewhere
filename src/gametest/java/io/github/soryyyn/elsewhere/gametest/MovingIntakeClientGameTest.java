package io.github.soryyyn.elsewhere.gametest;

import com.zurrtum.create.client.content.contraptions.render.ClientContraption;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.ControlledContraptionEntity;
import com.zurrtum.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.zurrtum.create.content.contraptions.gantry.GantryCarriageBlock;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.intake.IntakeFlaps;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterRackBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An Intake on a contraption or a train draws in what it is moved past, however fast, with the vacuum of what touches it there. What it
 * swallows goes into what the contraption carries things in, or falls out behind it. Set down again, nothing it held is gone.
 */
public class MovingIntakeClientGameTest implements FabricClientGameTest {
    private static final int GROUND = -60;
    private static final BlockPos LIFT = new BlockPos(0, GROUND + 9, 0), SLOW = new BlockPos(0, GROUND, 30), FAST = new BlockPos(0, GROUND, 60),
        BARE = new BlockPos(0, GROUND, 90), WHEEL = new BlockPos(0, GROUND, 120), SIDE = new BlockPos(0, GROUND + 4, 150), STILL = new BlockPos(0, GROUND, 180),
        SOURCES = new BlockPos(0, GROUND, 210), TRAIN = new BlockPos(0, GROUND, 280);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamerule random_tick_speed 0", "gamemode spectator @a"))
                server.runCommand(command);
            lift(context, server);
            gantry(context, server, SLOW, 32);
            gantry(context, server, FAST, 256);
            bare(context, server);
            wheel(context, server);
            side(context, server);
            still(context, server);
            sources(context, server);
            train(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Moving Intake test failed: " + failures);
    }

    /** Down a shaft on a rope, over things that lie at its foot, then set down there. */
    private void lift(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos barrel = LIFT.below(), intake = LIFT.below(2), tank = intake.east(), motor = LIFT.east();
        go(context, server, LIFT.offset(0, -4, 9), 180, 25);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(intake, intake(Direction.DOWN));
            tank(level, tank, 3, 80);
            glue(level, barrel, tank);
            level.setBlockAndUpdate(LIFT, block("create:rope_pulley").setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            motor(level, motor, Direction.WEST);
            for (int i = 0; i < 5; i++)
                drop(level, new Vec3(0.3 + 0.1 * i, GROUND, 0.5), new ItemStack(Items.DIAMOND));
            drop(level, new Vec3(0.5, GROUND, 3.5), new ItemStack(Items.EMERALD));
        });
        context.waitTicks(30);
        double before = server.computeOnServer(s -> PressureHolder.at(s.overworld(), tank).held().amount() + ((IntakeBlockEntity) s.overworld().getBlockEntity(intake)).held().amount());

        // Act
        turn(server, motor, -64);
        context.waitTicks(20);
        int open = context.computeOnClient(mc -> flaps(mc.level, new AABB(intake).inflate(3, 12, 3)));
        context.takeScreenshot(TestScreenshotOptions.of("moving_intake_lift").withSize(1280, 720).disableCounterPrefix());
        context.waitTicks(100);

        // Assert
        BlockPos down = new BlockPos(0, GROUND, 0);
        String stands = server.computeOnServer(s -> s.overworld().getBlockState(down).toString());
        int in = count(server.computeOnServer(s -> inside(s.overworld(), down.above())), Items.DIAMOND);
        double after = server.computeOnServer(s -> s.overworld().getBlockEntity(down) instanceof IntakeBlockEntity mouth
            ? mouth.held().amount() + PressureHolder.at(s.overworld(), down.east()).held().amount() : -1.0);
        int set = context.computeOnClient(mc -> mc.level.getBlockEntity(down) instanceof IntakeBlockEntity mouth
            ? ((IntakeFlaps) mouth.getBehaviour(AnimationBehaviour.TYPE)).step() : -1);
        check(open == 3, "on the rope its flaps stand open at 3: " + open);
        check(stands.contains("intake"), "it is set down at the foot: " + stands);
        check(in == 5, "all it was lowered over is in the barrel: " + in);
        check(lying(server, new AABB(LIFT).inflate(5, 12, 5), Items.EMERALD) == 1, "what lies beside its way stays");
        check(after < before - 0.001 && after > before - 5, "that took a little vacuum, the rest is still there: " + before + " to " + after);
        check(set == 3, "set down it is still open: " + set);
    }

    /** Along a gantry shaft, past things and leaves that lie to its side, with sand behind the leaves. */
    private void gantry(ClientGameTestContext context, TestServerContext server, BlockPos at, int speed) {
        // Arrange
        go(context, server, at.offset(8, 5, 12), 180, 30);
        server.runOnServer(s -> {
            rig(s.overworld(), at, 16);
            s.overworld().setBlockAndUpdate(at.offset(2, 1, -1), Blocks.BARREL.defaultBlockState());
            tank(s.overworld(), at.offset(2, 0, 0), 10, 80);
            glue(s.overworld(), at.offset(2, 0, -1), at.offset(2, 2, 0));
            for (int i = 0; i < 5; i++)
                drop(s.overworld(), new Vec3(at.getX() + 4.5 + 2 * i, at.getY() + 1, at.getZ() + 2.5 + i % 3), new ItemStack(Items.DIAMOND));
            for (int i = 0; i < 4; i++) {
                s.overworld().setBlockAndUpdate(at.offset(5 + 2 * i, 1, 3), Blocks.OAK_LEAVES.defaultBlockState());
                s.overworld().setBlockAndUpdate(at.offset(5 + 2 * i, 1, 4), Blocks.SAND.defaultBlockState());
            }
        });
        context.waitTicks(40);

        // Act
        run(server, at, speed);
        context.waitTicks(12 * 512 / speed / 2);
        context.takeScreenshot(TestScreenshotOptions.of("moving_intake_gantry_" + speed).withSize(1280, 720).disableCounterPrefix());
        context.waitTicks(12 * 512 / speed / 2 + 60);

        // Assert
        AABB place = new AABB(at).inflate(20, 8, 12);
        List<ItemStack> carried = server.computeOnServer(s -> carried(s.overworld(), place));
        long leaves = standing(server, at, Blocks.OAK_LEAVES), sand = standing(server, at, Blocks.SAND);
        int stands = server.computeOnServer(s -> BlockPos.betweenClosedStream(at.offset(0, 1, 0), at.offset(20, 1, 0))
            .filter(pos -> s.overworld().getBlockState(pos).is(PressureMachines.INTAKE)).mapToInt(pos -> pos.getX() - at.getX()).findFirst().orElse(-1));
        check(stands == 15, "at %d RPM it was set down at the end of the shaft: %d".formatted(speed, stands));
        check(count(carried, Items.DIAMOND) == 5, "at %d RPM it took all it went past: %d of 5".formatted(speed, count(carried, Items.DIAMOND)));
        check(leaves < 3 && sand == 4, "at %d RPM it tears leaves loose, but no sand: %d of 4 and %d of 4 left".formatted(speed, leaves, sand));
    }

    /** How many of a block there are along the gantry shaft. */
    private static long standing(TestServerContext server, BlockPos at, Block block) {
        return server.computeOnServer(s -> BlockPos.betweenClosedStream(at.offset(0, 0, 1), at.offset(18, 3, 8)).filter(pos -> s.overworld().getBlockState(pos).is(block)).count());
    }

    /** With nothing to put things in, they come out at its back. */
    private void bare(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        go(context, server, BARE.offset(8, 5, 12), 180, 30);
        server.runOnServer(s -> {
            rig(s.overworld(), BARE, 16);
            tank(s.overworld(), BARE.offset(2, 0, 0), 5, 80);
            glue(s.overworld(), BARE.offset(2, 0, 0), BARE.offset(2, 2, 0));
            for (int i = 0; i < 5; i++)
                drop(s.overworld(), new Vec3(BARE.getX() + 4.5 + 2 * i, GROUND + 1, BARE.getZ() + 2.5), new ItemStack(Items.DIAMOND));
        });
        context.waitTicks(30);

        // Act
        run(server, BARE, 64);
        context.waitTicks(160);

        // Assert
        int behind = lying(server, new AABB(BARE.offset(0, 0, -8)).expandTowards(20, 6, 7), Items.DIAMOND);
        int before = lying(server, new AABB(BARE.offset(0, 0, 1)).expandTowards(20, 6, 8), Items.DIAMOND);
        check(behind == 5 && before == 0, "without a chest all of it lies behind: %d behind, %d before".formatted(behind, before));
    }

    /** Round on a bearing: it draws along the axis it looks along most. */
    private void wheel(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos hub = WHEEL.above(), intake = hub.east(), motor = WHEEL.below();
        go(context, server, WHEEL.offset(0, 9, 9), 180, 50);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (BlockPos pos : BlockPos.betweenClosed(WHEEL.offset(-7, 0, -7), WHEEL.offset(7, 0, 7)))
                level.setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
            motor(level, motor, Direction.UP);
            level.setBlockAndUpdate(WHEEL, block("create:mechanical_bearing").setValue(BlockStateProperties.FACING, Direction.UP));
            level.setBlockAndUpdate(hub, Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(intake, intake(Direction.EAST));
            tank(level, intake.above(), 6, 80);
            glue(level, hub, intake.above());
            for (Direction side : List.of(Direction.NORTH, Direction.WEST, Direction.SOUTH))
                drop(level, Vec3.atBottomCenterOf(hub.relative(side, 5)), new ItemStack(Items.DIAMOND));
        });
        context.waitTicks(30);

        // Act
        turn(server, motor, 8);
        context.waitTicks(2);
        server.runOnServer(s -> ((MechanicalBearingBlockEntity) s.overworld().getBlockEntity(WHEEL)).assemble());
        context.waitTicks(220);

        // Assert
        AABB place = new AABB(WHEEL).inflate(8);
        int in = count(server.computeOnServer(s -> carried(s.overworld(), place)), Items.DIAMOND);
        check(in == 3, "once round it took what lies on the other three sides: " + in);
    }

    /** Turned on its side and set down: the tank it drew from is single blocks then, and holds what was left. */
    private void side(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos intake = SIDE.east();
        go(context, server, SIDE.offset(3, 2, 8), 180, 20);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            level.setBlockAndUpdate(SIDE, block("create:mechanical_bearing").setValue(BlockStateProperties.FACING, Direction.EAST));
            motor(level, SIDE.west(), Direction.EAST);
            level.setBlockAndUpdate(intake.above(), PressureBlocks.VACUUM_TANK.defaultBlockState());
            level.setBlockAndUpdate(intake.above(2), PressureBlocks.VACUUM_TANK.defaultBlockState());
            level.setBlockAndUpdate(intake, intake(Direction.EAST).setValue(IntakeBlock.POWERED, false));
        });
        context.waitTicks(5);
        server.runOnServer(s -> {
            fill(PressureHolder.at(s.overworld(), intake.above()), 6, 100);
            ((IntakeBlockEntity) s.overworld().getBlockEntity(intake)).held().clear();
            glue(s.overworld(), intake, intake.above(2));
            ((CreativeMotorBlockEntity) s.overworld().getBlockEntity(SIDE.west())).generatedSpeed.setValue(1);
            ((MechanicalBearingBlockEntity) s.overworld().getBlockEntity(SIDE)).assemble();
        });
        context.waitTicks(90);

        // Act
        double[] held = server.computeOnServer(s -> {
            MechanicalBearingBlockEntity bearing = (MechanicalBearingBlockEntity) s.overworld().getBlockEntity(SIDE);
            ControlledContraptionEntity turning = bearing.getMovedContraption();
            double aboard = turning == null ? -1 : saved(turning, BlockPos.ZERO);
            if (turning != null) {
                turning.setAngle(90);
                bearing.disassemble();
            }
            return new double[] {aboard, 0};
        });
        context.waitTicks(10);

        // Assert
        double[] now = server.computeOnServer(s -> {
            double tanks = 0, blocks = 0;
            for (BlockPos pos : BlockPos.betweenClosed(SIDE.offset(0, -4, -4), SIDE.offset(3, 4, 4)))
                if (s.overworld().getBlockState(pos).is(PressureBlocks.VACUUM_TANK)) {
                    tanks += PressureHolder.at(s.overworld(), pos.immutable()).held().amount();
                    blocks++;
                }
            return new double[] {tanks, blocks, s.overworld().getBlockEntity(intake) instanceof IntakeBlockEntity mouth ? mouth.held().amount() : -1};
        });
        check(Math.abs(held[0] - 2.5) < 0.01, "aboard it filled itself from the tank: " + held[0]);
        check(now[1] == 2 && Math.abs(now[0] + now[2] - 100) < 0.1, "set down on its side nothing was gained or lost: " + Arrays.toString(now));
    }

    /** Hardly moving: a full barrel, the Contraption Controls, and a player. */
    private void still(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        AABB place = new AABB(STILL).inflate(20, 8, 12);
        go(context, server, STILL.offset(8, 5, 12), 150, 30);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            rig(level, STILL, 8);
            BlockPos barrel = STILL.offset(2, 1, -1);
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            for (int i = 0; i < 27; i++)
                ((Container) level.getBlockEntity(barrel)).setItem(i, new ItemStack(Items.DIRT, 64));
            tank(level, STILL.offset(2, 0, 0), 10, 80);
            glue(level, STILL.offset(2, 0, -1), STILL.offset(2, 2, 0));
        });
        context.waitTicks(20);
        run(server, STILL, 1);
        context.waitTicks(40);

        // Act
        server.runOnServer(s -> drop(s.overworld(), new Vec3(STILL.getX() + 2.5, GROUND + 1, STILL.getZ() + 4.5), new ItemStack(Items.DIAMOND)));
        context.waitTicks(60);
        int waits = lying(server, place, Items.DIAMOND);
        server.runOnServer(s -> riding(s.overworld(), place).getFirst().getContraption().getStorage().getAllItems().setItem(0, ItemStack.EMPTY));
        context.waitTicks(60);
        int in = count(server.computeOnServer(s -> carried(s.overworld(), place)), Items.DIAMOND);

        // Assert
        check(waits == 1, "with a full barrel it stays outside: " + waits);
        check(in == 1, "once there is room it goes in: " + in);

        // Act
        server.runOnServer(s -> riding(s.overworld(), place).getFirst().getContraption().getStorage().getAllItems().setItem(1, ItemStack.EMPTY));
        int[] open = new int[2];
        for (int i = 0; i < 2; i++) {
            boolean runs = i == 1;
            server.runOnServer(s -> riding(s.overworld(), place).getFirst().getContraption().setActorsActive(new ItemStack(PressureMachines.INTAKE), runs));
            context.runOnClient(mc -> riding(mc.level, place).getFirst().getContraption().setActorsActive(new ItemStack(PressureMachines.INTAKE), runs));
            if (!runs)
                server.runOnServer(s -> drop(s.overworld(), new Vec3(STILL.getX() + 2.5, GROUND + 1, STILL.getZ() + 4.5), new ItemStack(Items.EMERALD)));
            context.waitTicks(50);
            open[i] = context.computeOnClient(mc -> flaps(mc.level, place));
            int went = count(server.computeOnServer(s -> carried(s.overworld(), place)), Items.EMERALD);
            // Assert
            check(went == i, "switched " + (runs ? "on it takes it: " : "off it leaves it: ") + went);
        }
        check(open[0] == 0 && open[1] == 10, "and its flaps show that: " + open[0] + ", " + open[1]);

        // Act
        server.runCommand("gamemode survival @a");
        double before = server.computeOnServer(s -> riding(s.overworld(), place).getFirst().toGlobalVector(Vec3.atCenterOf(mouth(riding(s.overworld(), place).getFirst()).pos()), 1).x);
        look(server, before, GROUND + 1, STILL.getZ() + 6.5, 180, 10);
        context.waitTicks(100);
        context.takeScreenshot(TestScreenshotOptions.of("moving_intake_player").withSize(1280, 720).disableCounterPrefix());
        double off = context.computeOnClient(mc -> mc.player.getZ()) - STILL.getZ();
        server.runCommand("gamemode spectator @a");

        // Assert
        check(off < 1.7, "it draws a player up to its bars: " + off);
    }

    /** All that can feed it aboard: a lung, a canister, a canister in a rack, a tank without end. */
    private void sources(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        List<BlockState> kinds = List.of(PressureBlocks.VOID_LUNG.defaultBlockState().setValue(VoidLungBlock.FACING, Direction.UP),
            PressureBlocks.VACUUM_CANISTER.defaultBlockState(), PressureBlocks.CANISTER_RACK.defaultBlockState(), PressureBlocks.CREATIVE_VACUUM_TANK.defaultBlockState());
        go(context, server, SOURCES.offset(4, 8, 40), 180, 40);
        server.runOnServer(s -> {
            for (int i = 0; i < kinds.size(); i++) {
                ServerLevel level = s.overworld();
                BlockPos at = SOURCES.south(10 * i), source = at.offset(2, 0, 0);
                rig(level, at, 8);
                level.setBlockAndUpdate(source, kinds.get(i));
                if (level.getBlockEntity(source) instanceof CanisterRackBlockEntity rack)
                    rack.seat().setItem(0, Vacuums.item(PressureBlocks.VACUUM_CANISTER, 7, 20));
                else if (i < 2)
                    fill(PressureHolder.at(level, source), 7, 20);
                glue(level, source, at.offset(2, 2, 0));
                ((IntakeBlockEntity) level.getBlockEntity(at.offset(2, 1, 0))).held().clear();
            }
        });
        for (int i = 0; i < kinds.size(); i++)
            run(server, SOURCES.south(10 * i), 1);

        // Act
        context.waitTicks(90);

        // Assert
        for (int i = 0; i < kinds.size(); i++) {
            AABB place = new AABB(SOURCES.south(10 * i)).inflate(9, 5, 1);
            String kind = kinds.get(i).getBlock().getName().getString();
            String held = server.computeOnServer(s -> riding(s.overworld(), place).stream().map(entity -> {
                StructureBlockInfo intake = mouth(entity);
                Held holds = new Held();
                holds.read(intake.nbt(), "Pressure", 1000);
                return holds.strength() + "/%.1f".formatted(holds.amount());
            }).toList().toString());
            check(held.equals(i == 3 ? "[10/2.5]" : "[7/2.5]"), kind + " feeds it: " + held);
        }
    }

    /** Past things beside the track, at a walk, at half and at full speed. */
    private void train(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        int length = 110;
        go(context, server, TRAIN.offset(12, 9, 16), 180, 30);
        server.runCommand("forceload add %d %d %d %d".formatted(TRAIN.getX() - 8, TRAIN.getZ() - 4, TRAIN.getX() + length + 8, TRAIN.getZ() + 8));
        Rails.lay(context, server, TRAIN, length);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (BlockPos floor : BlockPos.betweenClosed(TRAIN.offset(0, 1, 3), TRAIN.offset(length, 1, 7)))
                level.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
            BlockPos bogey = TRAIN.offset(1, 1, 0);
            level.setBlockAndUpdate(bogey, block("create:small_bogey").setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            for (int x = -1; x <= 1; x++)
                level.setBlockAndUpdate(bogey.offset(x, 1, 0), block("create:railway_casing"));
            level.setBlockAndUpdate(bogey.offset(0, 2, 0), block("create:controls").setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            level.setBlockAndUpdate(bogey.offset(-1, 2, 0), Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(bogey.offset(0, 1, 1), intake(Direction.SOUTH));
            tank(level, bogey.offset(-1, 1, 1), 10, 80);
            glue(level, bogey.west(), bogey.offset(1, 2, 1));
            for (int i = 0; i < 9; i++)
                drop(level, new Vec3(TRAIN.getX() + 10.5 + i * 11, GROUND + 2, TRAIN.getZ() + 3.5 + i % 3), new ItemStack(Items.DIAMOND));
        });
        context.waitTicks(20);

        // Act
        String trouble = server.computeOnServer(s -> Rails.assemble(s.overworld(), TRAIN));
        check(trouble.isEmpty(), "a train is made of it: " + trouble);
        context.waitTicks(20);
        double[] speeds = {0.2, 0.7, 1.4};
        for (int tick = 0; tick < 400 && server.computeOnServer(s -> Rails.at()) < TRAIN.getX() + 98; tick++) {
            server.runOnServer(s -> Rails.drive(speeds[Mth.clamp((int) (Rails.at() - TRAIN.getX() - 3) / 33, 0, 2)]));
            if (tick == 60)
                context.takeScreenshot(TestScreenshotOptions.of("moving_intake_train").withSize(1280, 720).disableCounterPrefix());
            context.waitTicks(1);
        }
        context.waitTicks(20);

        // Assert
        AABB place = new AABB(TRAIN).expandTowards(length, 8, 9).inflate(6);
        int in = count(server.computeOnServer(s -> carried(s.overworld(), place)), Items.DIAMOND);
        String left = IntStream.range(0, 3).mapToObj(i -> speeds[i] + ": "
            + lying(server, new AABB(TRAIN.offset(5 + 33 * i, 1, -2)).expandTowards(32, 5, 11), Items.DIAMOND)).toList().toString();
        check(in == 9, "the train took all 9 it went past: %d, left at each speed %s".formatted(in, left));
    }

    /** A gantry shaft with a carriage under it, and under that an Intake that looks south over a floor as high as it is. */
    private static void rig(ServerLevel level, BlockPos at, int length) {
        for (int x = 0; x < length; x++) {
            level.setBlockAndUpdate(at.offset(x, 3, 0), Block.updateFromNeighbourShapes(block("create:gantry_shaft").setValue(BlockStateProperties.FACING, Direction.EAST), level, at.offset(x, 3, 0)));
            for (int z = 1; z < 8; z++)
                level.setBlockAndUpdate(at.offset(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState());
        }
        motor(level, at.offset(-1, 3, 0), Direction.EAST);
        BlockState carriage = block("create:gantry_carriage").setValue(BlockStateProperties.FACING, Direction.DOWN);
        if (GantryCarriageBlock.getValidGantryShaftAxis(carriage) != Direction.Axis.X)
            carriage = carriage.cycle(GantryCarriageBlock.AXIS_ALONG_FIRST_COORDINATE);
        level.setBlockAndUpdate(at.offset(2, 2, 0), carriage);
        level.setBlockAndUpdate(at.offset(2, 1, 0), intake(Direction.SOUTH));
    }

    private static BlockState intake(Direction facing) {
        return PressureMachines.INTAKE.defaultBlockState().setValue(IntakeBlock.FACING, facing);
    }

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)).defaultBlockState();
    }

    private static void motor(ServerLevel level, BlockPos at, Direction facing) {
        level.setBlockAndUpdate(at, block("create:creative_motor").setValue(BlockStateProperties.FACING, facing));
        ((CreativeMotorBlockEntity) level.getBlockEntity(at)).generatedSpeed.setValue(0);
    }

    private static void turn(TestServerContext server, BlockPos motor, int speed) {
        server.runOnServer(s -> ((CreativeMotorBlockEntity) s.overworld().getBlockEntity(motor)).generatedSpeed.setValue(speed));
    }

    /** Sends the rig there east. */
    private static void run(TestServerContext server, BlockPos rig, int speed) {
        turn(server, rig.offset(-1, 3, 0), -speed);
    }

    private static void tank(ServerLevel level, BlockPos at, int strength, double amount) {
        level.setBlockAndUpdate(at, PressureBlocks.VACUUM_TANK.defaultBlockState());
        fill(PressureHolder.at(level, at), strength, amount);
    }

    private static void fill(PressureHolder holder, int strength, double amount) {
        PressureHolder vessel = holder.vessel();
        vessel.held().clear();
        vessel.fill(strength, (float) amount, false);
    }

    private static void glue(ServerLevel level, BlockPos from, BlockPos to) {
        level.addFreshEntity(new SuperGlueEntity(level, SuperGlueEntity.span(from, to)));
    }

    private static void drop(ServerLevel level, Vec3 at, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack, 0, 0, 0);
        item.setNeverPickUp();
        level.addFreshEntity(item);
    }

    private static List<AbstractContraptionEntity> riding(Level level, AABB where) {
        return level.getEntitiesOfClass(AbstractContraptionEntity.class, where, entity -> entity.isAlive() && entity.getContraption() != null);
    }

    private static StructureBlockInfo mouth(AbstractContraptionEntity entity) {
        return entity.getContraption().getBlocks().values().stream().filter(block -> block.state().is(PressureMachines.INTAKE)).findFirst().orElseThrow();
    }

    private static double saved(AbstractContraptionEntity entity, BlockPos pos) {
        CompoundTag tag = entity.getContraption().getBlocks().get(pos).nbt();
        Held held = new Held();
        held.read(tag, "Pressure", 1000);
        return held.amount();
    }

    /** How far open the flaps of the Intake there are on the client, -1 without one. */
    private static int flaps(Level level, AABB where) {
        return riding(level, where).stream().findFirst().map(entity -> ClientContraption.getBlockEntityClientSide(entity.getContraption(), mouth(entity).pos())
            instanceof IntakeBlockEntity block ? ((IntakeFlaps) block.getBehaviour(AnimationBehaviour.TYPE)).step() : -2).orElse(-1);
    }

    /** In what a contraption there carries, or has been set down with. */
    private static List<ItemStack> carried(ServerLevel level, AABB where) {
        List<ItemStack> all = new ArrayList<>();
        for (AbstractContraptionEntity entity : riding(level, where))
            all.addAll(stacks(entity.getContraption().getStorage().getAllItems()));
        BlockPos.betweenClosedStream(where).filter(pos -> level.getBlockState(pos).is(Blocks.BARREL)).forEach(pos -> all.addAll(inside(level, pos)));
        return all;
    }

    private static List<ItemStack> inside(ServerLevel level, BlockPos barrel) {
        return level.getBlockEntity(barrel) instanceof Container container ? stacks(container) : List.of();
    }

    private static List<ItemStack> stacks(Container container) {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < container.getContainerSize(); i++)
            if (!container.getItem(i).isEmpty())
                all.add(container.getItem(i).copy());
        return all;
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static int lying(TestServerContext server, AABB where, Item item) {
        return server.computeOnServer(s -> s.overworld().getEntitiesOfClass(ItemEntity.class, where, entity -> entity.isAlive() && entity.getItem().is(item)).stream()
            .mapToInt(entity -> entity.getItem().getCount()).sum());
    }

    private static void go(ClientGameTestContext context, TestServerContext server, BlockPos to, float yaw, float pitch) {
        look(server, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, yaw, pitch);
        context.waitTicks(20);
    }

    private static void look(TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand("tp @a %.2f %.2f %.2f %.1f %.1f".formatted(x, y, z, yaw, pitch));
    }

    private void check(boolean condition, String message) {
        System.out.println((condition ? " ok: " : "FAILED: ") + message);
        if (!condition)
            failures.add(message);
    }
}
