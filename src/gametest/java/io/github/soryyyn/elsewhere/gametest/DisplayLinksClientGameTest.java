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
import io.github.soryyyn.elsewhere.depths.pressure.FootValveBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlock;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereDisplaySources;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Display Links at the top of a rig read how hard its line, pump and tank pull, how deep its Foot Valve hangs, and where the gondola on a
 * Rope Pulley is. They show it on a Display Board, Nixie Tubes, a sign and a Lectern. Screenshots: display_links, display_link_screen.
 */
public class DisplayLinksClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos LINE = new BlockPos(497, 40, -2), PUMP = LINE.above(), TANK = PUMP.above(), VALVE = LINE.atY(-41);
    private static final BlockPos PULLEY = new BlockPos(503, 43, -2), BOARD = new BlockPos(498, 41, 0);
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
            follows(context, server);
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
        for (int i = 0; i < 600 && !server.computeOnServer(s -> end(s).isPositionEntityTicking(LINE) && end(s).isPositionEntityTicking(PULLEY.east(16))); i++)
            context.waitTicks(1);
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            for (BlockPos floor : BlockPos.betweenClosed(495, 38, -3, 505, 38, 3))
                if (!floor.equals(LINE.atY(38)) && !floor.equals(PULLEY.atY(38)))
                    end.setBlockAndUpdate(floor, DepthsBlocks.HULL_CASING.defaultBlockState());
            for (BlockPos piece : BlockPos.betweenClosed(VALVE.above(), LINE))
                end.setBlock(piece, PressureBlocks.VACUUM_LINE.defaultBlockState().setValue(PipeBlock.UP, true).setValue(PipeBlock.DOWN, true), Block.UPDATE_CLIENTS);
            end.setBlockAndUpdate(VALVE, PressureBlocks.FOOT_VALVE.defaultBlockState());
            end.setBlockAndUpdate(PUMP, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.UP));
            end.setBlockAndUpdate(TANK, PressureBlocks.VACUUM_TANK.defaultBlockState());
            end.setBlockAndUpdate(TANK.above(), PressureBlocks.VACUUM_TANK.defaultBlockState());
            for (int i = 0; i < 6; i++)
                RigClientGameTest.use(player(s), LINE, new ItemStack(DepthsItems.LITTORITE_CABLE));

            end.setBlockAndUpdate(PULLEY, AllBlocks.ROPE_PULLEY.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            end.setBlockAndUpdate(PULLEY.below(), DepthsBlocks.DRIFTSTONE.defaultBlockState());
            use(player(s), PULLEY, DepthsItems.LITTORITE_CABLE);
            motor(end, PULLEY.east(), Direction.WEST, 0);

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
            tank = server.computeOnServer(s -> DisplaySource.getAll(end(s), TANK)), pulley = server.computeOnServer(s -> DisplaySource.getAll(end(s), PULLEY));

        // Assert
        check(line.equals(List.of(ElsewhereDisplaySources.VACUUM, ElsewhereDisplaySources.VACUUM_LEFT, ElsewhereDisplaySources.DEPTH)),
            "a Vacuum Line can show how strong its vacuum is, how much is left and how deep it goes: " + names(line));
        check(pump.equals(List.of(ElsewhereDisplaySources.VACUUM, ElsewhereDisplaySources.VACUUM_LEFT)) && tank.equals(pump),
            "a Vacuum Pump and a Vacuum Tank how strong and how much: " + names(pump) + names(tank));
        check(pulley.equals(List.of(ElsewhereDisplaySources.DEPTH)), "and a Rope Pulley how deep what hangs on it is: " + names(pulley));
    }

    private void reads(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ((PressureHolder) end(s).getBlockEntity(TANK)).fill(5, 80, false);
            ((PressureHolder) end(s).getBlockEntity(MOUTH)).vessel().held().add(5, 2.5F);
            // so high up a valve takes minutes to fill
            ((FootValveBlockEntity) end(s).getBlockEntity(VALVE)).held().add(1, 1.7F);
        });

        // Act
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            link(end, TANK.above(), Direction.WEST, ElsewhereDisplaySources.VACUUM, BOARD, 0, "Tank");
            link(end, TANK.above(), Direction.EAST, ElsewhereDisplaySources.VACUUM_LEFT, SIGN, 0, "Left");
            link(end, LINE, Direction.SOUTH, ElsewhereDisplaySources.VACUUM, BOARD, 1, "Line");
            link(end, LINE, Direction.WEST, ElsewhereDisplaySources.DEPTH, BOARD, 2, "Valve y");
            link(end, PULLEY, Direction.UP, ElsewhereDisplaySources.DEPTH, BOARD, 3, "Gondola y");
            link(end, PUMP, Direction.WEST, ElsewhereDisplaySources.VACUUM, TUBES, 0, "");
            link(end, LINE, Direction.EAST, ElsewhereDisplaySources.DEPTH, SIGN, 1, "Valve");
            link(end, PULLEY, Direction.WEST, ElsewhereDisplaySources.DEPTH, LECTERN, 0, "");
            link(end, MOUTH, Direction.SOUTH, ElsewhereDisplaySources.VACUUM, SIGN, 2, "Low");
            link(end, MOUTH.above(), Direction.SOUTH, ElsewhereDisplaySources.VACUUM, SIGN, 3, "High");
        });
        context.waitTicks(READ);

        // Assert
        List<String> board = board(server);
        check(board.equals(List.of("Tank 5", "Line 1", "Valve y -41", "Gondola y 42")), "the Display Board shows all four: " + board);
        String tubes = server.computeOnServer(s -> ((NixieTubeBlockEntity) end(s).getBlockEntity(TUBES)).getFullText().getString());
        check(tubes.equals("1"), "Nixie Tubes show what the pump pumps from: " + tubes);
        List<String> sign = server.computeOnServer(s -> ((SignBlockEntity) end(s).getBlockEntity(SIGN)).getText(SignTextSlot.FRONT).getMessages(false).stream()
            .map(Component::getString).toList());
        check(sign.getFirst().equals("Left 50%"), "and of a tank with 80 of 160 that half is left: " + sign);
        check(sign.get(1).equals("Valve -41"), "a sign shows how deep the valve hangs: " + sign);
        check(sign.get(2).equals("Low 5") && sign.get(3).equals("High 5"), "every block of an Intake's mouth shows what the whole mouth has: " + sign);
        check(lectern(server).equals("42"), "a book on a Lectern where the gondola is: " + lectern(server));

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
        check(board(server).get(1).equals("Line 1"), "closing the link's screen changes nothing: " + board(server));
    }

    private void follows(ClientGameTestContext context, TestServerContext server) {
        // Act
        server.runOnServer(s -> speed(end(s), PULLEY.east(), -128));
        context.waitTicks(100);
        int moving = Integer.parseInt(lectern(server));
        server.runOnServer(s -> speed(end(s), PULLEY.east(), 0));
        context.waitTicks(READ + 10);

        // Assert
        int hangs = server.computeOnServer(s -> {
            for (int y = PULLEY.getY(); y > -120; y--)
                if (end(s).getBlockState(PULLEY.atY(y)).is(DepthsBlocks.DRIFTSTONE))
                    return y;
            return 999;
        });
        check(moving < PULLEY.getY() - 5 && moving >= hangs, "on its way down the reading follows the gondola: y " + moving);
        check(lectern(server).equals(Integer.toString(hangs)) && board(server).get(3).equals("Gondola y " + hangs),
            "stopped, it is the y level of the block that hangs there, " + hangs + ": " + lectern(server) + ", " + board(server).get(3));

        // Act
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of("display_links").withSize(1280, 720).disableCounterPrefix());
        server.runOnServer(s -> end(s).setBlockAndUpdate(LINE.atY(-10), Blocks.AIR.defaultBlockState()));
        context.waitTicks(READ);

        // Assert
        List<String> board = board(server);
        check(board.get(1).equals("Line 0") && board.get(2).equals("Valve y -9"), "a line that is cut has no vacuum, and ends at the cut: " + board);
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
            .map(line -> line.getSections().stream().map(section -> section.getText().getString()).collect(Collectors.joining())).toList());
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

    private static void use(ServerPlayer player, BlockPos on, Item item) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(on), Direction.UP, on, false)));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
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
