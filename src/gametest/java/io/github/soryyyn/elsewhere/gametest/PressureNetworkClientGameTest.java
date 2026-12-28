package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.infrastructure.model.WrapperBlockStateModel;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlockEntity;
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
import java.util.stream.IntStream;
import java.util.function.Consumer;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.slf4j.Logger;

/**
 * Vacuum goes from a tank through pipes and a pump into a lung, whichever way the pump turns, and back when it is
 * turned round, but never into vacuum of another strength; an engine runs only on the holder at its back, as strong as that until it is
 * empty; the stronger the vacuum in a line, the thicker its frost, also while nothing moves; vacuum lines do not join Create's; a mined tank keeps what it holds, and
 * those of older worlds get a strength; a pipe wears a flange where it meets a holder.
 */
public class PressureNetworkClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Above the void, where a lung does not fill by itself. */
    private static final BlockPos LINE = new BlockPos(3200, 10, 0), ENGINE = LINE.south(6), JOIN = LINE.south(12), MINED = LINE.south(18), SHARED = LINE.north(10),
        APART = LINE.south(24), MIXED = LINE.south(30), OLD = LINE.south(36), FROSTED = LINE.north(20);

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
            frosted(context, server);
            engine(context, server);
            join(context, server);
            mined(context, server);
            apart(context, server);
            mixed(context, server);
            emptied(context, server);
            older(server);
            looks(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Pressure network test failed: " + failures);
    }

    /** Tank, two lines, the pump, two lines, a lung: west to east. */
    private void pumped(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            tank(end, LINE, 40);
            pipes(end, LINE.east(), LINE.east(2));
            pump(end, LINE.east(3), Direction.EAST);
            pipes(end, LINE.east(4), LINE.east(5));
            lung(end, LINE.east(6), Direction.WEST);
            turn(end, LINE.east(3), -64);
        });
        context.waitTicks(5);
        float before = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).amount());

        // Act
        context.waitTicks(100);

        // Assert
        float speed = server.computeOnServer(s -> ((VacuumPumpBlockEntity) s.getLevel(Level.END).getBlockEntity(LINE.east(3))).getSpeed());
        check(speed == 64, "a pump turned by a cog the motor turns the other way runs at 64 RPM: " + speed);
        float moved = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).amount()) - before;
        check(moved > 0.75F && moved < 0.875F, "at 64 RPM it moves what a lung holds in a minute from the tank to the lung, a twelfth of it in 5 seconds: " + moved);
        float left = server.computeOnServer(s -> tank(s.getLevel(Level.END), LINE).amount());
        float there = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).amount());
        check(Math.abs(left + there - 40) < 0.01F, "and nothing is lost on the way: " + left + " + " + there);
        int shown = server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(LINE).getValue(VacuumTankBlock.DIAL));
        check(shown == 5, "a tank that is 49% full shows 5 of 10 on its gauge: " + shown);
        int[] frost = frost(server, LINE.east(), LINE.east(3), LINE.east(5));
        check(Arrays.equals(frost, new int[] {4, 4, 4}), "the pipes at both its ends and the pump ice over with vacuum of strength 10: "
            + Arrays.toString(frost));
        List<Integer> strengths = server.computeOnServer(s -> LineRun.of(s.getLevel(Level.END), LINE.east(5)).strengths(s.getLevel(Level.END)));
        float full = server.computeOnServer(s -> LineRun.of(s.getLevel(Level.END), LINE.east()).full(s.getLevel(Level.END)));
        check(strengths.equals(List.of(10)) && Math.abs(full - left / 80) < 0.001F,
            "the lung got the tank's strength, and a pipe reads how full what its run joins is: " + strengths + ", " + full);

        // Act
        server.runOnServer(s -> turn(s.getLevel(Level.END), LINE.east(3), 64));
        context.waitTicks(45);

        // Assert
        float reversed = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).amount());
        check(reversed > there + 0.28F, "turned the other way, it still moves it to its front, as Create's pump does: " + there + " to " + reversed);

        // Act
        server.runOnServer(s -> face(s.getLevel(Level.END), LINE.east(3), Direction.WEST));
        context.waitTicks(25);
        float turned = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).amount());
        context.waitTicks(40);

        // Assert
        float back = turned - server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).amount());
        check(back > 0.28F && back < 0.35F, "turned round, it moves it back, a third of a tenth of a lung in 2 seconds: " + back);

        // Act
        server.runOnServer(s -> turn(s.getLevel(Level.END), LINE.east(3), 0));
        context.waitTicks(80);

        // Assert
        int[] rests = frost(server, LINE.east(), LINE.east(3), LINE.east(5));
        check(Arrays.equals(rests, new int[] {4, 4, 4}), "and they and the pump stay iced over once it stops: " + Arrays.toString(rests));

        // Act
        server.runOnServer(s -> {
            face(s.getLevel(Level.END), LINE.east(3), Direction.EAST);
            turn(s.getLevel(Level.END), LINE.east(3), -256);
        });
        context.waitTicks(130);

        // Act
        server.runOnServer(s -> {
            lung(s.getLevel(Level.END), LINE.east(6)).drain(10);
            face(s.getLevel(Level.END), LINE.east(6), Direction.UP);
        });
        context.waitTicks(25);
        float away = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).amount());
        context.waitTicks(20);
        float still = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).amount());
        List<BlockPos> joined = server.computeOnServer(s -> LineRun.of(s.getLevel(Level.END), LINE.east(5)).holders());
        server.runOnServer(s -> face(s.getLevel(Level.END), LINE.east(6), Direction.WEST));
        context.waitTicks(40);

        // Assert
        float again = server.computeOnServer(s -> lung(s.getLevel(Level.END), LINE.east(6)).amount());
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

    /** Two tanks, each with a pump of its own, into one line to a lung. */
    private void shared(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos other = SHARED.south(4);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos from : List.of(SHARED, other)) {
                tank(end, from, 40);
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
        float brought = server.computeOnServer(s -> lung(s.getLevel(Level.END), SHARED.offset(5, 0, 2)).amount());
        check(brought > 1.9F && brought < 2.4F, "two pumps at 64 RPM bring twice as much as one: " + brought);
    }

    /** Lines at rest: a tank of each of some strengths with a line of three on it. */
    private void frosted(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        int[] strengths = {1, 2, 3, 5, 7, 9, 10};
        server.runOnServer(s -> {
            for (int i = 0; i < strengths.length; i++) {
                ServerLevel end = s.getLevel(Level.END);
                BlockPos tank = FROSTED.east(2 * i);
                tank(end, tank, 0);
                Vacuums.put(end, tank, strengths[i], 80);
                pipes(end, tank.south(), tank.south(2), tank.south(3));
            }
        });
        BlockPos strong = FROSTED.east(2 * (strengths.length - 1));

        // Act
        context.waitTicks(110);
        int[] near = frost(server, at(strengths.length, 1)), far = frost(server, at(strengths.length, 3));
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(strong.south(4), Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), end, strong.south(4)));
        });
        context.waitTicks(100);
        int added = frost(server, strong.south(4))[0], still = frost(server, strong.south(3))[0];
        server.runOnServer(s -> tank(s.getLevel(Level.END), strong).drain(80));
        context.waitTicks(30);
        int melts = frost(server, strong.south(3))[0];
        context.waitTicks(230);
        int gone = frost(server, strong.south(3))[0];

        // Assert
        check(Arrays.equals(near, new int[] {0, 0, 1, 2, 3, 4, 4}) && Arrays.equals(near, far),
            "strong vacuum that rests frosts a line over, all of it, weak leaves it bare: " + Arrays.toString(near) + ", " + Arrays.toString(far));
        check(added == 4 && still == 4, "a piece added to it frosts over too, and the rest stays as it is: " + added + ", " + still);
        check(melts >= 3 && gone == 0, "it melts slowly once the tank is empty: " + melts + ", " + gone);
    }

    private static BlockPos[] at(int count, int along) {
        return IntStream.range(0, count).mapToObj(i -> FROSTED.east(2 * i).south(along)).toArray(BlockPos[]::new);
    }

    /** An engine with a full tank at its back, and one with only a pipe from such a tank there. */
    private void engine(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos piped = ENGINE.south(2), beside = ENGINE.east(4), weak = ENGINE.east(7), last = weak.south(2), dregs = ENGINE.east(11);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            tank(end, ENGINE, 80);
            engine(end, ENGINE.east());
            tank(end, piped, 80);
            pipes(end, piped.east());
            engine(end, piped.east(2));
            tank(end, beside, 80);
            engine(end, beside.south());
            tank(end, weak, 1, 80);
            engine(end, weak.east());
            tank(end, last, 7, 0.5F);
            engine(end, last.east());
            tank(end, dregs, 10, 0.2F);
            engine(end, dregs.east());
        });

        // Act
        context.waitTicks(60);
        List<Integer> lasts = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            lasts.add(strength(server, last.east()));
            context.waitTicks(10);
        }

        // Assert
        AtmosphericEngineBlockEntity on = server.computeOnServer(s -> (AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(ENGINE.east()));
        check(on.getSpeed() == AtmosphericEngineBlockEntity.SPEED && on.strength() == 10,
            "an engine on a tank at strength 10 turns at full strength: " + on.getSpeed() + " RPM, " + on.strength());
        float speed = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(piped.east(2))).getSpeed());
        check(speed == 0, "an engine with only a pipe at its back stands still: " + speed);
        float side = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(beside.south())).getSpeed());
        check(side == 0, "and so does one with a tank at its side, not its back: " + side);
        int one = strength(server, weak.east());
        check(one == 1, "an engine on a full tank at strength 1 runs at strength 1: " + one);
        List<Integer> ran = lasts.stream().distinct().toList();
        check(ran.equals(List.of(7, 0)), "one on a tank with the last bit of strength 7 runs at 7 until that is empty, then stands still: " + lasts);
        int little = strength(server, dregs.east());
        check(little == 0, "and one doesn't start on less than it uses in ten seconds: " + little);
    }

    private static int strength(TestServerContext server, BlockPos engine) {
        return server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(engine)).strength());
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
        server.runOnServer(s -> tank(s.getLevel(Level.END), MINED, 6, 5.5F));

        // Act
        List<ItemStack> drops = server.computeOnServer(s -> Block.getDrops(s.getLevel(Level.END).getBlockState(MINED), s.getLevel(Level.END), MINED,
            s.getLevel(Level.END).getBlockEntity(MINED)));
        Held.Stored kept = drops.isEmpty() ? null : drops.getFirst().get(ElsewhereDataComponents.STORED_VACUUM);
        Held placed = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(MINED.east(2), PressureBlocks.VACUUM_TANK.defaultBlockState());
            end.getBlockEntity(MINED.east(2)).applyComponentsFromItemStack(drops.getFirst());
            return tank(end, MINED.east(2)).held();
        });

        // Assert
        check(new Held.Stored(6, 5.5).equals(kept), "a mined tank keeps its vacuum on its item: " + kept);
        check(placed.strength() == 6 && placed.amount() == 5.5, "and has it again when placed: " + placed.amount() + " of strength " + placed.strength());
    }

    /** A pump between two tanks that hold vacuum of different strength. */
    private void apart(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            tank(end, APART, 10, 40);
            pipes(end, APART.east());
            pump(end, APART.east(2), Direction.EAST);
            pipes(end, APART.east(3));
            tank(end, APART.east(4), 1, 40);
            turn(end, APART.east(2), -64);
        });

        // Act
        context.waitTicks(60);
        float strong = amount(server, APART), weak = amount(server, APART.east(4));
        server.runOnServer(s -> tank(s.getLevel(Level.END), APART.east(4)).drain(40));
        context.waitTicks(60);
        float left = amount(server, APART), got = amount(server, APART.east(4));
        int now = server.computeOnServer(s -> tank(s.getLevel(Level.END), APART.east(4)).strength());

        // Assert
        check(strong == 40 && weak == 40, "vacuum of strength 10 doesn't go into a tank that holds strength 1, and none is lost: " + strong + ", " + weak);
        check(now == 10 && got > 0.4F && Math.abs(left + got - 40) < 0.01F, "once that is empty it does: " + got + " of strength " + now + ", " + left + " left");
    }

    /** One line from a tank at strength 1 and one at strength 10, pumped into an empty tank that an engine runs on. */
    private void mixed(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos other = MIXED.south(2), to = MIXED.offset(4, 0, 1), engine = to.east();
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            tank(end, MIXED, 1, 80);
            tank(end, other, 10, 80);
            pipes(end, MIXED.east(), MIXED.offset(1, 0, 1), other.east(), MIXED.offset(2, 0, 1));
            pump(end, MIXED.offset(3, 0, 1), Direction.EAST);
            tank(end, to, 0);
            engine(end, engine);
            turn(end, MIXED.offset(3, 0, 1), -64);
        });
        context.waitTicks(80);
        List<Integer> ran = new ArrayList<>();

        // Act
        for (int i = 0; i < 100; i++) {
            ran.add(strength(server, engine));
            context.waitTicks(5);
        }

        // Assert
        check(ran.stream().distinct().toList().equals(List.of(10)), "on a line with strength 1 and 10 an engine runs at one strength all the time: "
            + ran.stream().distinct().toList());
        float weak = amount(server, MIXED);
        check(weak == 80, "what doesn't fit the tank it runs on stays where it is: " + weak);
    }

    /** The same line with only a little left of strength 1, and its tank emptied again and again while the pump runs, at odd ticks and at even ones. */
    private void emptied(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos to = MIXED.offset(4, 0, 1);
        server.runOnServer(s -> tank(s.getLevel(Level.END), MIXED).drain(79));
        List<Integer> got = new ArrayList<>();

        // Act
        for (int i = 0; i < 8; i++) {
            server.runOnServer(s -> tank(s.getLevel(Level.END), to).drain(80));
            context.waitTicks(4 + i % 2);
            got.add(server.computeOnServer(s -> tank(s.getLevel(Level.END), to).strength()));
        }

        // Assert
        check(got.stream().distinct().toList().equals(List.of(10)), "a tank that runs empty on it gets strength 10 each time, never the little there is of strength 1: " + got);
    }

    /** What worlds from before 0.27 saved: parts of different strength, on the block and on its item, and before that only how much. */
    private void older(TestServerContext server) {
        // Arrange
        List<Held.Part> parts = List.of(new Held.Part(10, 4), new Held.Part(58, 16));

        // Act
        Held block = server.computeOnServer(s -> loaded(s, tag -> {
            tag.putFloat("Pressure", 20);
            tag.store("PressureFrom", Held.Part.CODEC.listOf(), parts);
        }));
        Held first = server.computeOnServer(s -> loaded(s, tag -> tag.putFloat("Pressure", 20)));
        Held tooMuch = server.computeOnServer(s -> loaded(s, tag -> {
            tag.putFloat("Pressure", 20);
            tag.store("PressureFrom", Held.Part.CODEC.listOf(), List.of(new Held.Part(2, 20)));
        }));
        Held item = server.computeOnServer(s -> {
            ItemStack stack = new ItemStack(PressureBlocks.VACUUM_TANK);
            stack.set(ElsewhereDataComponents.STORED_PRESSURE, 20F);
            stack.set(ElsewhereDataComponents.PRESSURE_FROM, parts);
            s.getLevel(Level.END).setBlockAndUpdate(OLD, PressureBlocks.VACUUM_TANK.defaultBlockState());
            VacuumTankBlockEntity placed = tank(s.getLevel(Level.END), OLD);
            placed.applyComponentsFromItemStack(stack);
            return placed.held();
        });

        // Assert
        check(is(block, 6, 20 * 10 / 6D), "an older tank has the strength of its largest part, 5.8 rounded to 6, and as much more as that is weaker than 10: " + say(block));
        check(is(item, 6, 20 * 10 / 6D), "and so has its item: " + say(item));
        check(is(first, 10, 20), "one from before there were parts holds strength 10: " + say(first));
        check(is(tooMuch, 1, 80), "a part of strength 0.2 becomes 1, and the tank holds no more than it can: " + say(tooMuch));
    }

    private static Held loaded(MinecraftServer server, Consumer<CompoundTag> saved) {
        BlockState state = PressureBlocks.VACUUM_TANK.defaultBlockState();
        CompoundTag tag = new VacuumTankBlockEntity(OLD, state).saveWithFullMetadata(server.registryAccess());
        tag.remove("PressureStrength");
        tag.remove("PressureAmount");
        saved.accept(tag);
        return ((VacuumTankBlockEntity) BlockEntity.loadStatic(OLD, state, tag, server.registryAccess())).held();
    }

    private static boolean is(Held held, int strength, double amount) {
        return held.strength() == strength && Math.abs(held.amount() - amount) < 0.01;
    }

    private static String say(Held held) {
        return held.amount() + " of strength " + held.strength();
    }

    private static float amount(TestServerContext server, BlockPos tank) {
        return server.computeOnServer(s -> tank(s.getLevel(Level.END), tank).amount());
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
        check(flanges[0] > 0 && flanges[2] > 0, "a pipe wears a flange where it meets the tank and the lung: " + Arrays.toString(flanges));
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

    /** Of vacuum from the bottom of the void. */
    private static void tank(ServerLevel end, BlockPos at, float amount) {
        tank(end, at, Held.BOTTOM, amount);
    }

    private static void tank(ServerLevel end, BlockPos at, int strength, float amount) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_TANK.defaultBlockState());
        Vacuums.put(end, at, strength, amount);
    }

    private static VacuumTankBlockEntity tank(Level level, BlockPos at) {
        return (VacuumTankBlockEntity) level.getBlockEntity(at);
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
