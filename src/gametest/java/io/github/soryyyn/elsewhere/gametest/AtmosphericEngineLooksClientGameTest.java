package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.flywheel.api.backend.BackendManager;
import com.zurrtum.create.content.kinetics.simpleRelays.ShaftBlock;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlock.Look;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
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
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The three looks of the Atmospheric Engine side by side, each on a full lung with a shaft in front, together round one
 * receiver, and standing still to the front, up, down and to the side. A click with an empty hand shows the next look and
 * does not stop the engine. Screenshots (engine_*) with Flywheel and one without, and in engine_frame_* four turns of the
 * shaft, a tick a picture.
 */
public class AtmosphericEngineLooksClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos ROW = new BlockPos(0, -59, 0);
    /** Ticks in four turns at 64 RPM. */
    private static final int FRAMES = 75;
    /** The row as a player in front of it sees it. */
    private static final Vec3 FROM = new Vec3(0.9, 1.75, 3.4), TO = new Vec3(2.2, 0.4, 0.6);
    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            TestServerContext server = singleplayer.getServer();
            server.runOnServer(s -> build(s.overworld(), s.getPlayerList().getPlayers().getFirst()));
            context.waitTicks(80);
            switched(context, server);
            pictures(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Atmospheric engine looks failed: " + failures);
    }

    private static BlockPos at(Look look) {
        return ROW.east(look.ordinal() * 2);
    }

    private static void build(ServerLevel level, ServerPlayer player) {
        for (BlockPos floor : BlockPos.betweenClosed(ROW.offset(-34, -1, -8), ROW.offset(14, -1, 12)))
            level.setBlock(floor, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (Look look : Look.values()) {
            lung(level, at(look).north(), 10);
            engine(level, at(look), look, Direction.SOUTH);
            shaft(level, at(look).south(), Direction.Axis.Z);

            BlockPos still = at(look).west(30);
            engine(level, still, look, Direction.SOUTH);
            engine(level, still.above(2), look, Direction.WEST);
            lung(level, still.east(), 0);
            engine(level, still.offset(1, 1, 0), look, Direction.UP);
            engine(level, still.offset(1, 3, 0), look, Direction.DOWN);
            lung(level, still.offset(1, 4, 0), 0);
        }
        BlockPos receiver = ROW.west(11);
        level.setBlockAndUpdate(receiver, PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
        ItemStack full = new ItemStack(PressureBlocks.VACUUM_RECEIVER);
        full.set(ElsewhereDataComponents.STORED_PRESSURE, 80F);
        level.getBlockEntity(receiver).applyComponentsFromItemStack(full);
        for (Look look : Look.values()) {
            Direction side = List.of(Direction.SOUTH, Direction.EAST, Direction.WEST).get(look.ordinal());
            engine(level, receiver.relative(side), look, side);
            shaft(level, receiver.relative(side, 2), side.getAxis());
        }
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private void switched(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos at = ROW.west(4);
        server.runOnServer(s -> {
            lung(s.overworld(), at.north(), 10);
            engine(s.overworld(), at, Look.PISTON, Direction.SOUTH);
        });
        context.waitTicks(40);

        // Act
        List<Look> looks = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            server.runOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                player.gameMode.useItemOn(player, s.overworld(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            });
            context.waitTicks(5);
            looks.add(server.computeOnServer(s -> s.overworld().getBlockState(at).getValue(AtmosphericEngineBlock.LOOK)));
        }

        // Assert
        check(looks.equals(List.of(Look.BELLOWS, Look.TURBINE, Look.PISTON)), "a click with an empty hand shows the next look: " + looks);
        float speed = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.overworld().getBlockEntity(at)).getSpeed());
        check(Math.abs(speed) == AtmosphericEngineBlockEntity.SPEED, "and the engine runs on: " + speed);
        server.runOnServer(s -> {
            s.overworld().removeBlock(at, false);
            s.overworld().removeBlock(at.north(), false);
        });
    }

    private void pictures(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            for (String command : List.of("gamemode spectator @a", "time set noon", "gamerule advance_time false"))
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), command);
        });
        context.runOnClient(mc -> mc.gui.hud.toggle());
        check(BackendManager.isBackendOn(), "Flywheel draws the first pictures");
        shot(context, server, "engine_looks", FROM, TO);
        for (Look look : Look.values())
            shot(context, server, "engine_" + look.getSerializedName(), new Vec3(look.ordinal() * 2 - 0.7, 1.35, 2.1),
                new Vec3(look.ordinal() * 2 + 0.5, 0.45, 0.6));
        shot(context, server, "engine_looks_still", new Vec3(-27.6, 2.6, 4.6), new Vec3(-27, 2.3, 0.5));
        shot(context, server, "engine_looks_build", new Vec3(-8.7, 2.1, 3.1), new Vec3(-10.2, 0.4, 0.8));

        look(server, FROM, TO);
        context.waitTicks(20);
        for (int i = 0; i < FRAMES; i++) {
            context.takeScreenshot(TestScreenshotOptions.of("engine_frame_%03d".formatted(i)).withSize(1280, 720).disableCounterPrefix());
            context.waitTick();
        }

        context.runOnClient(mc -> mc.player.connection.sendCommand("flywheel backend flywheel:off"));
        context.waitTicks(20);
        check(!BackendManager.isBackendOn(), "the block entity renderer draws the last one");
        shot(context, server, "engine_looks_plain", FROM, TO);
    }

    /** Puts the player's eye at {@code eye}, looking at {@code target}, both beside ROW. */
    private static void look(TestServerContext server, Vec3 eye, Vec3 target) {
        Vec3 to = target.subtract(eye), feet = Vec3.atLowerCornerOf(ROW).add(eye).subtract(0, 1.62, 0);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch,
            true));
    }

    private static void shot(ClientGameTestContext context, TestServerContext server, String name, Vec3 eye, Vec3 target) {
        look(server, eye, target);
        context.waitTicks(15);
        context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 720).disableCounterPrefix());
    }

    private static void engine(ServerLevel level, BlockPos at, Look look, Direction facing) {
        level.setBlockAndUpdate(at, PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, facing)
            .setValue(AtmosphericEngineBlock.LOOK, look));
    }

    private static void shaft(ServerLevel level, BlockPos at, Direction.Axis axis) {
        level.setBlockAndUpdate(at, BuiltInRegistries.BLOCK.getValue(Identifier.parse("create:shaft")).defaultBlockState().setValue(ShaftBlock.AXIS, axis));
    }

    private static void lung(ServerLevel level, BlockPos at, float pressure) {
        level.setBlockAndUpdate(at, PressureBlocks.VOID_LUNG.defaultBlockState());
        ItemStack carried = new ItemStack(PressureBlocks.VOID_LUNG);
        carried.set(ElsewhereDataComponents.LUNG_PRESSURE, pressure);
        level.getBlockEntity(at).applyComponentsFromItemStack(carried);
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
