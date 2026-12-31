package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.api.behaviour.display.DisplaySource;
import com.zurrtum.create.client.content.redstone.displayLink.DisplayLinkScreen;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.zurrtum.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.zurrtum.create.content.trains.display.FlapDisplayBlock;
import com.zurrtum.create.content.trains.display.FlapDisplayBlockEntity;
import com.zurrtum.create.content.trains.display.FlapDisplaySection;
import io.github.soryyyn.elsewhere.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.pressure.intake.IntakeBlock;
import io.github.soryyyn.elsewhere.registry.ElsewhereDisplaySources;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.slf4j.Logger;

/**
 * Display Links over a Void Tap read how strong the vacuum in its line, pump and tank is and how much is left, and show it on a Display
 * Board, Nixie Tubes, a sign and a Lectern. Screenshots: display_links, display_link_screen.
 */
public class DisplayLinksClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos LINE = new BlockPos(497, 40, -2), PUMP = LINE.above(), TANK = PUMP.above(), TAP = LINE.atY(5);
    private static final BlockPos BOARD = new BlockPos(498, 41, 0);
    private static final BlockPos TUBES = new BlockPos(498, 39, 2), SIGN = new BlockPos(502, 39, 2), LECTERN = new BlockPos(504, 39, 2);
    private static final BlockPos MOUTH = new BlockPos(495, 39, 1);
    private static final int WIDE = 5, READ = 25;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamemode creative @a", "effect give @a minecraft:night_vision infinite 0 true", "elsewhere weather clear 900"))
                server.runCommand(command);
            build(context, server);
            sources(server);
            reads(context, server);
            cut(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Display Links test failed: " + failures);
    }

    private void build(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            end.setBlockAndUpdate(new BlockPos(500, 41, 9), Blocks.BARRIER.defaultBlockState());
            player(s).teleportTo(end, 500.5, 42, 9.5, Set.of(), 180, 14, true);
        });
        for (int i = 0; i < 600 && !server.computeOnServer(s -> end(s).isPositionEntityTicking(LINE) && end(s).isPositionEntityTicking(BOARD.east(21))); i++)
            context.waitTicks(1);
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            for (BlockPos floor : BlockPos.betweenClosed(495, 38, -3, 505, 38, 3))
                if (!floor.equals(LINE.atY(38)))
                    end.setBlockAndUpdate(floor, PressureBlocks.HULL_CASING.defaultBlockState());
            for (BlockPos piece : BlockPos.betweenClosed(TAP.above(), LINE))
                end.setBlock(piece, PressureBlocks.VACUUM_LINE.defaultBlockState().setValue(PipeBlock.UP, true).setValue(PipeBlock.DOWN, true), Block.UPDATE_CLIENTS);
            VoidTapClientGameTest.empty(end, TAP);
            end.setBlockAndUpdate(TAP, PressureBlocks.VOID_TAP.defaultBlockState());
            end.setBlockAndUpdate(PUMP, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.UP));
            end.setBlockAndUpdate(TANK, PressureBlocks.VACUUM_TANK.defaultBlockState());
            end.setBlockAndUpdate(TANK.above(), PressureBlocks.VACUUM_TANK.defaultBlockState());
            BlockState board = AllBlocks.DISPLAY_BOARD.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
            for (int x = 0; x < WIDE; x++) {
                end.setBlock(BOARD.east(x), board.setValue(FlapDisplayBlock.DOWN, true), Block.UPDATE_CLIENTS);
                end.setBlock(BOARD.east(x).below(), board.setValue(FlapDisplayBlock.UP, true), Block.UPDATE_CLIENTS);
            }
            end.setBlockAndUpdate(BOARD.east(WIDE), AllBlocks.COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            motor(end, BOARD.east(WIDE).north(), Direction.SOUTH, 64);
            for (int x = 0; x < 3; x++)
                end.setBlockAndUpdate(TUBES.east(x), AllBlocks.NIXIE_TUBE.white().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
            for (BlockPos mouth : List.of(MOUTH, MOUTH.above()))
                end.setBlockAndUpdate(mouth, PressureMachines.INTAKE.defaultBlockState().setValue(IntakeBlock.FACING, Direction.WEST));
            end.setBlockAndUpdate(SIGN, Blocks.OAK_SIGN.defaultBlockState());
            end.setBlockAndUpdate(LECTERN, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH));
            LecternBlock.tryPlaceBook(player(s), end, LECTERN, end.getBlockState(LECTERN), new ItemStack(Items.WRITABLE_BOOK));
        });
        context.waitTicks(60);
    }

    private void sources(TestServerContext server) {
        // Act
        List<DisplaySource> line = server.computeOnServer(s -> DisplaySource.getAll(end(s), LINE)), pump = server.computeOnServer(s -> DisplaySource.getAll(end(s), PUMP)),
            tank = server.computeOnServer(s -> DisplaySource.getAll(end(s), TANK));

        // Assert
        check(line.equals(List.of(ElsewhereDisplaySources.VACUUM, ElsewhereDisplaySources.VACUUM_LEFT)) && pump.equals(line) && tank.equals(line),
            "a Vacuum Line, a Vacuum Pump and a Vacuum Tank can show how strong their vacuum is and how much is left: " + names(line) + names(pump) + names(tank));
    }

    private void reads(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ((PressureHolder) end(s).getBlockEntity(TANK)).fill(5, 80, false);
            ((PressureHolder) end(s).getBlockEntity(MOUTH)).vessel().held().add(5, 2.5F);
        });

        // Act
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            link(end, TANK.above(), Direction.WEST, ElsewhereDisplaySources.VACUUM, BOARD, 0, "Tank");
            link(end, TANK.above(), Direction.EAST, ElsewhereDisplaySources.VACUUM_LEFT, SIGN, 0, "Left");
            link(end, LINE, Direction.SOUTH, ElsewhereDisplaySources.VACUUM, BOARD, 1, "Line");
            link(end, PUMP, Direction.WEST, ElsewhereDisplaySources.VACUUM, TUBES, 0, "");
            link(end, TANK, Direction.WEST, ElsewhereDisplaySources.VACUUM_LEFT, LECTERN, 0, "");
            link(end, MOUTH, Direction.SOUTH, ElsewhereDisplaySources.VACUUM, SIGN, 1, "Low");
            link(end, MOUTH.above(), Direction.SOUTH, ElsewhereDisplaySources.VACUUM, SIGN, 2, "High");
        });
        context.waitTicks(READ);

        // Assert
        List<String> board = board(server);
        check(board.subList(0, 2).equals(List.of("Tank 5", "Line 10")), "the Display Board shows both: " + board);
        String tubes = server.computeOnServer(s -> ((NixieTubeBlockEntity) end(s).getBlockEntity(TUBES)).getFullText().getString());
        check(tubes.equals("10"), "Nixie Tubes show what the pump pumps from: " + tubes);
        List<String> sign = server.computeOnServer(s -> ((SignBlockEntity) end(s).getBlockEntity(SIGN)).getText(SignTextSlot.FRONT).getMessages(false).stream()
            .map(Component::getString).toList());
        check(sign.getFirst().equals("Left 50%"), "and of a tank with 80 of 160 that half is left: " + sign);
        check(sign.get(1).equals("Low 5") && sign.get(2).equals("High 5"), "every block of an Intake's mouth shows what the whole mouth has: " + sign);
        check(lectern(server).equals("50%"), "and a book on a Lectern: " + lectern(server));

        // Act
        context.runOnClient(mc -> {
            mc.gui.toastManager().clear();
            mc.gui.hud.getChat().clearMessages(false);
        });
        context.runOnClient(mc -> mc.gui.setScreen(new DisplayLinkScreen((DisplayLinkBlockEntity) mc.level.getBlockEntity(LINE.south()))));
        context.waitTicks(5);
        context.takeScreenshot(TestScreenshotOptions.of("display_link_screen").disableCounterPrefix());
        context.runOnClient(mc -> mc.gui.screen().onClose());
        context.waitTicks(READ);

        // Assert
        check(board(server).get(1).equals("Line 10"), "closing the link's screen changes nothing: " + board(server));
    }

    private void cut(ClientGameTestContext context, TestServerContext server) {
        // Act
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of("display_links").withSize(1280, 720).disableCounterPrefix());
        server.runOnServer(s -> end(s).setBlockAndUpdate(LINE.atY(20), Blocks.AIR.defaultBlockState()));
        context.waitTicks(READ);

        // Assert
        List<String> board = board(server);
        check(board.get(1).equals("Line 0"), "a line that is cut has no vacuum: " + board);
        check(board.getFirst().equals("Tank 5"), "the tank stays as it was: " + board);
    }

    private static void link(ServerLevel end, BlockPos from, Direction side, DisplaySource source, BlockPos to, int line, String label) {
        BlockPos at = from.relative(side);
        end.setBlockAndUpdate(at, AllBlocks.DISPLAY_LINK.defaultBlockState().setValue(BlockStateProperties.FACING, side));
        DisplayLinkBlockEntity link = (DisplayLinkBlockEntity) end.getBlockEntity(at);
        link.target(to);
        link.targetLine = line;
        link.activeSource = source;
        link.getSourceConfig().putString("Label", label);
        link.updateGatheredData();
    }

    private static List<String> board(TestServerContext server) {
        return server.computeOnServer(s -> ((FlapDisplayBlockEntity) end(s).getBlockEntity(BOARD)).getLines().stream()
            .map(line -> line.getSections().stream().map(FlapDisplaySection::getText).filter(Objects::nonNull).map(Component::getString).collect(Collectors.joining())).toList());
    }

    private static String lectern(TestServerContext server) {
        return server.computeOnServer(s -> ((LecternBlockEntity) end(s).getBlockEntity(LECTERN)).getBook().get(DataComponents.WRITTEN_BOOK_CONTENT)
            .pages().getFirst().raw().getString());
    }

    private static List<String> names(List<DisplaySource> sources) {
        return sources.stream().map(source -> source.getName().getString()).toList();
    }

    private static void motor(ServerLevel end, BlockPos at, Direction to, int rpm) {
        end.setBlockAndUpdate(at, AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, to));
        speed(end, at, rpm);
    }

    private static void speed(ServerLevel end, BlockPos motor, int rpm) {
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
    }

    private static ServerLevel end(net.minecraft.server.MinecraftServer server) {
        return server.getLevel(Level.END);
    }

    private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
