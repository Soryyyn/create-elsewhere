package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.foundation.blockEntity.ValueSettingsScreen;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec2;
import org.slf4j.Logger;

/**
 * A regulator holds what its front reaches at the atm it is set to, on a line with nothing on it and on one with a receiver: it lets the
 * receiver at its back pull, never harder than that pulls itself, and lets air in when it is set weaker. It keeps to that while the
 * receiver at its back runs empty. A pump may pump straight into it, and an engine sit right on it. The player sets it with Create's value
 * box.
 */
public class VacuumRegulatorClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Above the void, where a lung does not fill by itself. */
    private static final BlockPos BARE = new BlockPos(3600, 10, 0), TANK = BARE.south(5), WEAK = BARE.south(10), FALLS = BARE.south(15),
        PUMPED = BARE.south(22), RUNS = BARE.south(27), STANDS = BARE.south(32), HAND = BARE.north(8);
    private static final int REGULATOR = 2;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamemode spectator @a"))
                server.runCommand(command);
            look(server, BARE.getX() + 4.5, BARE.getY() + 6, BARE.getZ() - 5, 0, 40);
            context.waitTicks(60);
            bareLine(context, server);
            withTank(context, server);
            tooWeak(context, server);
            falls(context, server);
            pumped(context, server);
            engine(context, server);
            stands(context, server);
            saved(server);
            byHand(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Vacuum regulator test failed: " + failures);
    }

    /** A receiver, a line, the regulator and two lines that end in the air. */
    private void bareLine(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            run(end(s), BARE, 80, 0);
            pipes(end(s), BARE.east(3), BARE.east(4));
        });
        context.waitTicks(30);
        float closed = atm(server, BARE.east(4)), before = held(server, BARE);

        // Act
        set(server, BARE, 10);
        context.waitTicks(30);
        float halfway = atm(server, BARE.east(4));
        context.waitTicks(40);
        float open = atm(server, BARE.east(4)), taken = before - held(server, BARE);
        set(server, BARE, 4);
        context.waitTicks(50);
        float four = atm(server, BARE.east(4)), after = held(server, BARE);
        set(server, BARE, 0);
        context.waitTicks(40);
        float none = atm(server, BARE.east(4)), left = held(server, BARE);

        // Assert
        check(closed == 0 && before == 80, "set to 0, it lets nothing through: " + closed + ", " + before);
        check(near(halfway, -5, 0.6F), "a line with nothing on it is halfway to -10 atm after a second and a half: " + halfway);
        check(near(open, -80 / 8.2F, 0.01F), "and there after three, as far as a single receiver goes that gives a fifth of an atm away: " + open);
        check(near(taken, 1.95F, 0.01F), "which takes a fifth of a lung from the receiver at its back: " + taken);
        check(near(four, -4, 0.05F), "set to -4, the line comes down to that: " + four);
        check(near(none, 0, 0.05F), "and set to 0, to nothing: " + none);
        check(after == before - taken && left == after, "the air it lets in never reaches the receiver at its back: " + after + ", " + left);
    }

    /** The same with a receiver at its front. */
    private void withTank(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            run(end(s), TANK, 80, 10);
            pipes(end(s), TANK.east(3));
            receiver(end(s), TANK.east(4), 0);
        });
        context.waitTicks(130);

        // Act
        float filled = held(server, TANK.east(4)), front = held(server, TANK.east(2)), back = held(server, TANK);
        int frost = server.computeOnServer(s -> end(s).getBlockState(TANK.east(3)).getValue(Frost.LEVEL));
        set(server, TANK, 0);
        context.waitTicks(60);
        float emptier = held(server, TANK.east(4)), kept = held(server, TANK);

        // Assert
        check(near(filled + front, 130 * VacuumRegulatorBlockEntity.RATE, 0.15F), "a receiver at its front fills as fast as from a pump at 256 RPM: " + filled);
        check(near(filled + front + back, 80, 0.01F), "and nothing is lost on the way: " + filled + " + " + front + " + " + back);
        check(frost == 4, "its lines ice over as that pump's do: " + frost);
        check(near(filled - emptier, 60 * VacuumRegulatorBlockEntity.RATE, 0.15F), "set to 0, it lets go of the receiver's as fast: " + filled + " to " + emptier);
        check(near(kept, back, 0.1F), "and leaves the one at its back alone: " + back + " to " + kept);
    }

    /** What comes in pulls less than what it is set to, and then less than what is at its front. */
    private void tooWeak(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            run(end(s), WEAK, 24, 8);
            pipes(end(s), WEAK.east(3), WEAK.east(4));
        });

        // Act
        context.waitTicks(80);
        float weak = atm(server, WEAK.east(4)), source = atm(server, WEAK.east());
        server.runOnServer(s -> PressureHolder.at(end(s), WEAK).drain(16));
        context.waitTicks(40);
        float still = atm(server, WEAK.east(4)), weaker = held(server, WEAK);

        // Assert
        check(near(weak, source, 0.01F) && near(weak, -2.93F, 0.05F), "set to -8 behind a receiver at -3, it gives what that has: " + weak + " of " + source);
        check(near(still, weak, 0.001F), "once the receiver pulls less, nothing runs back: " + still);
        check(near(weaker, 24 - 16 - 0.59F, 0.02F), "nor does it fill that: " + weaker);
    }

    /** A receiver at -10 atm that runs empty: a pump draws on the line behind the regulator all the time. */
    private void falls(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            run(end(s), FALLS, 80, 4);
            pipes(end(s), FALLS.east(3));
            pump(end(s), FALLS.east(4), 128);
            for (int i = 0; i < 3; i++)
                receiver(end(s), FALLS.offset(5, i, 0), 0);
        });
        context.waitTicks(60);
        float worst = 0, tank = 10, last = 0, most = 0;
        int after = 0;

        // Act
        for (int i = 0; i < 140 && tank > 2; i++) {
            context.waitTicks(20);
            server.runOnServer(s -> PressureHolder.at(end(s), FALLS).drain(0.3F));
            tank = -atm(server, FALLS.east());
            last = -atm(server, FALLS.east(3));
            if (tank > 4.1F)
                worst = Math.max(worst, Math.abs(last - 4));
            else if (tank < 3.9F) {
                most = Math.max(most, Math.abs(tank - last));
                after++;
            }
        }

        // Assert
        check(worst < 0.2F, "while the receiver at its back falls from -10 to -4 atm, the line at its front stays at -4, give or take " + worst);
        check(tank <= 2 && after > 5 && most < 0.3F, "from there on they fall together, " + most + " atm apart at most: " + tank + ", " + last);
    }

    /** A receiver, a pump and a line that ends at the regulator, with nothing between them to hold anything. */
    private void pumped(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            receiver(end(s), PUMPED, 80);
            pump(end(s), PUMPED.east(), 256);
            pipes(end(s), PUMPED.east(2));
            regulator(end(s), PUMPED.east(3), Direction.EAST, 6);
            pipes(end(s), PUMPED.east(4), PUMPED.east(5));
        });

        // Act
        context.waitTicks(120);
        float six = atm(server, PUMPED.east(5)), left = held(server, PUMPED);
        context.waitTicks(20);

        // Assert
        check(near(six, -6, 0.05F), "a pump that pumps straight into a regulator feeds it: " + six);
        check(near(80 - left, 2 + 1.2F, 0.05F), "until its back is full, a fifth of a lung: " + (80 - left));
        check(held(server, PUMPED) == left, "then the pump stands idle");
        boolean joined = server.computeOnServer(s -> VacuumLineBlock.isOpenAt(end(s).getBlockState(PUMPED.east(2)), Direction.EAST)
            && VacuumLineBlock.isOpenAt(end(s).getBlockState(PUMPED.east(4)), Direction.WEST));
        check(joined, "lines join it at both ends");
    }

    /** An engine right on the regulator's front. */
    private void engine(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            run(end(s), RUNS, 80, 7);
            end(s).setBlockAndUpdate(RUNS.east(3), PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        });

        // Act
        context.waitTicks(100);
        int seven = strength(server, RUNS.east(3));
        set(server, RUNS, 2);
        context.waitTicks(80);
        int two = strength(server, RUNS.east(3));
        set(server, RUNS, 0);
        context.waitTicks(60);
        int none = strength(server, RUNS.east(3));

        // Assert
        check(seven == 7 && two == 2 && none == 0, "an engine on it is as strong as it is set: " + seven + ", " + two + ", " + none);
    }

    /** One that lets pressure down, with its wheel to the south, and lines at its ends and beside it. */
    private void stands(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            receiver(end(s), STANDS.above(2), 80);
            pipes(end(s), STANDS.above());
            end(s).setBlockAndUpdate(STANDS, PressureBlocks.VACUUM_REGULATOR.defaultBlockState().setValue(VacuumRegulatorBlock.FACING, Direction.DOWN)
                .setValue(VacuumRegulatorBlock.WHEEL, Direction.SOUTH));
            ((VacuumRegulatorBlockEntity) end(s).getBlockEntity(STANDS)).set(5);
            pipes(end(s), STANDS.below(), STANDS.east(), STANDS.east(2));
        });

        // Act
        context.waitTicks(60);

        // Assert
        float down = atm(server, STANDS.below());
        check(near(down, -5, 0.05F), "one that stands works as one that lies: " + down);
        List<BlockPos> beside = server.computeOnServer(s -> LineRun.of(end(s), STANDS.east()).holders());
        check(beside.isEmpty(), "a line at its side does not join it: " + beside);
    }

    private void saved(TestServerContext server) {
        // Arrange
        set(server, TANK, 7);

        // Act
        int[] read = server.computeOnServer(s -> {
            BlockEntity there = end(s).getBlockEntity(TANK.east(REGULATOR));
            CompoundTag saved = there.saveWithFullMetadata(s.registryAccess());
            VacuumRegulatorBlockEntity again = (VacuumRegulatorBlockEntity) BlockEntity.loadStatic(TANK, there.getBlockState(), saved, s.registryAccess());
            VacuumRegulatorBlockEntity placed = new VacuumRegulatorBlockEntity(TANK, there.getBlockState());
            return new int[] {again.set(), placed.set()};
        });
        List<ItemStack> drops = server.computeOnServer(s -> Block.getDrops(end(s).getBlockState(TANK.east(REGULATOR)), end(s), TANK.east(REGULATOR), null));

        // Assert
        check(read[0] == 7, "a saved one keeps what it is set to: " + read[0]);
        check(read[1] == 10, "a new one is wide open, so it never empties what it is put behind: " + read[1]);
        check(drops.size() == 1 && drops.getFirst().is(PressureBlocks.VACUUM_REGULATOR.asItem()), "a mined one drops itself: " + drops);
    }

    /** The player holds the use button on its gauge, moves to -4 and lets go. */
    private void byHand(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            for (int x = -2; x <= 8; x++)
                for (int z = -4; z <= 1; z++)
                    end(s).setBlockAndUpdate(HAND.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
            run(end(s), HAND, 80, 10);
            pipes(end(s), HAND.east(3));
            pump(end(s), HAND.east(4), 0);
            end(s).setBlockAndUpdate(HAND.offset(2, 3, -2), Blocks.LIGHT.defaultBlockState());
        });
        server.runCommand("gamemode creative @a");
        look(server, HAND.getX() + 2.5, HAND.getY(), HAND.getZ() - 1.4, 0, 45);
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of("vacuum_regulator").withSize(1280, 720).disableCounterPrefix());

        // Act
        context.getInput().holdKey(options -> options.keyUse);
        context.waitTicks(12);
        double[] at = context.computeOnClient(client -> {
            if (!(client.gui.screen() instanceof ValueSettingsScreen screen))
                return null;
            Vec2 four = screen.getCoordinateOfValue(0, 4);
            double scale = client.getWindow().getScreenWidth() / (double) client.getWindow().getGuiScaledWidth();
            return new double[] {four.x * scale, four.y * scale};
        });
        if (at != null) {
            context.getInput().setCursorPos(at[0], at[1]);
            context.waitTicks(3);
            context.takeScreenshot(TestScreenshotOptions.of("vacuum_regulator_set").withSize(1280, 720).disableCounterPrefix());
        }
        context.getInput().releaseKey(options -> options.keyUse);
        context.waitTicks(5);
        context.takeScreenshot(TestScreenshotOptions.of("vacuum_regulator_hisses").withSize(1280, 720).disableCounterPrefix());
        context.waitTicks(50);

        // Assert
        int set = server.computeOnServer(s -> ((VacuumRegulatorBlockEntity) end(s).getBlockEntity(HAND.east(REGULATOR))).set());
        check(at != null, "holding the use button on its gauge opens Create's value box");
        check(set == 4, "letting go at -4 sets it to that: " + set);
        float shown = context.computeOnClient(client -> ((VacuumRegulatorBlockEntity) client.level.getBlockEntity(HAND.east(REGULATOR))).goesOut());
        check(near(shown, -4, 0.05F), "and its gauge shows what goes out: " + shown);
    }

    /** From west to east a receiver that holds so much, a line and the regulator. */
    private static void run(ServerLevel end, BlockPos at, float pressure, int set) {
        receiver(end, at, pressure);
        pipes(end, at.east());
        regulator(end, at.east(REGULATOR), Direction.EAST, set);
    }

    private static void regulator(ServerLevel end, BlockPos at, Direction front, int set) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_REGULATOR.defaultBlockState().setValue(VacuumRegulatorBlock.FACING, front));
        ((VacuumRegulatorBlockEntity) end.getBlockEntity(at)).set(set);
    }

    private static void set(TestServerContext server, BlockPos run, int atm) {
        server.runOnServer(s -> ((VacuumRegulatorBlockEntity) end(s).getBlockEntity(run.east(REGULATOR))).set(atm));
    }

    private static float atm(TestServerContext server, BlockPos line) {
        return server.computeOnServer(s -> LineRun.of(end(s), line).atm(end(s)));
    }

    private static float held(TestServerContext server, BlockPos holder) {
        return server.computeOnServer(s -> PressureHolder.at(end(s), holder).pressure());
    }

    private static int strength(TestServerContext server, BlockPos engine) {
        return server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) end(s).getBlockEntity(engine)).strength());
    }

    private static void receiver(ServerLevel end, BlockPos at, float pressure) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
        ItemStack carried = new ItemStack(PressureBlocks.VACUUM_RECEIVER);
        carried.set(ElsewhereDataComponents.STORED_PRESSURE, pressure);
        end.getBlockEntity(at).applyComponentsFromItemStack(carried);
    }

    private static void pipes(ServerLevel end, BlockPos... at) {
        for (BlockPos pipe : at)
            end.setBlockAndUpdate(pipe, PressureBlocks.VACUUM_LINE.defaultBlockState());
    }

    /** A pump to the east, turned through a cogwheel beside it by a creative motor. */
    private static void pump(ServerLevel end, BlockPos at, int rpm) {
        BlockPos cog = at.south(), motor = cog.east();
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
        end.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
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

    private static boolean near(float is, float wanted, float by) {
        return Math.abs(is - wanted) <= by;
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
