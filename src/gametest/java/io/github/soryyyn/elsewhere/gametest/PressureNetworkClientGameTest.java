package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.infrastructure.model.WrapperBlockStateModel;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.slf4j.Logger;

/**
 * Pressure goes from a receiver through pipes and a pump into a lung, whichever way the pump turns, and back when it is
 * turned round; an engine runs only on the holder at its back; the more goes through a line, the thicker its frost; vacuum
 * lines do not join Create's; a mined receiver keeps what it holds; a pipe wears a flange where it meets a holder.
 */
public class PressureNetworkClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Above the void, where a lung does not fill by itself. */
    private static final BlockPos LINE = new BlockPos(3200, 10, 0), ENGINE = LINE.south(6), JOIN = LINE.south(12), MINED = LINE.south(18), SHARED = LINE.north(10);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamemode spectator @a"))
                server.runCommand(command);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END), LINE.getX() + 3.5, LINE.getY() + 4,
                LINE.getZ() - 4.5, Set.of(), 0, 30, true));
            context.waitTicks(60);
            pumped(context, server);
            shared(context, server);
            engine(context, server);
            join(context, server);
            mined(context, server);
            looks(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Pressure network test failed: " + failures);
    }

    /** Receiver, two lines, the pump, two lines, a lung: west to east. */
    private void pumped(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            receiver(end, LINE, 40);
            pipes(end, LINE.east(), LINE.east(2));
            pump(end, LINE.east(3), Direction.EAST);
            pipes(end, LINE.east(4), LINE.east(5));
            lung(end, LINE.east(6), Direction.WEST);
            turn(end, LINE.east(3), -64);
        });
        context.waitTicks(5);
        float before = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).pressure());

        // Act
        context.waitTicks(100);

        // Assert
        float speed = server.computeOnServer(s -> ((VacuumPumpBlockEntity) s.getLevel(Level.END).getBlockEntity(LINE.east(3))).getSpeed());
        check(speed == 64, "a pump turned by a cog the motor turns the other way runs at 64 RPM: " + speed);
        float moved = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).pressure()) - before;
        check(moved > 0.75F && moved < 0.875F, "at 64 RPM it moves a lung's -10 atm a minute from the receiver to the lung, -0.8 in 5 seconds: " + moved);
        float left = server.computeOnServer(s -> receiver(s.getLevel(Level.END), LINE).pressure());
        float there = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).pressure());
        check(Math.abs(left + there - 40) < 0.01F, "and nothing is lost on the way: " + left + " + " + there);
        int shown = server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(LINE).getValue(VacuumReceiverBlock.ATM));
        check(shown == 5, "a receiver at -4.9 atm shows 5 on its gauge: " + shown);
        int[] frost = frost(server, LINE.east(), LINE.east(3), LINE.east(5));
        check(Arrays.equals(frost, new int[] {2, 2, 2}), "the pipes it pumps through and the pump have the second level of frost: "
            + Arrays.toString(frost));
        float atm = server.computeOnServer(s -> LineRun.of(s.getLevel(Level.END), LINE.east()).atm(s.getLevel(Level.END)));
        check(Math.abs(atm + left / VacuumReceiverBlockEntity.SIZE) < 0.001F, "a pipe reads the atm of what its run joins: " + atm);

        // Act
        server.runOnServer(s -> turn(s.getLevel(Level.END), LINE.east(3), 64));
        context.waitTicks(45);

        // Assert
        float reversed = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).pressure());
        check(reversed > there + 0.28F, "turned the other way, it still moves it to its front, as Create's pump does: " + there + " to " + reversed);

        // Act
        server.runOnServer(s -> face(s.getLevel(Level.END), LINE.east(3), Direction.WEST));
        context.waitTicks(25);
        float turned = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).pressure());
        context.waitTicks(40);

        // Assert
        float back = turned - server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).pressure());
        check(back > 0.28F && back < 0.35F, "turned round, it moves it back, a third of an atm in 2 seconds: " + back);

        // Act
        server.runOnServer(s -> turn(s.getLevel(Level.END), LINE.east(3), 0));
        context.waitTicks(80);

        // Assert
        int[] thawed = frost(server, LINE.east(), LINE.east(3), LINE.east(5));
        check(Arrays.equals(thawed, new int[3]), "and they and the pump thaw once it stops: " + Arrays.toString(thawed));

        // Act
        server.runOnServer(s -> {
            face(s.getLevel(Level.END), LINE.east(3), Direction.EAST);
            turn(s.getLevel(Level.END), LINE.east(3), -256);
        });
        context.waitTicks(130);

        // Assert
        int[] iced = frost(server, LINE.east(), LINE.east(3), LINE.east(5));
        check(Arrays.equals(iced, new int[] {4, 4, 4}), "at 256 RPM they ice over: " + Arrays.toString(iced));

        // Act
        server.runOnServer(s -> {
            lung(s.getLevel(Level.END), LINE.east(6)).drain(10);
            face(s.getLevel(Level.END), LINE.east(6), Direction.UP);
        });
        context.waitTicks(25);
        float away = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).pressure());
        context.waitTicks(20);
        float still = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).pressure());
        List<BlockPos> joined = server.computeOnServer(s -> LineRun.of(s.getLevel(Level.END), LINE.east(5)).holders());
        server.runOnServer(s -> face(s.getLevel(Level.END), LINE.east(6), Direction.WEST));
        context.waitTicks(40);

        // Assert
        float again = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).pressure());
        check(still == away && joined.isEmpty(), "a lung whose output is turned away from its line gets no more within a second, and the line lets go of it: "
            + away + ", " + still + ", " + joined);
        check(again > still + 0.6F, "turned back, it fills again within a second: " + again);
        server.runOnServer(s -> turn(s.getLevel(Level.END), LINE.east(3), 0));
    }

    /** Turns a pump, or a lung. */
    private static void face(ServerLevel level, BlockPos at, Direction facing) {
        level.setBlockAndUpdate(at, level.getBlockState(at).setValue(BlockStateProperties.FACING, facing));
    }

    private static void lung(ServerLevel level, BlockPos at, Direction output) {
        level.setBlockAndUpdate(at, PressureBlocks.VOID_LUNG.defaultBlockState().setValue(BlockStateProperties.FACING, output));
    }

    /** Two receivers, each with a pump of its own, into one line to a lung. */
    private void shared(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos other = SHARED.south(4);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos from : List.of(SHARED, other)) {
                receiver(end, from, 40);
                pipes(end, from.east());
                pump(end, from.east(2), Direction.EAST);
                pipes(end, from.east(3));
            }
            for (int i = 0; i <= 4; i++)
                pipes(end, SHARED.offset(4, 0, i));
            lung(end, SHARED.offset(5, 0, 2), Direction.WEST);
        });

        // Act
        server.runOnServer(s -> {
            for (BlockPos from : List.of(SHARED, other))
                turn(s.getLevel(Level.END), from.east(2), -64);
        });
        context.waitTicks(130);

        // Assert
        int[] frost = frost(server, SHARED.east(), other.east(), SHARED.offset(4, 0, 2));
        check(Arrays.equals(frost, new int[] {2, 2, 3}), "a line that carries what two pumps move has more frost than theirs: "
            + Arrays.toString(frost));
        check(Frost.next(2, 6) == 2 && Frost.next(2, 5) == 1, "a flow that drops a little leaves the frost, one that halves melts it");
    }

    /** An engine with a full receiver at its back, and one with only a pipe from such a receiver there. */
    private void engine(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos piped = ENGINE.south(2), beside = ENGINE.east(4), hair = ENGINE.east(7);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            receiver(end, ENGINE, 80);
            engine(end, ENGINE.east());
            receiver(end, piped, 80);
            pipes(end, piped.east());
            engine(end, piped.east(2));
            receiver(end, beside, 80);
            engine(end, beside.south());
            receiver(end, hair, 7.99999F);
            engine(end, hair.east());
        });

        // Act
        context.waitTicks(60);

        // Assert
        AtmosphericEngineBlockEntity on = server.computeOnServer(s -> (AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(ENGINE.east()));
        check(on.getSpeed() == AtmosphericEngineBlockEntity.SPEED && on.strength() == 10,
            "an engine on a receiver at -10 atm turns at full strength: " + on.getSpeed() + " RPM, " + on.strength());
        float speed = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(piped.east(2))).getSpeed());
        check(speed == 0, "an engine with only a pipe at its back stands still: " + speed);
        float side = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(beside.south())).getSpeed());
        check(side == 0, "and so does one with a receiver at its side, not its back: " + side);
        int weak = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(hair.east())).strength());
        check(weak == 1, "an engine on a receiver a hair short of -1 atm, as a condenser or a pump leaves it, runs at strength 1: " + weak);
    }

    private static void engine(ServerLevel end, BlockPos at) {
        end.setBlockAndUpdate(at, PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
    }

    private void join(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> pipes(s.getLevel(Level.END), JOIN.north(), JOIN, JOIN.south()));

        // Act
        server.runOnServer(s -> s.getLevel(Level.END).setBlockAndUpdate(JOIN.east(), block("create:fluid_pipe").defaultBlockState()));

        // Assert
        boolean joined = server.computeOnServer(s -> VacuumLineBlock.isOpenAt(s.getLevel(Level.END).getBlockState(JOIN), Direction.EAST));
        boolean line = server.computeOnServer(s -> VacuumLineBlock.isOpenAt(s.getLevel(Level.END).getBlockState(JOIN), Direction.NORTH)
            && VacuumLineBlock.isOpenAt(s.getLevel(Level.END).getBlockState(JOIN), Direction.SOUTH));
        check(!joined, "a vacuum line does not join a Create fluid pipe beside it");
        check(line, "but still joins the vacuum lines it runs between");
    }

    private void mined(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> receiver(s.getLevel(Level.END), MINED, 5.5F));

        // Act
        List<ItemStack> drops = server.computeOnServer(s -> Block.getDrops(s.getLevel(Level.END).getBlockState(MINED), s.getLevel(Level.END), MINED,
            s.getLevel(Level.END).getBlockEntity(MINED)));
        float kept = drops.isEmpty() ? -1 : drops.getFirst().getOrDefault(ElsewhereDataComponents.STORED_PRESSURE, 0F);
        float placed = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(MINED.east(2), PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
            end.getBlockEntity(MINED.east(2)).applyComponentsFromItemStack(drops.getFirst());
            return receiver(end, MINED.east(2)).pressure();
        });

        // Assert
        check(kept == 5.5F, "a mined receiver keeps its pressure on its item: " + kept);
        check(placed == 5.5F, "and has it again when placed: " + placed);
    }

    private void looks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (int i = 0; i <= 3; i++)
                end.setBlockAndUpdate(LINE.offset(i, 2, -2), Blocks.LIGHT.defaultBlockState());
            turn(end, LINE.east(3), -64);
        });

        // Act & Assert
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END), LINE.getX() + 3.5, LINE.getY() + 2.5,
            LINE.getZ() - 4, Set.of(), 0, 25, true));
        context.waitTicks(30);
        context.takeScreenshot(TestScreenshotOptions.of("pressure_network").withSize(1280, 720).disableCounterPrefix());
        int[] flanges = context.computeOnClient(client -> new int[] {flanges(client, LINE.east()), flanges(client, LINE.east(2)),
            flanges(client, LINE.east(5))});
        check(flanges[0] > 0 && flanges[2] > 0, "a pipe wears a flange where it meets the receiver and the lung: " + Arrays.toString(flanges));
        check(flanges[1] == 0, "but not where it meets the pump: " + flanges[1]);
    }

    /** How many more parts the pipe there shows in the world than its blockstate alone. */
    private static int flanges(Minecraft client, BlockPos at) {
        BlockState state = client.level.getBlockState(at);
        BlockStateModel model = client.getModelManager().getBlockStateModelSet().get(state);
        List<BlockStateModelPart> alone = new ArrayList<>(), shown = new ArrayList<>();
        model.collectParts(RandomSource.create(0), alone);
        WrapperBlockStateModel.addPartsWithInfo(model, client.level, at, state, RandomSource.create(0), shown);
        return shown.size() - alone.size();
    }

    private static void receiver(ServerLevel end, BlockPos at, float pressure) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
        ItemStack carried = new ItemStack(PressureBlocks.VACUUM_RECEIVER);
        carried.set(ElsewhereDataComponents.STORED_PRESSURE, pressure);
        end.getBlockEntity(at).applyComponentsFromItemStack(carried);
    }

    private static VacuumReceiverBlockEntity receiver(Level level, BlockPos at) {
        return (VacuumReceiverBlockEntity) level.getBlockEntity(at);
    }

    private static VoidLungBlockEntity lung(Level level, BlockPos at) {
        return (VoidLungBlockEntity) level.getBlockEntity(at);
    }

    private static int[] frost(TestServerContext server, BlockPos... at) {
        return server.computeOnServer(s -> Arrays.stream(at).mapToInt(pos -> s.getLevel(Level.END).getBlockState(pos).getValue(Frost.LEVEL)).toArray());
    }

    private static void pipes(ServerLevel end, BlockPos... at) {
        for (BlockPos pipe : at)
            end.setBlockAndUpdate(pipe, PressureBlocks.VACUUM_LINE.defaultBlockState());
    }

    private static void pump(ServerLevel end, BlockPos at, Direction facing) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, facing));
    }

    /**
     * Turns the pump at {@code pump}, which runs along x, through a cogwheel beside it to the north and a creative motor west of
     * that. The cog turns the pump the other way to the motor.
     */
    private static void turn(ServerLevel end, BlockPos pump, int rpm) {
        BlockPos cog = pump.north(), motor = cog.west();
        if (!end.getBlockState(motor).is(block("create:creative_motor"))) {
            end.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        }
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
