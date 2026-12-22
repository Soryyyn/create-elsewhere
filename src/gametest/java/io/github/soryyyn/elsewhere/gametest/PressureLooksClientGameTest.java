package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.flywheel.api.backend.BackendManager;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressorBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The pressure machines at work in one row, west to east: an engine on a tank, a pump that draws from the tank for a
 * Decompressor over a Basin, a condenser over a burner and lungs at 0, -5, -8 and -10 atm. Screenshots (pressure_*) of the
 * row and of each machine with Flywheel, one without, and in pressure_film_* four turns of the engine, two strokes of the
 * Decompressor and the condenser, a tick a picture.
 */
public class PressureLooksClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos ROW = new BlockPos(0, -59, 0);
    private static final BlockPos ENGINE = ROW.west(2), TANK = ROW.offset(-1, 0, -1), PUMP = ROW.east(2), DECOMPRESSOR = ROW.offset(5, 2, 0);
    private static final BlockPos CONDENSER = ROW.offset(7, 1, 0), LUNGS = ROW.offset(9, 0, 0);
    private static final Vec3 FROM = new Vec3(3.4, 3.2, 7.2), TO = new Vec3(3.2, 0.9, 0);
    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            TestServerContext server = singleplayer.getServer();
            server.runOnServer(s -> build(s.overworld(), s.getPlayerList().getPlayers().getFirst()));
            context.waitTicks(20);
            server.runOnServer(s -> ((VacuumReceiverBlockEntity) s.overworld().getBlockEntity(TANK)).fill(8 * 10 * VacuumReceiverBlockEntity.SIZE,
                false));
            context.waitTicks(60);
            atWork(context, server);
            pictures(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Pressure looks failed: " + failures);
    }

    private static void build(ServerLevel level, ServerPlayer player) {
        for (BlockPos floor : BlockPos.betweenClosed(ROW.offset(-10, -1, -6), ROW.offset(20, -1, 12)))
            level.setBlock(floor, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (BlockPos part : BlockPos.betweenClosed(TANK, TANK.offset(1, 1, 1)))
            level.setBlockAndUpdate(part, PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
        put(level, ENGINE, PressureBlocks.ATMOSPHERIC_ENGINE, Direction.WEST);
        level.setBlockAndUpdate(ENGINE.west(), block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(ENGINE.west(2), block("create:flywheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));

        for (BlockPos line : List.of(PUMP.west(), PUMP.east(), PUMP.offset(1, 1, 0), PUMP.offset(1, 2, 0), PUMP.offset(2, 2, 0)))
            level.setBlockAndUpdate(line, PressureBlocks.VACUUM_LINE.defaultBlockState());
        level.setBlockAndUpdate(PUMP, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
        turn(level, PUMP);

        level.setBlockAndUpdate(DECOMPRESSOR.below(2), block("create:basin").defaultBlockState());
        ((BasinBlockEntity) level.getBlockEntity(DECOMPRESSOR.below(2))).itemCapability.setItem(0, new ItemStack(Items.ENDER_PEARL, 9));
        level.setBlockAndUpdate(DECOMPRESSOR, PressureMachines.DECOMPRESSOR.defaultBlockState());
        ((DecompressorBlockEntity) level.getBlockEntity(DECOMPRESSOR)).fill(10, false);

        level.setBlockAndUpdate(CONDENSER.below(), block("create:blaze_burner").defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL,
            HeatLevel.KINDLED));
        ((BlazeBurnerBlockEntity) level.getBlockEntity(CONDENSER.below())).isCreative = true;
        level.setBlockAndUpdate(CONDENSER, PressureMachines.CONDENSER.defaultBlockState());
        ((CondenserBlockEntity) level.getBlockEntity(CONDENSER)).addPotion(PotionContents.createItemStack(Items.POTION, Potions.SLOW_FALLING));

        float[] pressures = {0, 5, 8, 10};
        for (int i = 0; i < pressures.length; i++) {
            BlockPos lung = LUNGS.offset(i % 2, i / 2, 0);
            level.setBlockAndUpdate(lung, PressureBlocks.VOID_LUNG.defaultBlockState());
            ItemStack carried = new ItemStack(PressureBlocks.VOID_LUNG);
            carried.set(ElsewhereDataComponents.LUNG_PRESSURE, pressures[i]);
            level.getBlockEntity(lung).applyComponentsFromItemStack(carried);
        }
        player.setGameMode(GameType.CREATIVE);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private void atWork(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        int lowered = 0;

        // Act
        for (int tick = 0; tick < 100; tick++) {
            lowered += server.computeOnServer(s -> ((DecompressorBlockEntity) s.overworld().getBlockEntity(DECOMPRESSOR)).working()) ? 1 : 0;
            context.waitTick();
        }

        // Assert
        float speed = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.overworld().getBlockEntity(ENGINE)).getSpeed());
        check(Math.abs(speed) == AtmosphericEngineBlockEntity.SPEED, "the engine runs on the tank: " + speed);
        check(server.computeOnServer(s -> s.overworld().getBlockState(CONDENSER).getValue(CondenserBlock.COOKING)), "the condenser cooks");
        check(lowered > 60, "the pump keeps the Decompressor pulling most of a stroke: " + lowered + " of 100 ticks");
    }

    private void pictures(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            for (String command : List.of("gamemode spectator @a", "time set noon", "gamerule advance_time false"))
                s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), command);
        });
        context.waitTicks(5);
        context.runOnClient(mc -> {
            mc.gui.hud.toggle();
            mc.gui.hud.getChat().clearMessages(true);
        });
        check(BackendManager.isBackendOn(), "Flywheel draws the first pictures");
        shot(context, server, "pressure_row", FROM, TO);
        shot(context, server, "pressure_engine", new Vec3(-2.6, 1.9, 2.9), new Vec3(-1.6, 0.6, 0.4));
        shot(context, server, "pressure_pump", new Vec3(2.9, 1.7, 2.6), new Vec3(2.6, 0.5, 0.4));
        shot(context, server, "pressure_condenser", new Vec3(7.2, 2.4, 2.7), new Vec3(7.5, 1.3, 0.5));
        shot(context, server, "pressure_lungs", new Vec3(10, 1.4, 3.2), new Vec3(10, 1, 0.5));

        film(context, server, "engine", 75, new Vec3(-2, 1.35, 2.1), new Vec3(-1.65, 0.45, 0.5));
        film(context, server, "decompressor", 210, new Vec3(4.4, 2.3, 3), new Vec3(5.4, 1.5, 0.5));
        film(context, server, "condenser", 60, new Vec3(7.2, 2.4, 2.7), new Vec3(7.5, 1.3, 0.5));

        context.runOnClient(mc -> mc.player.connection.sendCommand("flywheel backend flywheel:off"));
        context.waitTicks(20);
        check(!BackendManager.isBackendOn(), "the block entity renderers draw the last one");
        shot(context, server, "pressure_plain", FROM, TO);
    }

    /** A picture a tick, which taking the picture waits for: pressure_film_NAME_000 and so on. */
    private static void film(ClientGameTestContext context, TestServerContext server, String name, int ticks, Vec3 eye, Vec3 target) {
        look(server, eye, target);
        context.waitTicks(20);
        for (int i = 0; i < ticks; i++)
            context.takeScreenshot(TestScreenshotOptions.of("pressure_film_%s_%03d".formatted(name, i)).withSize(1280, 720).disableCounterPrefix());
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

    /** Turns the pump through a cogwheel behind it and a shaft to a motor behind the condenser's burner. */
    private static void turn(ServerLevel level, BlockPos pump) {
        BlockPos cog = pump.north();
        level.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        for (int i = 1; i <= 4; i++)
            level.setBlockAndUpdate(cog.east(i), block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        BlockPos motor = cog.east(5);
        put(level, motor, block("create:creative_motor"), Direction.WEST);
        ((CreativeMotorBlockEntity) level.getBlockEntity(motor)).generatedSpeed.setValue(128);
    }

    private static void put(ServerLevel level, BlockPos at, Block block, Direction facing) {
        level.setBlockAndUpdate(at, block.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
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
