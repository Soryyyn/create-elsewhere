package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.api.behaviour.display.DisplaySource;
import com.zurrtum.create.content.contraptions.StructureTransform;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.client.depths.pressure.Gauge;
import io.github.soryyyn.elsewhere.client.depths.pressure.LineGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumGaugeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumGaugeBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereDisplaySources;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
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
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** A Vacuum Gauge in a line: what it reads, how it is put down and turned, and that the line runs through it. Screenshot: vacuum_gauge. */
public class VacuumGaugeClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos READS = new BlockPos(500, 80, 0), REGULATED = new BlockPos(500, 80, 6), PUMPED = new BlockPos(500, 80, 12);
    private static final BlockPos PLACED = new BlockPos(500, 80, 20), HANGS = new BlockPos(500, -40, 6);
    /** Ticks in which it has looked, and its needle has come to rest. */
    private static final int SETTLES = VacuumGaugeBlockEntity.LOOKS + 60;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamemode spectator @a", "effect give @a minecraft:night_vision infinite 0 true", "elsewhere weather clear 900"))
                server.runCommand(command);
            look(server, READS.getX() + 2.5, READS.getY() - 0.5, READS.getZ() - 2.4, 0, 15);
            for (int i = 0; i < 600 && !server.computeOnServer(s -> end(s).isPositionEntityTicking(READS) && end(s).isPositionEntityTicking(PLACED)); i++)
                context.waitTicks(1);
            reads(context, server);
            regulated(context, server);
            pumped(context, server);
            server.runCommand("gamemode creative @a");
            placed(server);
            server.runCommand("gamemode spectator @a");
            turned(server);
            hangs(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Vacuum Gauge test failed: " + failures);
    }

    /** Between a tank and the end of its line. */
    private void reads(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos gauge = READS.east(2);
        server.runOnServer(s -> {
            end(s).setBlockAndUpdate(READS, PressureBlocks.VACUUM_TANK.defaultBlockState());
            gauge(end(s), gauge, Direction.UP, Axis.X);
            lines(end(s), READS.east(), READS.east(3));
        });
        context.waitTicks(SETTLES);
        int empty = strength(server, gauge);
        String nothing = goggles(context, gauge);
        float rests = needle(context, gauge);

        // Act
        server.runOnServer(s -> Vacuums.put(end(s), READS, Held.BOTTOM, 40));
        context.waitTicks(SETTLES);
        context.takeScreenshot(TestScreenshotOptions.of("vacuum_gauge").withSize(1280, 720).disableCounterPrefix());

        // Assert
        check(empty == 0 && rests == 0 && nothing.endsWith("No vacuum"), "in an empty line it shows 0: " + empty + ", " + rests + ", " + nothing);
        int full = strength(server, gauge), signal = signal(server, gauge);
        check(full == 10 && signal == 10, "a tank from the bottom of the void makes it 10, and a comparator reads that: " + full + ", " + signal);
        float points = needle(context, gauge);
        check(points > 0.98F, "its needle goes all the way: " + points);
        String shown = goggles(context, gauge);
        check(shown.contains("Vacuum: 10 |") && shown.endsWith("50% left"), "goggles show how strong it is and how much is left: " + shown);
        List<DisplaySource> sources = server.computeOnServer(s -> DisplaySource.getAll(end(s), gauge));
        check(sources.contains(ElsewhereDisplaySources.VACUUM), "and a Display Link reads it");
        LineRun run = server.computeOnServer(s -> LineRun.of(end(s), READS.east(3)));
        check(run.holders().equals(List.of(READS)) && run.pipes().size() == 3, "the line runs through it: " + run);

        // Act
        server.runOnServer(s -> PressureHolder.at(end(s), READS).drain(Held.BOTTOM, 40, false));
        context.waitTicks(SETTLES);

        // Assert
        float back = needle(context, gauge);
        check(strength(server, gauge) == 0 && signal(server, gauge) == 0 && back < 0.02F, "once that is used up it falls back to 0: " + back);

        // Act
        server.runOnServer(s -> {
            PressureHolder.at(end(s), READS).fill(3, 80, false);
            lines(end(s), gauge.above());
        });
        context.waitTicks(SETTLES);

        // Assert
        check(strength(server, gauge) == 3, "weaker vacuum shows as its own number: " + strength(server, gauge));
        LineRun above = server.computeOnServer(s -> LineRun.of(end(s), gauge.above()));
        check(above.holders().isEmpty() && above.pipes().equals(List.of(gauge.above())), "a line on top of it doesn't join, it is open only at its two ends: " + above);
        List<ItemStack> drops = server.computeOnServer(s -> Block.getDrops(end(s).getBlockState(gauge), end(s), gauge, null));
        check(drops.size() == 1 && drops.getFirst().is(PressureBlocks.VACUUM_GAUGE.asItem()), "a mined one drops itself: " + drops);
    }

    /** One before a Vacuum Regulator and one behind it. */
    private void regulated(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos before = REGULATED.east(), regulator = REGULATED.east(2), behind = REGULATED.east(3);
        server.runOnServer(s -> {
            end(s).setBlockAndUpdate(REGULATED, PressureBlocks.VACUUM_TANK.defaultBlockState());
            Vacuums.put(end(s), REGULATED, Held.BOTTOM, 80);
            gauge(end(s), before, Direction.NORTH, Axis.X);
            end(s).setBlockAndUpdate(regulator, PressureBlocks.VACUUM_REGULATOR.defaultBlockState().setValue(VacuumRegulatorBlock.FACING, Direction.EAST));
            gauge(end(s), behind, Direction.NORTH, Axis.X);
        });

        // Act
        server.runOnServer(s -> ((VacuumRegulatorBlockEntity) end(s).getBlockEntity(regulator)).set(4));
        context.waitTicks(SETTLES);

        // Assert
        check(strength(server, before) == 10 && strength(server, behind) == 4,
            "before a Regulator it shows what comes in, behind it what goes out: " + strength(server, before) + ", " + strength(server, behind));
        String shown = goggles(context, behind);
        check(shown.contains("Vacuum: 4"), "and so do goggles: " + shown);
    }

    /** One in a line from pump to pump, with nothing in between that holds anything. */
    private void pumped(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos first = PUMPED.east(), line = PUMPED.east(2), gauge = PUMPED.east(3), second = PUMPED.east(4), end = PUMPED.east(5);
        server.runOnServer(s -> {
            end(s).setBlockAndUpdate(PUMPED, PressureBlocks.VACUUM_TANK.defaultBlockState());
            Vacuums.put(end(s), PUMPED, 7, 80);
            end(s).setBlockAndUpdate(end, PressureBlocks.VACUUM_TANK.defaultBlockState());
            gauge(end(s), gauge, Direction.UP, Axis.X);
            pump(end(s), first);
            pump(end(s), second);
            lines(end(s), line);
        });

        // Act
        context.waitTicks(400);

        // Assert
        float brought = server.computeOnServer(s -> PressureHolder.at(end(s), end).amount());
        check(brought > 1, "vacuum goes through it from pump to pump: " + brought);
        check(strength(server, gauge) == 7, "and it shows how strong that is: " + strength(server, gauge));
        String shown = goggles(context, gauge);
        check(shown.endsWith("Vacuum: 7"), "goggles show the strength alone, nothing in that line holds any: " + shown);
        List<Integer> frosts = server.computeOnServer(s -> List.of(end(s).getBlockState(line).getValue(Frost.LEVEL), end(s).getBlockState(gauge).getValue(Frost.LEVEL)));
        check(frosts.equals(List.of(3, 3)), "it frosts over with the line beside it: " + frosts);

        // Act
        server.runOnServer(s -> PressureHolder.at(end(s), end).fill(7, 80, false));
        context.waitTicks(100);

        // Assert
        int blocked = server.computeOnServer(s -> end(s).getBlockState(line).getValue(Frost.LEVEL));
        check(strength(server, gauge) == 7 && blocked == 3, "once the tank at the end is full it still shows what the pumps bring, and the frost stays: "
            + strength(server, gauge) + ", " + blocked);

        // Act
        server.runOnServer(s -> PressureHolder.at(end(s), end).drain(7, 80, false));

        // Act
        server.runOnServer(s -> PressureHolder.at(end(s), PUMPED).drain(7, 80, false));
        context.waitTicks(600);

        // Assert
        check(strength(server, gauge) == 0, "when nothing comes any more it falls to 0: " + strength(server, gauge));
        check(server.computeOnServer(s -> end(s).getBlockState(gauge).getValue(Frost.LEVEL)) == 0, "and its frost melts");
    }

    private void placed(TestServerContext server) {
        for (Direction looks : Direction.Plane.HORIZONTAL) {
            // Arrange
            Direction right = looks.getClockWise();
            server.runOnServer(s -> {
                for (BlockPos at : BlockPos.betweenClosed(PLACED.offset(-2, -1, -2), PLACED.offset(2, 2, 2)))
                    end(s).setBlockAndUpdate(at, (at.getY() < PLACED.getY() ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState());
            });

            // Act
            BlockState bare = place(server, PLACED, Direction.UP, looks);
            server.runOnServer(s -> {
                end(s).setBlockAndUpdate(PLACED, Blocks.AIR.defaultBlockState());
                lines(end(s), PLACED.relative(looks), PLACED.relative(looks.getOpposite()));
            });
            BlockState between = place(server, PLACED, Direction.UP, looks);
            BlockPos goesOn = PLACED.relative(right, 2), above = PLACED.relative(looks).above();
            server.runOnServer(s -> {
                end(s).setBlockAndUpdate(PLACED, Blocks.AIR.defaultBlockState());
                lines(end(s), PLACED.relative(right));
            });
            BlockState on = place(server, goesOn, right, looks), up = place(server, above, Direction.UP, looks);

            // Assert
            check(is(bare, Direction.UP, right.getAxis()), "on the floor, the line goes across the view of a player who looks " + looks + ": " + bare);
            check(is(between, Direction.UP, looks.getAxis()), "between two lines it joins them: " + between);
            check(is(on, looks.getOpposite(), right.getAxis()), "put on the end of a line it goes on with it, its dial to the player: " + on);
            check(is(up, looks.getOpposite(), Axis.Y), "on a line that stands up too: " + up);
        }
    }

    /** All 12 ways it can be: the line in it turns with it, and Create's wrench and contraptions keep the state whole. */
    private void turned(TestServerContext server) {
        // Arrange
        List<BlockState> states = new ArrayList<>();
        for (Direction facing : Direction.values())
            for (boolean first : new boolean[] {true, false})
                states.add(PressureBlocks.VACUUM_GAUGE.defaultBlockState().setValue(VacuumGaugeBlock.FACING, facing).setValue(VacuumGaugeBlock.ALONG_FIRST, first));

        // Act & Assert
        for (BlockState state : states) {
            Direction facing = state.getValue(VacuumGaugeBlock.FACING), way = VacuumGaugeBlock.line(state).getPositive();
            for (Rotation rotation : Rotation.values())
                check(is(state.rotate(rotation), rotation.rotate(facing), rotation.rotate(way).getAxis()), state + " turned " + rotation + ": " + state.rotate(rotation));
            for (Mirror mirror : Mirror.values())
                check(is(state.mirror(mirror), mirror.mirror(facing), way.getAxis()), state + " mirrored " + mirror + ": " + state.mirror(mirror));
            for (Axis axis : Axis.values())
                for (Rotation rotation : Rotation.values()) {
                    StructureTransform transform = new StructureTransform(BlockPos.ZERO, axis, rotation, Mirror.NONE);
                    BlockState moved = ((VacuumGaugeBlock) state.getBlock()).transform(state, transform);
                    check(is(moved, transform.rotateFacing(facing), transform.rotateAxis(way.getAxis())), state + " on a contraption turned " + rotation + " about " + axis + ": " + moved);
                }
            long dials = Direction.Plane.HORIZONTAL.stream().filter(side -> VacuumGaugeBlock.hasDial(state, side)).count();
            check(dials == (facing.getAxis().isVertical() ? 2 : 1), "it has a dial on each side one can look at: " + dials + " on " + state);
        }
    }

    /** In the void it holds a line that hangs, as a pump does. */
    private void hangs(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        look(server, HANGS.getX() + 0.5, HANGS.getY() - 12, HANGS.getZ() + 18, 180, 0);
        context.waitTicks(40);
        server.runOnServer(s -> {
            RigClientGameTest.string(end(s), HANGS, 25);
            gauge(end(s), HANGS.below(12), Direction.NORTH, Axis.Y);
        });

        // Act
        context.waitTicks(ElsewhereConfig.LINE_CREAK_TICKS + 60);

        // Assert
        List<Integer> gone = server.computeOnServer(s -> {
            List<Integer> missing = new ArrayList<>();
            for (int down = 0; down < 25; down++)
                if (end(s).getBlockState(HANGS.below(down)).isAir())
                    missing.add(down);
            return missing;
        });
        check(gone.isEmpty(), "25 pieces with one in the middle hold: " + gone);
    }

    private static boolean is(BlockState state, Direction facing, Axis line) {
        return state.is(PressureBlocks.VACUUM_GAUGE) && state.getValue(VacuumGaugeBlock.FACING) == facing && VacuumGaugeBlock.line(state) == line;
    }

    /** By a player who looks that way and a little down, on that side of what is behind it. */
    private static BlockState place(TestServerContext server, BlockPos at, Direction clicked, Direction looks) {
        return server.computeOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            Vec3 eyes = Vec3.atCenterOf(at).subtract(Vec3.directionFromRotation(20, looks.toYRot()).scale(3));
            player.teleportTo(end(s), eyes.x, eyes.y - player.getEyeHeight(), eyes.z, Set.of(), looks.toYRot(), 20, true);
            ItemStack gauge = new ItemStack(PressureBlocks.VACUUM_GAUGE);
            player.setItemInHand(InteractionHand.MAIN_HAND, gauge);
            BlockPos on = at.relative(clicked.getOpposite());
            gauge.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(on).relative(clicked, 0.5), clicked, on, false)));
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            return end(s).getBlockState(at);
        });
    }

    private static void gauge(ServerLevel end, BlockPos at, Direction facing, Axis line) {
        BlockState state = PressureBlocks.VACUUM_GAUGE.defaultBlockState().setValue(VacuumGaugeBlock.FACING, facing);
        end.setBlockAndUpdate(at, VacuumGaugeBlock.line(state) == line ? state : state.cycle(VacuumGaugeBlock.ALONG_FIRST));
    }

    /** To the east, turned through a cogwheel beside it by a creative motor. */
    private static void pump(ServerLevel end, BlockPos at) {
        BlockPos cog = at.south(), motor = cog.west();
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
        end.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Axis.X));
        end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(128);
    }

    /** Joined to what is there already, as a player's are. */
    private static void lines(ServerLevel end, BlockPos... at) {
        for (BlockPos line : at)
            end.setBlockAndUpdate(line, Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), end, line));
    }

    private static int strength(TestServerContext server, BlockPos gauge) {
        return server.computeOnServer(s -> ((VacuumGaugeBlockEntity) end(s).getBlockEntity(gauge)).strength());
    }

    private static int signal(TestServerContext server, BlockPos gauge) {
        return server.computeOnServer(s -> end(s).getBlockState(gauge).getAnalogOutputSignal(end(s), gauge, Direction.NORTH));
    }

    /** How far its needle has turned, 0 to 1. */
    private static float needle(ClientGameTestContext context, BlockPos gauge) {
        return context.<Float, RuntimeException>computeOnClient(client -> Gauge.turned((VacuumGaugeBlockEntity) client.level.getBlockEntity(gauge), 1));
    }

    private static String goggles(ClientGameTestContext context, BlockPos gauge) {
        return context.computeOnClient(client -> {
            List<Component> lines = new ArrayList<>();
            new LineGoggles((VacuumGaugeBlockEntity) client.level.getBlockEntity(gauge)).addToGoggleTooltip(lines, false);
            return String.join(" | ", lines.stream().map(Component::getString).toList());
        });
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private static ServerLevel end(MinecraftServer server) {
        return server.getLevel(Level.END);
    }

    private static void look(TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(end(s), x, y, z, Set.of(), yaw, pitch, true));
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
