package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllHandle;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.AssemblyException;
import com.zurrtum.create.content.contraptions.elevator.ElevatorColumn;
import com.zurrtum.create.content.contraptions.elevator.ElevatorContraption;
import com.zurrtum.create.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyContraption;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.infrastructure.packet.c2s.SuperGlueSelectionPacket;
import io.github.soryyyn.elsewhere.depths.CrystalRopeItem;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** From an island, an Umbrite Rope reaches the bottom of the void and comes back up, past the 384 blocks at which Create's ropes end. */
public class RopeReachClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int BOTTOM = -512, FLOOR = -500, LONG = 450;
    private static final BlockPos PULLEY = new BlockPos(600, 60, 40), LIFT = new BlockPos(600, 60, 48), CARRIED = new BlockPos(600, 60, 56);
    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        TestWorldSave save;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamemode spectator @a"))
                server.runCommand(command);
            watch(server, PULLEY.getY());
            context.waitTicks(40);
            for (BlockPos pulley : List.of(PULLEY, LIFT, CARRIED))
                server.runCommand("execute in minecraft:the_end run fill %d -512 %d %d 64 %d air".formatted(pulley.getX() - 2, pulley.getZ() - 2,
                    pulley.getX() + 2, pulley.getZ() + 2));
            carried(server);
            down(context, server);
            save = singleplayer.getWorldSave();
        }
        try (TestSingleplayerContext reopened = save.open()) {
            up(context, reopened.getServer());
        }
        if (!failures.isEmpty())
            throw new AssertionError("Rope reach test failed: " + failures);
    }

    /** What a contraption takes along when a pulley with its rope out is part of it. */
    private void carried(TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            pulley(end, CARRIED);
            for (int i = 1; i < LONG; i++)
                end.setBlock(CARRIED.below(i), AllBlocks.ROPE.defaultBlockState(), 2);
            end.setBlock(CARRIED.below(LONG), AllBlocks.PULLEY_MAGNET.defaultBlockState(), 2);
            end.setBlock(CARRIED.below(LONG + 1), DepthsBlocks.DRIFTSTONE.defaultBlockState(), 2);
        });

        // Act
        int blocks = server.computeOnServer(s -> {
            PulleyContraption contraption = new PulleyContraption(0);
            try {
                contraption.assemble(end(s), CARRIED);
            } catch (AssemblyException e) {
                return -1;
            }
            return contraption.getBlocks().size();
        });

        // Assert
        check(blocks == LONG + 2, "a pulley on a gondola takes all " + LONG + " blocks of its rope along and what hangs on it: " + blocks);
    }

    private void down(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            pulley(end, PULLEY);
            end.setBlockAndUpdate(PULLEY.below(), DepthsBlocks.DRIFTSTONE.defaultBlockState());
            end.setBlockAndUpdate(LIFT, AllBlocks.ELEVATOR_PULLEY.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
            ((CrystalRopeItem.Holder) end.getBlockEntity(LIFT)).create_elsewhere$rope(new ItemStack(DepthsItems.UMBRITE_ROPE));
            end.setBlockAndUpdate(LIFT.below(2), DepthsBlocks.DRIFTSTONE.defaultBlockState());
            BlockState contact = AllBlocks.REDSTONE_CONTACT.defaultBlockState();
            end.setBlockAndUpdate(LIFT.below(3), contact.setValue(BlockStateProperties.FACING, Direction.WEST));
            for (int y : new int[] {LIFT.getY() - 3, FLOOR})
                end.setBlockAndUpdate(LIFT.west().atY(y), contact.setValue(BlockStateProperties.FACING, Direction.EAST));
            glue(s.getPlayerList().getPlayers().getFirst(), LIFT.below(2), LIFT.below(3), ElsewhereItems.ABYSSAL_GLUE);
            turn(end, PULLEY, -256);
            turn(end, LIFT, 256);
        });
        context.waitTicks(5);

        // Act
        server.runOnServer(s -> lift(s).clicked());
        context.waitTicks(5);
        boolean served = server.computeOnServer(s -> {
            if (!(lift(s).getAttachedContraption() instanceof AbstractContraptionEntity cabin) || !(cabin.getContraption() instanceof ElevatorContraption elevator))
                return false;
            ElevatorColumn column = ElevatorColumn.get(end(s), elevator.getGlobalColumn());
            column.target(FLOOR);
            column.markDirty();
            return !elevator.isTargetUnreachable(FLOOR);
        });
        for (int i = 0; i < 100 && !server.computeOnServer(s -> hangsAt(s, PULLEY) <= BOTTOM && hangsAt(s, LIFT) < FLOOR + 2); i++)
            context.waitTicks(20);
        double deepest = server.computeOnServer(s -> hangsAt(s, PULLEY)), cabin = server.computeOnServer(s -> hangsAt(s, LIFT));

        // Assert
        LOGGER.info("ROPE hangs at {}, the cabin at {}", deepest, cabin);
        check(deepest == BOTTOM, "from y " + PULLEY.getY() + " an Umbrite Rope reaches the bottom: " + deepest);
        check(served, "an Elevator Pulley with one serves a floor at y " + FLOOR);
        check(Math.abs(cabin - FLOOR - 1) < 0.1, "and its cabin gets there: " + cabin);
        check(server.computeOnServer(s -> CrystalRopeItem.longest(s.overworld(), 384)) == 384, "out of the End Create's limit stays");
        int seen = context.computeOnClient(mc -> mc.getBlockEntityRenderDispatcher().getRenderer(mc.level.getBlockEntity(PULLEY)).getViewDistance());
        check(seen >= PULLEY.getY() - BOTTOM, "the rope is drawn all the way without Flywheel too: " + seen);

        watch(server, BOTTOM + 8);
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of("rope_at_the_bottom").disableCounterPrefix());
        check(context.computeOnClient(mc -> mc.level.getBlockState(PULLEY.atY(BOTTOM)).is(DepthsBlocks.DRIFTSTONE)
            && mc.level.getBlockState(PULLEY.atY(BOTTOM + 1)).is(AllBlocks.PULLEY_MAGNET)), "who is down there sees what hangs on the rope");
        check(context.computeOnClient(mc -> !mc.level.getEntitiesOfClass(AbstractContraptionEntity.class, new AABB(LIFT.atY(FLOOR)).inflate(3)).isEmpty()),
            "and the lift's cabin");
        watch(server, PULLEY.getY());
        context.waitTicks(5);
    }

    private void up(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        context.waitTicks(60);
        double deepest = server.computeOnServer(s -> hangsAt(s, PULLEY)), cabin = server.computeOnServer(s -> hangsAt(s, LIFT));

        // Act
        server.runOnServer(s -> turn(end(s), PULLEY, 256));
        for (int i = 0; i < 100 && !server.computeOnServer(s -> end(s).getBlockState(PULLEY.below()).is(DepthsBlocks.DRIFTSTONE)); i++)
            context.waitTicks(20);

        // Assert
        check(deepest == BOTTOM, "saved and opened again, it still hangs at the bottom: " + deepest);
        check(Math.abs(cabin - FLOOR - 1) < 0.1, "and the cabin still waits at its floor: " + cabin);
        check(server.computeOnServer(s -> end(s).getBlockState(PULLEY.below()).is(DepthsBlocks.DRIFTSTONE)), "and comes all the way back up");
        int left = server.computeOnServer(s -> {
            int ropes = 0;
            for (int y = BOTTOM; y < PULLEY.getY() - 1; y++)
                if (!end(s).getBlockState(PULLEY.atY(y)).isAir())
                    ropes++;
            return ropes;
        });
        check(left == 0, "and leaves no rope behind: " + left);
    }

    private static ServerLevel end(MinecraftServer server) {
        return server.getLevel(Level.END);
    }

    private static ElevatorPulleyBlockEntity lift(MinecraftServer server) {
        return (ElevatorPulleyBlockEntity) end(server).getBlockEntity(LIFT);
    }

    private static void pulley(ServerLevel end, BlockPos pos) {
        end.setBlockAndUpdate(pos, AllBlocks.ROPE_PULLEY.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        ((CrystalRopeItem.Holder) end.getBlockEntity(pos)).create_elsewhere$rope(new ItemStack(DepthsItems.UMBRITE_ROPE));
    }

    private static void turn(ServerLevel end, BlockPos pulley, int rpm) {
        BlockPos motor = pulley.east();
        if (!end.getBlockState(motor).is(AllBlocks.CREATIVE_MOTOR))
            end.setBlockAndUpdate(motor, AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
    }

    /** Where what hangs on it is: while it moves, and once it is set down at the end of its rope. */
    private static double hangsAt(MinecraftServer server, BlockPos pulley) {
        if (!(end(server).getBlockEntity(pulley) instanceof PulleyBlockEntity rope))
            return Double.NaN;
        if (rope.getAttachedContraption() != null)
            return rope.getAttachedContraption().getY();
        BlockPos hangs = pulley.below(Math.round(rope.offset) + 1);
        return end(server).getBlockState(hangs).is(DepthsBlocks.DRIFTSTONE) ? hangs.getY() : Double.NaN;
    }

    private static void watch(TestServerContext server, double y) {
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst()
            .teleportTo(end(s), PULLEY.getX() - 5.5, y, PULLEY.getZ() - 3.5, Set.of(), -55, -15, true));
    }

    private static void glue(ServerPlayer player, BlockPos from, BlockPos to, Item glue) {
        Vec3 stood = player.position();
        player.setPos(Vec3.atCenterOf(to));
        player.setGameMode(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(glue));
        AllHandle.onSuperGlueSelection(player.connection, new SuperGlueSelectionPacket(from, to));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setGameMode(GameType.SPECTATOR);
        player.setPos(stood);
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
