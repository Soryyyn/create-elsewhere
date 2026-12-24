package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.ControlledContraptionEntity;
import com.zurrtum.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.ReceiverGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.chunk.LevelChunk;
import org.slf4j.Logger;

/**
 * Vacuum receivers side by side join into one tank: 2x2x2 makes one of size 64, a pump fills it through any of its
 * blocks, a full and an empty receiver settle in between, a mined block takes its share and leaves the atm, a tank that
 * splits keeps its atm in each part, and the tank is still there after the world is saved and opened again. A line or pump
 * that reaches a tank twice counts it once, a rope pulley takes a whole tank, a tank a contraption turned on its side
 * keeps its atm in every block, what lines change in a tank or lung is saved, and a tank that lost its lowest block
 * without notice comes together again. Frost climbs the lowest blocks of a tank, a level every 3 atm. Takes a screenshot of a 2x2x3 tank, a lone receiver and a 3x3x3 tank
 * (receiver_tank).
 */
public class VacuumReceiverClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Above the void, where nothing fills by itself. */
    private static final BlockPos TANK = new BlockPos(3400, 10, 0), JOIN = TANK.south(6), MINED = TANK.south(10), SPLIT = JOIN.east(6),
        SHOT = TANK.east(20);
    private static final BlockPos TWICE = JOIN.east(10), LOOP = MINED.east(10), ORPHAN = MINED.east(6), PULLEY = new BlockPos(3416, 18, 6),
        TURNED = TANK.offset(-6, 0, 6), ACROSS = new BlockPos(3407, 10, -8);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        TestWorldSave save;
        float saved;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamemode spectator @a"))
                server.runCommand(command);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END), SHOT.getX() + 4, SHOT.getY() + 2.6,
                SHOT.getZ() - 5.5, Set.of(), 0, 12, true));
            context.waitTicks(60);
            server.runCommand("execute in minecraft:the_end run fill 3390 5 -12 3430 20 12 air");
            joins(context, server);
            pumped(context, server);
            settles(context, server);
            mined(context, server);
            split(context, server);
            countedOnce(context, server);
            loop(context, server);
            lifted(context, server);
            turned(context, server);
            saves(server);
            orphaned(context, server);
            looks(context, server);
            frosts(context);
            server.runOnServer(s -> box(end(s), ACROSS, 2, 2, 32));
            context.waitTicks(5);
            saved = server.computeOnServer(s -> receiver(s, TANK).pressure());
            save = singleplayer.getWorldSave();
        }
        try (TestSingleplayerContext reopened = save.open()) {
            reloaded(context, reopened.getServer(), saved);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Vacuum receiver test failed: " + failures);
    }

    private void joins(ClientGameTestContext context, TestServerContext server) {
        // Act
        server.runOnServer(s -> box(end(s), TANK, 2, 2, 0));
        context.waitTicks(5);

        // Assert
        Set<Float> sizes = server.computeOnServer(s -> each(s, TANK, 2, 2, receiver -> receiver.size()));
        check(sizes.equals(Set.of(64F)), "2x2x2 receivers make one tank of size 64, on every block of it: " + sizes);
        int[] tank = server.computeOnServer(s -> new int[] {receiver(s, TANK).getWidth(), receiver(s, TANK).getHeight()});
        check(tank[0] == 2 && tank[1] == 2, "held by its lowest north-west block: " + tank[0] + " wide, " + tank[1] + " high");
        BlockState corner = server.computeOnServer(s -> end(s).getBlockState(TANK)), across = server.computeOnServer(s -> end(s).getBlockState(TANK.offset(1, 1, 1)));
        check(corner.getValue(VacuumReceiverBlock.SHAPE) == VacuumReceiverBlock.Shape.NORTH_WEST && corner.getValue(VacuumReceiverBlock.BOTTOM)
            && !corner.getValue(VacuumReceiverBlock.TOP), "its lowest north-west block shows that part of the tank: " + corner);
        check(across.getValue(VacuumReceiverBlock.SHAPE) == VacuumReceiverBlock.Shape.SOUTH_EAST && across.getValue(VacuumReceiverBlock.TOP)
            && !across.getValue(VacuumReceiverBlock.BOTTOM), "and its top south-east block that one: " + across);
    }

    /** A full receiver, a line, a pump facing west, a line into the tank's top south-east block: east to west. */
    private void pumped(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos into = TANK.offset(1, 1, 1), pump = into.east(2), source = into.east(4);
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            pipes(end, into.east(), pump.east());
            end.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.WEST));
            receiver(end, source, 80);
            turn(end, pump, -256);
        });
        context.waitTicks(5);
        float before = server.computeOnServer(s -> receiver(s, TANK).pressure());

        // Act
        context.waitTicks(60);

        // Assert
        float moved = server.computeOnServer(s -> receiver(s, TANK).pressure()) - before;
        float left = server.computeOnServer(s -> receiver(s, source).pressure());
        check(moved > 1.8F && moved < 2.2F, "a pump at 256 RPM fills the tank through a line on a block that is not its controller, 2 in 3 seconds: " + moved);
        check(Math.abs(left + moved + before - 80) < 0.01F, "and nothing is lost on the way: " + left + " + " + (before + moved));
        Set<Float> atms = server.computeOnServer(s -> each(s, TANK, 2, 2, receiver -> receiver.atm()));
        check(atms.size() == 1 && atms.iterator().next() < -0.02F, "every block of the tank shows the same atm: " + atms);

        // Act
        server.runOnServer(s -> turn(end(s), pump, 0));
        context.waitTicks(5);
    }

    /** An empty receiver, and a full one put on top of it. */
    private void settles(ClientGameTestContext context, TestServerContext server) {
        // Act
        server.runOnServer(s -> {
            receiver(end(s), JOIN, 0);
            receiver(end(s), JOIN.above(), 80);
        });
        context.waitTicks(25);

        // Assert
        Set<Float> atms = server.computeOnServer(s -> each(s, JOIN, 1, 2, receiver -> receiver.atm()));
        check(atms.equals(Set.of(-5F)), "a full and an empty receiver joined settle in between, at -5 atm: " + atms);
        Set<Integer> needles = server.computeOnServer(s -> each(s, JOIN, 1, 2, receiver -> receiver.getBlockState().getValue(VacuumReceiverBlock.ATM)));
        check(needles.equals(Set.of(5)), "and their needles show 5: " + needles);
    }

    /** A 2x2x2 tank at -6 atm loses its top south-east block, then its controller. */
    private void mined(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> box(end(s), MINED, 2, 2, 48));
        context.waitTicks(5);

        // Act
        float part = server.computeOnServer(s -> stored(mine(end(s), MINED.offset(1, 1, 1))));
        context.waitTicks(5);

        // Assert
        check(part == 48, "a block mined from a 2x2x2 tank at -6 atm takes an eighth of what it holds: " + part);
        Set<Float> atms = server.computeOnServer(s -> each(s, MINED, 2, 2, receiver -> receiver.atm()));
        check(atms.equals(Set.of(-6F)), "and the rest stays at -6 atm: " + atms);

        // Act
        float controller = server.computeOnServer(s -> stored(mine(end(s), MINED)));
        context.waitTicks(5);

        // Assert
        check(controller == 48, "so does its controller, mined: " + controller);
        atms = server.computeOnServer(s -> each(s, MINED, 2, 2, receiver -> receiver.atm()));
        check(atms.equals(Set.of(-6F)), "and the rest still pulls -6 atm: " + atms);
    }

    /** A 1x1x3 tank at -6 atm loses its middle block. */
    private void split(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> box(end(s), SPLIT, 1, 3, 48));
        context.waitTicks(5);
        int height = server.computeOnServer(s -> receiver(s, SPLIT).getHeight());

        // Act
        server.runOnServer(s -> mine(end(s), SPLIT.above()));
        context.waitTicks(5);

        // Assert
        check(height == 3, "three stacked receivers make one tank: " + height);
        float top = server.computeOnServer(s -> receiver(s, SPLIT.above(2)).atm()), bottom = server.computeOnServer(s -> receiver(s, SPLIT).atm());
        check(top == -6 && bottom == -6, "split in two, each part keeps -6 atm: " + top + ", " + bottom);
    }

    /** A line that reaches both blocks of a full 1x1x2 tank, and an empty receiver. */
    private void countedOnce(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            box(end(s), TWICE, 1, 2, 80);
            receiver(end(s), TWICE.east(2), 0);
            pipes(end(s), TWICE.east(), TWICE.above().east());
        });
        context.waitTicks(5);

        // Act
        LineRun run = server.computeOnServer(s -> LineRun.of(end(s), TWICE.east()));
        float atm = server.computeOnServer(s -> run.atm(end(s)));

        // Assert
        check(run.holders().size() == 3, "a line reaches both blocks of a tank and a lone receiver: " + run.holders());
        check(Math.abs(atm + 160F / 24) < 0.01F, "it counts the tank once: 160 in size 24 is -6.7 atm: " + atm);
    }

    /** A pump beside the middle of a 1x1x3 tank, with a line from its top and bottom to the tank's top and bottom blocks. */
    private void loop(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos pump = LOOP.above().east(), cog = pump.north(), motor = cog.below();
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            box(end, LOOP, 1, 3, 40);
            pipes(end, pump.below(), pump.above());
            end.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.UP));
            end.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
            end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(128);
        });

        // Act
        context.waitTicks(40);

        // Assert
        float speed = server.computeOnServer(s -> ((VacuumPumpBlockEntity) end(s).getBlockEntity(pump)).getSpeed());
        int[] reached = server.computeOnServer(s -> new int[] {LineRun.of(end(s), pump.below()).holders().size(), LineRun.of(end(s), pump.above()).holders().size()});
        check(speed != 0 && reached[0] == 1 && reached[1] == 1, "a turned pump reaches the same tank at both ends: " + speed + " RPM, "
            + reached[0] + " and " + reached[1]);
        int frost = server.computeOnServer(s -> end(s).getBlockState(pump).getValue(Frost.LEVEL));
        float pressure = server.computeOnServer(s -> receiver(s, LOOP).pressure());
        check(frost == 0 && pressure == 120, "and moves nothing from the tank into itself: " + pressure + ", frost " + frost);
    }

    /** A rope pulley over a full 1x1x2 tank lowers it and pulls it up again. It touches only the top block. */
    private void lifted(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos tank = PULLEY.below(2), motor = PULLEY.east();
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            box(end, tank, 1, 2, 80);
            end.setBlockAndUpdate(PULLEY, block("create:rope_pulley").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        });
        context.waitTicks(5);

        // Act
        server.runOnServer(s -> ((CreativeMotorBlockEntity) end(s).getBlockEntity(motor)).generatedSpeed.setValue(-64));
        context.waitTicks(20);

        // Assert
        int taken = server.computeOnServer(s -> hangs(s) == null ? 0 : hangs(s).getContraption().getBlocks().size());
        boolean gone = server.computeOnServer(s -> end(s).getBlockState(tank).isAir() && end(s).getBlockState(tank.above()).isAir());
        check(taken == 2 && gone, "a rope pulley over a tank takes the whole tank: " + taken + " blocks");

        // Act
        server.runOnServer(s -> ((CreativeMotorBlockEntity) end(s).getBlockEntity(motor)).generatedSpeed.setValue(64));
        for (int i = 0; i < 200 && server.computeOnServer(s -> hangs(s) != null); i++)
            context.waitTicks(1);
        context.waitTicks(10);

        // Assert
        String back = server.computeOnServer(s -> end(s).getBlockEntity(tank) instanceof VacuumReceiverBlockEntity receiver
            ? receiver.getHeight() + " high, " + receiver.pressure() + " in " + receiver.size() : "nothing");
        check(back.equals("2 high, 160.0 in 16.0"), "set down again it is one tank with all it held: " + back);
    }

    /** A 2x2x3 tank at -6 atm that a bearing picks up, turns a quarter and sets down on its side. */
    private void turned(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            box(end(s), TURNED, 2, 3, 48);
            end(s).setBlockAndUpdate(TURNED.west(), block("create:mechanical_bearing").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        });
        context.waitTicks(5);

        // Act
        int taken = server.computeOnServer(s -> {
            MechanicalBearingBlockEntity bearing = (MechanicalBearingBlockEntity) end(s).getBlockEntity(TURNED.west());
            bearing.assemble();
            ControlledContraptionEntity turning = bearing.getMovedContraption();
            turning.setAngle(90);
            bearing.disassemble();
            return turning.getContraption().getBlocks().size();
        });
        context.waitTicks(10);

        // Assert
        List<VacuumReceiverBlockEntity> parts = server.computeOnServer(s -> BlockPos.betweenClosedStream(TURNED.offset(-4, -4, -4), TURNED.offset(4, 4, 4))
            .map(end(s)::getBlockEntity).filter(VacuumReceiverBlockEntity.class::isInstance).map(VacuumReceiverBlockEntity.class::cast).toList());
        boolean lies = server.computeOnServer(s -> parts.stream().map(part -> part.getBlockPos().getY()).distinct().count() == 2);
        check(taken == 12 && parts.size() == 12 && lies, "a contraption sets a 2x2x3 tank down on its side: " + taken + " taken, " + parts.size() + " set down");
        List<Float> atms = server.computeOnServer(s -> parts.stream().map(VacuumReceiverBlockEntity::atm).distinct().toList());
        check(atms.equals(List.of(-6F)), "and every block of it still pulls -6 atm: " + atms);
    }

    /** A tank and a lung whose chunk was just saved. */
    private void saves(TestServerContext server) {
        // Arrange
        server.runOnServer(s -> end(s).setBlockAndUpdate(TURNED.west(3), PressureBlocks.VOID_LUNG.defaultBlockState()));

        // Act & Assert
        for (BlockPos at : List.of(TANK, TURNED.west(3))) {
            boolean[] unsaved = server.computeOnServer(s -> {
                PressureHolder holder = PressureHolder.at(end(s), at);
                LevelChunk chunk = end(s).getChunkAt(at);
                chunk.tryMarkSaved();
                holder.fill(Held.BOTTOM, 1, false);
                boolean filled = chunk.isUnsaved();
                chunk.tryMarkSaved();
                holder.drain(1);
                return new boolean[] {filled, chunk.isUnsaved()};
            });
            check(unsaved[0] && unsaved[1], "what goes in and out is saved, at " + at.toShortString() + ": " + unsaved[0] + ", " + unsaved[1]);
        }
    }

    /** A full 1x1x2 tank whose lowest block goes as a contraption takes it: its block entity first. */
    private void orphaned(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> box(end(s), ORPHAN, 1, 2, 80));
        context.waitTicks(5);

        // Act
        server.runOnServer(s -> {
            end(s).removeBlockEntity(ORPHAN);
            end(s).setBlock(ORPHAN, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        });
        context.waitTicks(5);

        // Assert
        float size = server.computeOnServer(s -> receiver(s, ORPHAN.above()).size());
        float taken = server.computeOnServer(s -> receiver(s, ORPHAN.above()).fill(Held.BOTTOM, 1, false));
        check(size == 8 && taken == 1, "a block whose tank lost its lowest block without notice is a tank of its own again: size " + size + ", takes " + taken);
        BlockState alone = server.computeOnServer(s -> end(s).getBlockState(ORPHAN.above()));
        check(alone.getValue(VacuumReceiverBlock.SHAPE) == VacuumReceiverBlock.Shape.SINGLE && alone.getValue(VacuumReceiverBlock.BOTTOM), "and looks like one: " + alone);
    }

    /** A 2x2x3 tank at -4 atm, a lone receiver at -6 and a 3x3x3 tank at -8, lit from the front. */
    private void looks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            box(end, SHOT, 2, 3, 32);
            receiver(end, SHOT.east(3), 48);
            box(end, SHOT.east(5), 3, 3, 64);
            for (int x = -1; x <= 9; x += 2)
                for (int y = 0; y <= 3; y += 3)
                    end.setBlockAndUpdate(SHOT.offset(x, y, -2), Blocks.LIGHT.defaultBlockState());
        });
        context.waitTicks(40);

        // Act & Assert
        context.takeScreenshot(TestScreenshotOptions.of("receiver_tank").disableCounterPrefix());
        List<String> goggles = context.computeOnClient(client -> {
            List<Component> lines = new ArrayList<>();
            if (client.level.getBlockEntity(SHOT.offset(1, 2, 1)) instanceof VacuumReceiverBlockEntity receiver)
                new ReceiverGoggles(receiver).addToGoggleTooltip(lines, false);
            return lines.stream().map(line -> line.getString().strip()).toList();
        });
        check(goggles.contains("Pressure: -4.0 atm") && goggles.contains("Tank: 2x2x3"),
            "goggles on a tank's top block show the tank's atm and its size: " + goggles);
        List<String> lone = context.computeOnClient(client -> {
            List<Component> lines = new ArrayList<>();
            if (client.level.getBlockEntity(SHOT.east(3)) instanceof VacuumReceiverBlockEntity receiver)
                new ReceiverGoggles(receiver).addToGoggleTooltip(lines, false);
            return lines.stream().map(line -> line.getString().strip()).toList();
        });
        check(lone.size() == 2, "and on a lone receiver only its atm: " + lone);
    }

    private void frosts(ClientGameTestContext context) {
        // Act
        List<String> wrong = context.computeOnClient(client -> {
            List<String> states = new ArrayList<>();
            for (BlockState state : PressureBlocks.VACUUM_RECEIVER.getStateDefinition().getPossibleStates()) {
                boolean frosts = state.getValue(VacuumReceiverBlock.BOTTOM) && state.getValue(VacuumReceiverBlock.SHAPE) != VacuumReceiverBlock.Shape.MIDDLE;
                int level = frosts ? (state.getValue(VacuumReceiverBlock.ATM) + 2) / 3 : 0;
                Set<String> worn = sheets(client, state);
                if (!worn.equals(Set.of("block/vacuum_receiver" + (level == 0 ? "" : "_frost_" + level))) && !(worn.isEmpty() && hidden(state)))
                    states.add(state + " wears " + worn);
            }
            return states;
        });

        // Assert
        check(wrong.isEmpty(), "the foot of a tank frosts over a level every 3 atm, the rest never: " + wrong.size() + " wrong, " + wrong.stream().limit(3).toList());
    }

    /** Whether it is inside a tank, with no side of its own to show. */
    private static boolean hidden(BlockState state) {
        return state.getValue(VacuumReceiverBlock.SHAPE) == VacuumReceiverBlock.Shape.MIDDLE && !state.getValue(VacuumReceiverBlock.TOP)
            && !state.getValue(VacuumReceiverBlock.BOTTOM);
    }

    /** The texture sheets that state's model wears. */
    private static Set<String> sheets(Minecraft client, BlockState state) {
        List<BlockStateModelPart> parts = new ArrayList<>();
        client.getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(0), parts);
        Set<String> sheets = new HashSet<>();
        for (BlockStateModelPart part : parts) {
            for (Direction side : Direction.values())
                part.getQuads(side).forEach(quad -> sheets.add(quad.materialInfo().sprite().contents().name().getPath()));
            part.getQuads(null).forEach(quad -> sheets.add(quad.materialInfo().sprite().contents().name().getPath()));
        }
        return sheets;
    }

    private void reloaded(ClientGameTestContext context, TestServerContext server, float saved) {
        // Act
        context.waitTicks(60);

        // Assert
        int[] tank = server.computeOnServer(s -> new int[] {receiver(s, TANK).getWidth(), receiver(s, TANK).getHeight(),
            receiver(s, SHOT).getWidth(), receiver(s, SHOT).getHeight()});
        check(tank[0] == 2 && tank[1] == 2 && tank[2] == 2 && tank[3] == 3, "saved and opened again, the tanks are still 2x2x2 and 2x2x3: "
            + tank[0] + "x" + tank[1] + ", " + tank[2] + "x" + tank[3]);
        float pressure = server.computeOnServer(s -> receiver(s, TANK).pressure());
        check(Math.abs(pressure - saved) < 0.001F, "and still hold what they held: " + pressure + " of " + saved);
        Set<Float> sizes = server.computeOnServer(s -> each(s, TANK, 2, 2, receiver -> receiver.size()));
        check(sizes.equals(Set.of(64F)), "every block of it still passes on to the whole tank: " + sizes);
        List<String> across = server.computeOnServer(s -> BlockPos.betweenClosedStream(ACROSS, ACROSS.offset(1, 1, 1)).map(at -> end(s).getBlockEntity(at)
            instanceof VacuumReceiverBlockEntity receiver ? receiver.atm() + " in " + receiver.size() : "nothing").distinct().toList());
        check(across.equals(List.of("-4.0 in 64.0")), "and so does every block of a tank across two chunks, still at -4 atm: " + across);
    }

    /** A square of receivers so wide and so high, from its north-west corner up, each brought with so much pressure. */
    private static void box(ServerLevel end, BlockPos corner, int width, int height, float pressure) {
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                for (int z = 0; z < width; z++)
                    receiver(end, corner.offset(x, y, z), pressure);
    }

    /** What each receiver of such a box says, every value once. */
    private static <T extends Comparable<T>> Set<T> each(MinecraftServer server, BlockPos corner, int width, int height,
        Function<VacuumReceiverBlockEntity, T> what) {
        Set<T> seen = new TreeSet<>();
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                for (int z = 0; z < width; z++)
                    if (end(server).getBlockEntity(corner.offset(x, y, z)) instanceof VacuumReceiverBlockEntity receiver)
                        seen.add(what.apply(receiver));
        return seen;
    }

    /** Breaks the block as a player does: the block goes first, then its drops come from its block entity. */
    private static List<ItemStack> mine(ServerLevel end, BlockPos at) {
        BlockState state = end.getBlockState(at);
        BlockEntity entity = end.getBlockEntity(at);
        end.removeBlock(at, false);
        return Block.getDrops(state, end, at, entity);
    }

    private static float stored(List<ItemStack> drops) {
        return drops.isEmpty() ? -1 : drops.getFirst().getOrDefault(ElsewhereDataComponents.STORED_PRESSURE, 0F);
    }

    private static void receiver(ServerLevel end, BlockPos at, float pressure) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
        ItemStack carried = new ItemStack(PressureBlocks.VACUUM_RECEIVER);
        if (pressure > 0)
            carried.set(ElsewhereDataComponents.STORED_PRESSURE, pressure);
        end.getBlockEntity(at).applyComponentsFromItemStack(carried);
    }

    private static VacuumReceiverBlockEntity receiver(MinecraftServer server, BlockPos at) {
        return (VacuumReceiverBlockEntity) end(server).getBlockEntity(at);
    }

    private static AbstractContraptionEntity hangs(MinecraftServer server) {
        return end(server).getBlockEntity(PULLEY) instanceof PulleyBlockEntity rope
            && rope.getAttachedContraption() instanceof AbstractContraptionEntity hanging && !hanging.isRemoved() ? hanging : null;
    }

    private static ServerLevel end(MinecraftServer server) {
        return server.getLevel(Level.END);
    }

    private static void pipes(ServerLevel end, BlockPos... at) {
        for (BlockPos pipe : at)
            end.setBlockAndUpdate(pipe, PressureBlocks.VACUUM_LINE.defaultBlockState());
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
