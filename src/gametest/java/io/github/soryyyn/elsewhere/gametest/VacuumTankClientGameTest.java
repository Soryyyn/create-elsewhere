package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.ControlledContraptionEntity;
import com.zurrtum.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.TankGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.Liquid;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import org.slf4j.Logger;

/**
 * Vacuum Tanks side by side join into one: 2x2x2 makes one of size 64, a pump fills it through any of its
 * blocks, a full and an empty one become one that is half full, those with vacuum of different strength stay apart, a mined block takes its
 * share and stacks only once it is empty, a tank that splits is as full as before in each part, and the tank is still there after the world
 * is saved and opened again. A line or pump that reaches a tank twice counts it once, a rope pulley takes a whole tank, a tank a
 * contraption turned on its side keeps its vacuum in every block, what lines change in a tank or lung is saved, and a tank that lost its
 * lowest block without notice comes together again. A creative one never runs empty and joins only its own kind. Takes a screenshot of a
 * 2x2x3 tank, a lone tank with two creative ones on it and a 3x3x3 tank (vacuum_tanks), and of what goggles show of a tank that a
 * condenser filled (goggles_condenser), one from the bottom of the void (goggles_bottom) and a chamber that gets too strong vacuum
 * (goggles_too_strong).
 */
public class VacuumTankClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Above the void, where nothing fills by itself. */
    private static final BlockPos TANK = new BlockPos(3400, 10, 0), JOIN = TANK.south(6), MINED = TANK.south(10), SPLIT = JOIN.east(6),
        SHOT = TANK.east(20);
    private static final BlockPos TWICE = JOIN.east(10), LOOP = MINED.east(10), ORPHAN = MINED.east(6), PULLEY = new BlockPos(3416, 18, 6),
        TURNED = TANK.offset(-6, 0, 6), ACROSS = new BlockPos(3407, 10, -8), CREATIVE = TANK.offset(-6, 0, -8),
        STACKS = TANK.offset(-6, 0, 10), APART = TANK.offset(2, 0, -8), CORNER = APART.south(3), SEEN = TANK.offset(19, 0, 9);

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
            apart(context, server);
            mined(context, server);
            stacks(context, server);
            split(context, server);
            countedOnce(context, server);
            loop(context, server);
            lifted(context, server);
            turned(context, server);
            saves(server);
            orphaned(context, server);
            creative(context, server);
            looks(context, server);
            bars(context, server);
            goggles(context, server);
            server.runOnServer(s -> box(end(s), ACROSS, 2, 2, 32));
            context.waitTicks(5);
            saved = server.computeOnServer(s -> tank(s, TANK).amount());
            save = singleplayer.getWorldSave();
        }
        try (TestSingleplayerContext reopened = save.open()) {
            reloaded(context, reopened.getServer(), saved);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Vacuum tank test failed: " + failures);
    }

    private void joins(ClientGameTestContext context, TestServerContext server) {
        // Act
        server.runOnServer(s -> box(end(s), TANK, 2, 2, 0));
        context.waitTicks(5);

        // Assert
        Set<Float> sizes = server.computeOnServer(s -> each(s, TANK, 2, 2, block -> block.size()));
        check(sizes.equals(Set.of(64F)), "2x2x2 blocks make one tank of size 64, on every block of it: " + sizes);
        int[] tank = server.computeOnServer(s -> new int[] {tank(s, TANK).getWidth(), tank(s, TANK).getHeight()});
        check(tank[0] == 2 && tank[1] == 2, "held by its lowest north-west block: " + tank[0] + " wide, " + tank[1] + " high");
        BlockState corner = server.computeOnServer(s -> end(s).getBlockState(TANK)), across = server.computeOnServer(s -> end(s).getBlockState(TANK.offset(1, 1, 1)));
        check(corner.getValue(VacuumTankBlock.SHAPE) == VacuumTankBlock.Shape.NORTH_WEST && corner.getValue(VacuumTankBlock.BOTTOM)
            && !corner.getValue(VacuumTankBlock.TOP), "its lowest north-west block shows that part of the tank: " + corner);
        check(across.getValue(VacuumTankBlock.SHAPE) == VacuumTankBlock.Shape.SOUTH_EAST && across.getValue(VacuumTankBlock.TOP)
            && !across.getValue(VacuumTankBlock.BOTTOM), "and its top south-east block that one: " + across);
    }

    /** A full tank, a line, a pump facing west, a line into the tank's top south-east block: east to west. */
    private void pumped(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos into = TANK.offset(1, 1, 1), pump = into.east(2), source = into.east(4);
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            pipes(end, into.east(), pump.east());
            end.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.WEST));
            tank(end, source, 80);
            turn(end, pump, -256);
        });
        context.waitTicks(5);
        float before = server.computeOnServer(s -> tank(s, TANK).amount());

        // Act
        context.waitTicks(60);

        // Assert
        float moved = server.computeOnServer(s -> tank(s, TANK).amount()) - before;
        float left = server.computeOnServer(s -> tank(s, source).amount());
        check(moved > 1.8F && moved < 2.2F, "a pump at 256 RPM fills the tank through a line on a block that is not its controller, 2 in 3 seconds: " + moved);
        check(Math.abs(left + moved + before - 80) < 0.01F, "and nothing is lost on the way: " + left + " + " + (before + moved));
        Set<Float> full = server.computeOnServer(s -> each(s, TANK, 2, 2, block -> block.full()));
        check(full.size() == 1 && full.iterator().next() > 0.002F, "every block of the tank is as full as the others: " + full);

        // Act
        server.runOnServer(s -> turn(end(s), pump, 0));
        context.waitTicks(5);
    }

    /** An empty tank, and a full one put on top of it. */
    private void settles(ClientGameTestContext context, TestServerContext server) {
        // Act
        server.runOnServer(s -> {
            tank(end(s), JOIN, 0);
            tank(end(s), JOIN.above(), 80);
        });
        context.waitTicks(25);

        // Assert
        Set<String> held = server.computeOnServer(s -> each(s, JOIN, 1, 2, VacuumTankClientGameTest::says));
        check(held.equals(Set.of("50% of strength 10")), "a full and an empty tank joined are one that is half full, as strong as before: " + held);
        Set<Integer> needles = server.computeOnServer(s -> each(s, JOIN, 1, 2, block -> block.getBlockState().getValue(VacuumTankBlock.DIAL)));
        check(needles.equals(Set.of(5)), "and their needles show 5: " + needles);
    }

    /** A tank at strength 1 on one at strength 10, and four tanks in a square, one of them of another strength. */
    private void apart(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            tank(end(s), APART, 10, 40);
            tank(end(s), APART.above(), 1, 40);
            box(end(s), CORNER, 2, 1, 40);
            tank(end(s), CORNER.offset(1, 0, 1), 3, 40);
        });

        // Act
        context.waitTicks(25);
        List<String> stacked = server.computeOnServer(s -> List.of(says(tank(s, APART)), says(tank(s, APART.above()))));
        int height = server.computeOnServer(s -> tank(s, APART).getHeight());
        List<String> square = server.computeOnServer(s -> List.of(says(tank(s, CORNER)), says(tank(s, CORNER.offset(1, 0, 1)))));
        int width = server.computeOnServer(s -> tank(s, CORNER).getWidth());
        server.runOnServer(s -> {
            tank(s, APART.above()).drain(40);
            tank(end(s), APART.above(2), 0);
        });
        context.waitTicks(25);
        int joined = server.computeOnServer(s -> tank(s, APART).getHeight());
        Set<String> all = server.computeOnServer(s -> each(s, APART, 1, 3, VacuumTankClientGameTest::says));

        // Assert
        check(height == 1 && stacked.equals(List.of("50% of strength 10", "50% of strength 1")), "tanks with vacuum of different strength don't join, each keeps its own: "
            + height + " high, " + stacked);
        check(width == 1 && square.equals(List.of("50% of strength 10", "50% of strength 3")), "nor do four in a square with one that differs: " + width + " wide, " + square);
        check(joined == 3 && all.equals(Set.of("17% of strength 10")), "once that one is empty, they join when another is placed on it: " + joined + " high, " + all);
    }

    /** A 2x2x2 tank at strength 6, 60% full, loses its top south-east block, then its controller. */
    private void mined(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> box(end(s), MINED, 2, 2, 6, 48));
        context.waitTicks(5);

        // Act
        Held.Stored part = server.computeOnServer(s -> stored(mine(end(s), MINED.offset(1, 1, 1))));
        context.waitTicks(5);

        // Assert
        check(new Held.Stored(6, 48).equals(part), "a block mined from a 2x2x2 tank takes an eighth of what it holds, at its strength: " + part);
        Set<String> rest = server.computeOnServer(s -> each(s, MINED, 2, 2, VacuumTankClientGameTest::says));
        check(rest.equals(Set.of("60% of strength 6")), "and the rest stays as full: " + rest);

        // Act
        Held.Stored controller = server.computeOnServer(s -> stored(mine(end(s), MINED)));
        context.waitTicks(5);

        // Assert
        check(new Held.Stored(6, 48).equals(controller), "so does its controller, mined: " + controller);
        rest = server.computeOnServer(s -> each(s, MINED, 2, 2, VacuumTankClientGameTest::says));
        check(rest.equals(Set.of("60% of strength 6")), "and the rest is still as full: " + rest);
    }

    /** A full tank is mined, placed again, emptied and mined again. */
    private void stacks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        ItemStack plain = new ItemStack(PressureBlocks.VACUUM_TANK);
        server.runOnServer(s -> tank(end(s), STACKS, 80));
        context.waitTicks(5);

        // Act
        ItemStack full = server.computeOnServer(s -> mine(end(s), STACKS).getFirst());
        server.runOnServer(s -> {
            end(s).setBlockAndUpdate(STACKS, PressureBlocks.VACUUM_TANK.defaultBlockState());
            end(s).getBlockEntity(STACKS).applyComponentsFromItemStack(full);
        });
        context.waitTicks(5);
        float placed = server.computeOnServer(s -> tank(s, STACKS).amount());
        server.runOnServer(s -> tank(s, STACKS).held().clear());
        ItemStack empty = server.computeOnServer(s -> mine(end(s), STACKS).getFirst());

        // Assert
        check(new Held.Stored(10, 80).equals(stored(List.of(full))) && full.getMaxStackSize() == 1, "a tank that holds something does not stack: " + full + ", up to " + full.getMaxStackSize());
        check(placed == 80 && empty.getMaxStackSize() == 64 && ItemStack.isSameItemSameComponents(empty, plain),
            "placed, emptied and mined again it stacks with new ones: " + placed + ", " + empty.getComponentsPatch());
    }

    /** New tanks, some that hold something, and a canister, in the hotbar. */
    private void bars(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        ItemStack plain = new ItemStack(PressureBlocks.VACUUM_TANK), creative = new ItemStack(PressureBlocks.CREATIVE_VACUUM_TANK);
        List<ItemStack> filled = Stream.of(1F, 20F, 40F, 80F).map(amount -> {
            ItemStack tank = plain.copy();
            tank.set(ElsewhereDataComponents.STORED_VACUUM, new Held.Stored(10, amount));
            return tank;
        }).toList();
        ItemStack canister = new ItemStack(PressureBlocks.VACUUM_CANISTER);
        canister.set(ElsewhereDataComponents.STORED_VACUUM, new Held.Stored(10, 20));

        // Act
        List<Integer> widths = filled.stream().map(ItemStack::getBarWidth).toList();
        server.runOnServer(s -> {
            List<ItemStack> all = new ArrayList<>(filled);
            all.addAll(List.of(plain, creative, canister));
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.setGameMode(GameType.CREATIVE);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            for (int slot = 0; slot < all.size(); slot++)
                player.getInventory().setItem(slot, all.get(slot).copy());
        });
        context.waitTicks(5);
        Hud.shot(context, "vacuum_tank_bars");
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.getInventory().clearContent();
            player.setGameMode(GameType.SPECTATOR);
        });

        // Assert
        check(widths.equals(List.of(1, 3, 7, 13)) && filled.stream().allMatch(ItemStack::isBarVisible), "a bar shows how full a tank is: " + widths);
        check(!plain.isBarVisible() && !creative.isBarVisible(), "an empty one has none, nor has a creative one");
        check(canister.isBarVisible() && canister.getBarWidth() == 7, "a canister has the same: " + canister.getBarWidth());
    }

    /** A 1x1x3 tank at strength 6, 60% full, loses its middle block. */
    private void split(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> box(end(s), SPLIT, 1, 3, 6, 48));
        context.waitTicks(5);
        int height = server.computeOnServer(s -> tank(s, SPLIT).getHeight());

        // Act
        server.runOnServer(s -> mine(end(s), SPLIT.above()));
        context.waitTicks(5);

        // Assert
        check(height == 3, "three stacked blocks make one tank: " + height);
        List<String> parts = server.computeOnServer(s -> List.of(says(tank(s, SPLIT.above(2))), says(tank(s, SPLIT))));
        check(parts.equals(List.of("60% of strength 6", "60% of strength 6")), "split in two, each part is as full and as strong as before: " + parts);
    }

    /** A line that reaches both blocks of a full 1x1x2 tank, and an empty tank. */
    private void countedOnce(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            box(end(s), TWICE, 1, 2, 80);
            tank(end(s), TWICE.east(2), 0);
            pipes(end(s), TWICE.east(), TWICE.above().east());
        });
        context.waitTicks(5);

        // Act
        LineRun run = server.computeOnServer(s -> LineRun.of(end(s), TWICE.east()));
        float full = server.computeOnServer(s -> run.full(end(s)));

        // Assert
        check(run.holders().size() == 3, "a line reaches both blocks of a tank and a lone tank: " + run.holders());
        check(Math.abs(full - 2 / 3F) < 0.001F, "it counts the tank once: 160 of 240 is two thirds: " + full);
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
        float pressure = server.computeOnServer(s -> tank(s, LOOP).amount());
        check(pressure == 120, "and moves nothing from the tank into itself: " + pressure);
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
        String back = server.computeOnServer(s -> end(s).getBlockEntity(tank) instanceof VacuumTankBlockEntity block
            ? block.getHeight() + " high, " + block.amount() + " in " + block.size() : "nothing");
        check(back.equals("2 high, 160.0 in 16.0"), "set down again it is one tank with all it held: " + back);
    }

    /** A 2x2x3 tank at strength 6, 60% full, that a bearing picks up, turns a quarter and sets down on its side. */
    private void turned(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            box(end(s), TURNED, 2, 3, 6, 48);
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
        List<VacuumTankBlockEntity> parts = server.computeOnServer(s -> BlockPos.betweenClosedStream(TURNED.offset(-4, -4, -4), TURNED.offset(4, 4, 4))
            .map(end(s)::getBlockEntity).filter(VacuumTankBlockEntity.class::isInstance).map(VacuumTankBlockEntity.class::cast).toList());
        boolean lies = server.computeOnServer(s -> parts.stream().map(part -> part.getBlockPos().getY()).distinct().count() == 2);
        check(taken == 12 && parts.size() == 12 && lies, "a contraption sets a 2x2x3 tank down on its side: " + taken + " taken, " + parts.size() + " set down");
        List<String> held = server.computeOnServer(s -> parts.stream().map(VacuumTankClientGameTest::says).distinct().toList());
        check(held.equals(List.of("60% of strength 6")), "and every block of it is as full and as strong as before: " + held);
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
        float size = server.computeOnServer(s -> tank(s, ORPHAN.above()).size());
        float taken = server.computeOnServer(s -> tank(s, ORPHAN.above()).fill(Held.BOTTOM, 1, false));
        check(size == 8 && taken == 1, "a block whose tank lost its lowest block without notice is a tank of its own again: size " + size + ", takes " + taken);
        BlockState alone = server.computeOnServer(s -> end(s).getBlockState(ORPHAN.above()));
        check(alone.getValue(VacuumTankBlock.SHAPE) == VacuumTankBlock.Shape.SINGLE && alone.getValue(VacuumTankBlock.BOTTOM), "and looks like one: " + alone);
    }

    /** Two creative tanks on top of each other: an empty normal one on them, a pump that empties them into another one, an engine at their side. */
    private void creative(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos pump = CREATIVE.east(), into = CREATIVE.east(2), above = CREATIVE.above(2), engine = CREATIVE.west();
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            for (BlockPos at : List.of(CREATIVE, CREATIVE.above()))
                end.setBlockAndUpdate(at, PressureBlocks.CREATIVE_VACUUM_TANK.defaultBlockState());
            tank(end, above, 0);
            tank(end, into, 0);
            end.setBlockAndUpdate(engine, PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
            end.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
            turn(end, pump, 256);
        });

        // Act
        context.waitTicks(100);

        // Assert
        List<String> full = server.computeOnServer(s -> List.of(says(tank(s, CREATIVE)), says(tank(s, CREATIVE.above())), "size " + tank(s, CREATIVE).size()));
        check(full.equals(List.of("100% of strength 10", "100% of strength 10", "size 16.0")), "two creative tanks are one that stays full while a pump and an engine draw from it: "
            + full);
        float moved = server.computeOnServer(s -> tank(s, into).amount());
        check(moved > 2.5F && moved < 3.5F, "a pump at 256 RPM takes as much from it as from any tank, about 3.3 in 5 seconds: " + moved);
        float speed = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) end(s).getBlockEntity(engine)).getSpeed());
        check(speed != 0, "an engine runs on it: " + speed + " RPM");
        float[] normal = server.computeOnServer(s -> new float[] {tank(s, above).amount(), tank(s, above).size()});
        check(normal[0] == 0 && normal[1] == 8, "a normal tank on it stays one of its own: " + normal[0] + " in " + normal[1]);

        // Act
        server.runOnServer(s -> turn(end(s), pump, 0));
        List<ItemStack> drops = server.computeOnServer(s -> mine(end(s), CREATIVE.above()));
        context.waitTicks(5);

        // Assert
        boolean plain = drops.size() == 1 && drops.getFirst().is(PressureBlocks.CREATIVE_VACUUM_TANK.asItem())
            && !drops.getFirst().has(ElsewhereDataComponents.STORED_VACUUM);
        String left = server.computeOnServer(s -> says(tank(s, CREATIVE)));
        check(plain && left.equals("100% of strength 10"), "mined, it drops itself and holds nothing, and the rest is still full: " + drops + ", " + left);
    }

    /** A 2x2x3 tank that is 40% full, a lone one at 60% and a 3x3x3 tank at 80%, lit from the front. */
    private void looks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            box(end, SHOT, 2, 3, 32);
            tank(end, SHOT.east(3), 48);
            box(end, SHOT.east(5), 3, 3, 64);
            for (BlockPos at : List.of(SHOT.offset(3, 1, 0), SHOT.offset(3, 2, 0)))
                end.setBlockAndUpdate(at, PressureBlocks.CREATIVE_VACUUM_TANK.defaultBlockState());
            for (int x = -1; x <= 9; x += 2)
                for (int y = 0; y <= 3; y += 3)
                    end.setBlockAndUpdate(SHOT.offset(x, y, -2), Blocks.LIGHT.defaultBlockState());
        });
        context.waitTicks(40);

        // Act & Assert
        context.takeScreenshot(TestScreenshotOptions.of("vacuum_tanks").disableCounterPrefix());
        List<String> goggles = context.computeOnClient(client -> {
            List<Component> lines = new ArrayList<>();
            if (client.level.getBlockEntity(SHOT.offset(1, 2, 1)) instanceof VacuumTankBlockEntity block)
                new TankGoggles(block).addToGoggleTooltip(lines, false);
            return lines.stream().map(line -> line.getString().strip()).toList();
        });
        check(goggles.containsAll(List.of("Vacuum: 10", "40% left", "Tank: 2x2x3")),
            "goggles on a tank's top block show how strong its vacuum is, how much is left and its size: " + goggles);
        List<String> lone = context.computeOnClient(client -> {
            List<Component> lines = new ArrayList<>();
            if (client.level.getBlockEntity(SHOT.east(3)) instanceof VacuumTankBlockEntity block)
                new TankGoggles(block).addToGoggleTooltip(lines, false);
            return lines.stream().map(line -> line.getString().strip()).toList();
        });
        check(lone.equals(List.of("Vacuum Tank:", "Vacuum: 10", "60% left")), "and on a lone tank only its vacuum: " + lone);
    }

    private void goggles(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos filled = SEEN.east(2), bottom = SEEN.east(5), chamber = SEEN.east(9);
        server.runOnServer(s -> {
            ServerLevel end = end(s);
            for (BlockPos at : BlockPos.betweenClosed(SEEN.offset(-1, -1, -1), SEEN.offset(10, -1, 4)))
                end.setBlockAndUpdate(at, Blocks.SMOOTH_STONE.defaultBlockState());
            end.setBlockAndUpdate(SEEN, PressureMachines.CONDENSER.defaultBlockState().setValue(CondenserBlock.FACING, Direction.EAST));
            Vacuums.put(end, SEEN, Liquid.WATER.strength, 20);
            tank(end, filled, 0);
            tank(end, bottom, 48);
            tank(end, chamber.west(2), 80);
            end.setBlockAndUpdate(chamber, PressureMachines.CRYSTALLIZATION_CHAMBER.defaultBlockState());
            CrystallizationChamberBlockEntity grows = (CrystallizationChamberBlockEntity) end.getBlockEntity(chamber);
            grows.water().fill(CrystallizationChamberBlockEntity.WATER);
            grows.add(new ItemStack(DepthsItems.UMBRITE_DUST));
            for (BlockPos pump : List.of(SEEN.east(), chamber.west())) {
                end.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
                turn(end, pump, 256);
            }
            s.getPlayerList().getPlayers().getFirst().setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.getDefaultInstance());
        });
        server.runCommand("gamemode creative @a");

        // Act
        context.waitTicks(640);
        shot(context, server, filled, "goggles_condenser");
        shot(context, server, bottom, "goggles_bottom");
        shot(context, server, chamber, "goggles_too_strong");
        server.runCommand("gamemode spectator @a");

        // Assert
        String condensed = server.computeOnServer(s -> says(tank(s, filled)));
        check(condensed.equals("25% of strength 1"), "a full condenser fills a quarter of a tank, with strength 1: " + condensed);
        float refused = server.computeOnServer(s -> tank(s, chamber.west(2)).amount());
        check(refused == 80, "a chamber with Umbrite Dust takes nothing of strength 10: " + refused);
    }

    /** What the player sees who stands before it with goggles on. */
    private static void shot(ClientGameTestContext context, TestServerContext server, BlockPos at, String name) {
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(end(s), at.getX() + 0.5, at.getY(), at.getZ() + 3.5, Set.of(), 180, 20, true));
        context.waitTicks(20);
        Hud.shot(context, name);
    }

    private void reloaded(ClientGameTestContext context, TestServerContext server, float saved) {
        // Act
        context.waitTicks(60);

        // Assert
        int[] tank = server.computeOnServer(s -> new int[] {tank(s, TANK).getWidth(), tank(s, TANK).getHeight(),
            tank(s, SHOT).getWidth(), tank(s, SHOT).getHeight()});
        check(tank[0] == 2 && tank[1] == 2 && tank[2] == 2 && tank[3] == 3, "saved and opened again, the tanks are still 2x2x2 and 2x2x3: "
            + tank[0] + "x" + tank[1] + ", " + tank[2] + "x" + tank[3]);
        float pressure = server.computeOnServer(s -> tank(s, TANK).amount());
        check(Math.abs(pressure - saved) < 0.001F, "and still hold what they held: " + pressure + " of " + saved);
        Set<Float> sizes = server.computeOnServer(s -> each(s, TANK, 2, 2, block -> block.size()));
        check(sizes.equals(Set.of(64F)), "every block of it still passes on to the whole tank: " + sizes);
        List<String> across = server.computeOnServer(s -> BlockPos.betweenClosedStream(ACROSS, ACROSS.offset(1, 1, 1)).map(at -> end(s).getBlockEntity(at)
            instanceof VacuumTankBlockEntity block ? says(block) + " in " + block.size() : "nothing").distinct().toList());
        check(across.equals(List.of("40% of strength 10 in 64.0")), "and so does every block of a tank across two chunks, still as full: " + across);
    }

    /** A tank so wide and so high, from its north-west corner up, each brought with so much vacuum from the bottom of the void. */
    private static void box(ServerLevel end, BlockPos corner, int width, int height, float amount) {
        box(end, corner, width, height, Held.BOTTOM, amount);
    }

    private static void box(ServerLevel end, BlockPos corner, int width, int height, int strength, float amount) {
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                for (int z = 0; z < width; z++)
                    tank(end, corner.offset(x, y, z), strength, amount);
    }

    /** What each block of such a tank says, every value once. */
    private static <T extends Comparable<T>> Set<T> each(MinecraftServer server, BlockPos corner, int width, int height,
        Function<VacuumTankBlockEntity, T> what) {
        Set<T> seen = new TreeSet<>();
        for (int y = 0; y < height; y++)
            for (int x = 0; x < width; x++)
                for (int z = 0; z < width; z++)
                    if (end(server).getBlockEntity(corner.offset(x, y, z)) instanceof VacuumTankBlockEntity block)
                        seen.add(what.apply(block));
        return seen;
    }

    /** Breaks the block as a player does: the block goes first, then its drops come from its block entity. */
    private static List<ItemStack> mine(ServerLevel end, BlockPos at) {
        BlockState state = end.getBlockState(at);
        BlockEntity entity = end.getBlockEntity(at);
        end.removeBlock(at, false);
        return Block.getDrops(state, end, at, entity);
    }

    private static Held.Stored stored(List<ItemStack> drops) {
        return drops.isEmpty() ? null : drops.getFirst().get(ElsewhereDataComponents.STORED_VACUUM);
    }

    /** What its whole tank holds. */
    private static String says(VacuumTankBlockEntity block) {
        return PressureHolder.percent(block.full()) + "% of strength " + block.strength();
    }

    private static void tank(ServerLevel end, BlockPos at, float amount) {
        tank(end, at, Held.BOTTOM, amount);
    }

    private static void tank(ServerLevel end, BlockPos at, int strength, float amount) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_TANK.defaultBlockState());
        Vacuums.put(end, at, strength, amount);
    }

    private static VacuumTankBlockEntity tank(MinecraftServer server, BlockPos at) {
        return (VacuumTankBlockEntity) end(server).getBlockEntity(at);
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
