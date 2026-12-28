package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.depths.CableItem;
import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlockEntity;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.MutablePair;
import org.slf4j.Logger;

/**
 * A Void Lung fills with vacuum of the strength of its depth and strains in the void, eases off above it, implodes, and joins lines, pumps
 * and Atmospheric Engines at its output. Pulled deeper, what it holds gets stronger and less; raised, it keeps both.
 */
public class VoidLungClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Deep in the Event Horizon, where the void pulls with 9.4, strength 9, and above the void at the same place. */
    private static final BlockPos DEEP = new BlockPos(3000, -480, 0), ABOVE = new BlockPos(3000, 10, 0), PULLEY = new BlockPos(3020, -440, 0);
    private static final BlockPos STEADY = new BlockPos(3030, 3, 8), LATE = STEADY.south(4);
    private static final BlockPos POINTING = DEEP.north(8), SIDES = ABOVE.offset(0, 0, 20);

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
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END), DEEP.getX() + 10.5, -455,
                DEEP.getZ() + 12.5, Set.of(), 0, 0, true));
            context.waitTicks(60);
            placed(context, server);
            engine(context, server);
            output(context, server);
            setDown(server);
            hanging(context, server);
            trips(context, server);
            looks(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Void lung test failed: " + failures);
    }

    private void placed(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            lung(end, DEEP, 0, 0);
            lung(end, DEEP.west(2), 0, 0);
            Vacuums.put(end, DEEP.west(2), 3, 9);
            lung(end, DEEP.west(4), 4, 0);
            lung(end, DEEP.west(6), 0, 0);
            Vacuums.put(end, DEEP.west(6), 9, 9.5);
            lung(end, DEEP.east(2), 0, 0.99F);
            end.setBlockAndUpdate(DEEP.east(3).below(), Blocks.STONE.defaultBlockState());
            end.setBlockAndUpdate(DEEP.east(3), Blocks.WATER.defaultBlockState());
            lung(end, ABOVE, 0, 0);
            lung(end, ABOVE.east(2), 0, 0.5F);
            for (Direction output : Direction.values())
                lung(end, POINTING.relative(output, 2), output, 0, 0);
        });

        // Act
        context.waitTicks(100);

        // Assert
        float deep = server.computeOnServer(s -> lung(s.getLevel(Level.END), DEEP).amount());
        float strained = server.computeOnServer(s -> lung(s.getLevel(Level.END), DEEP).strain());
        check(deep > 1.2F && deep < 2F, "in the void a lung fills, with about 1.5 of 10 in 5 seconds near the bottom: " + deep);
        check(strained > 0.024F && strained < 0.04F, "and strains: " + strained);
        List<Float> pointing = server.computeOnServer(s -> Arrays.stream(Direction.values())
            .map(output -> lung(s.getLevel(Level.END), POINTING.relative(output, 2)).amount()).toList());
        check(pointing.stream().allMatch(amount -> amount > 1.2F && amount < 2F), "whichever way its output points: " + pointing);
        int strength = server.computeOnServer(s -> lung(s.getLevel(Level.END), DEEP).strength());
        List<Integer> depths = server.computeOnServer(s -> IntStream.of(-1, -128, -320, -480, (int) Depth.BOTTOM)
            .mapToObj(y -> Pressure.strength(Pressure.at(s.getLevel(Level.END), y))).toList());
        check(strength == 9 && depths.equals(List.of(1, 3, 6, 9, 10)), "of the strength of its depth, in whole numbers from 1 just under the islands to 10 at the bottom: "
            + strength + ", " + depths);
        VoidLungBlockEntity sunk = server.computeOnServer(s -> lung(s.getLevel(Level.END), DEEP.west(2)));
        check(sunk.strength() == 9 && Math.abs(sunk.amount() - 3 - deep) < 0.05F, "9 of strength 3 brought down there become 3 of strength 9, and it fills on: "
            + sunk.amount() + " of strength " + sunk.strength());
        VoidLungBlockEntity raised = server.computeOnServer(s -> lung(s.getLevel(Level.END), DEEP.west(4)));
        check(raised.strength() == 10 && raised.amount() == 4, "raised from the bottom it keeps strength and amount: " + raised.amount() + " of strength " + raised.strength());
        float most = server.computeOnServer(s -> lung(s.getLevel(Level.END), DEEP.west(6)).amount());
        check(most == 10, "it fills until it is full: " + most);
        check(server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(DEEP.east(2)).isAir()), "a lung strained to the end implodes and is gone");
        check(server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(DEEP.east(3)).is(Blocks.FROSTED_ICE)),
            "and the water beside it freezes");
        float above = server.computeOnServer(s -> lung(s.getLevel(Level.END), ABOVE).amount());
        check(above == 0, "above the void a lung does not fill: " + above);
        float eased = server.computeOnServer(s -> lung(s.getLevel(Level.END), ABOVE.east(2)).strain());
        check(eased > 0.38F && eased < 0.45F, "above the void its strain eases off, all of it in a minute: " + eased);
        List<ItemStack> drops = server.computeOnServer(s -> Block.getDrops(s.getLevel(Level.END).getBlockState(DEEP), s.getLevel(Level.END), DEEP,
            s.getLevel(Level.END).getBlockEntity(DEEP)));
        Held.Stored kept = drops.isEmpty() ? null : drops.getFirst().get(ElsewhereDataComponents.STORED_VACUUM);
        check(kept != null && kept.strength() == 9 && Math.abs(kept.amount() - deep) < 0.1F, "mined, it keeps its vacuum: " + kept);
    }

    private void engine(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos weak = ABOVE.east(10), strong = weak.south(3), between = weak.south(6), faint = weak.south(9);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            List<BlockPos> engines = List.of(weak, strong, between, faint);
            List<Held.Stored> hold = List.of(new Held.Stored(1, 1), new Held.Stored(7, 6.6), new Held.Stored(6, 0.5), new Held.Stored(10, 0.2));
            for (int i = 0; i < engines.size(); i++) {
                lung(end, engines.get(i).west(), Direction.EAST, 0, 0);
                Vacuums.put(end, engines.get(i).west(), hold.get(i).strength(), hold.get(i).amount());
            }
            for (BlockPos engine : engines)
                end.setBlockAndUpdate(engine, PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        });

        // Act
        context.waitTicks(40);

        // Assert
        float speed = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(weak)).getSpeed());
        float left = server.computeOnServer(s -> lung(s.getLevel(Level.END), weak.west()).amount());
        check(speed == AtmosphericEngineBlockEntity.SPEED, "an engine on a lung at strength 1 turns at 64 RPM: " + speed);
        check(left < 0.95F && left > 0.92F, "and uses 1 of its 10 in 30 seconds: " + left);
        int[] strengths = server.computeOnServer(s -> List.of(weak, strong, between).stream()
            .mapToInt(at -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(at)).strength()).toArray());
        check(Arrays.equals(strengths, new int[] {1, 7, 6}), "it is as strong as its lung's vacuum, however little is left: "
            + Arrays.toString(strengths));
        float capacity = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(strong)).calculateAddedStressCapacity());
        check(capacity == 16 * 7, "and gives 16 SU an RPM for each: " + capacity);
        float still = server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(faint)).getSpeed());
        check(still == 0, "it does not start on less than it uses in ten seconds: " + still);
        int dial = server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(between.west()).getValue(VoidLungBlock.DIAL));
        check(dial == 0 || dial == 1, "a lung's gauge shows how much is left, not how strong it is: " + dial);
    }

    /** A lung with a line on each side, one with an engine on each, and one that a line passes on a closed side before it gets to the output. */
    private void output(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos engines = SIDES.east(6), corner = SIDES.east(12);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            lung(end, SIDES, Direction.NORTH, 5, 0);
            lung(end, engines, Direction.NORTH, 10, 0);
            lung(end, corner, Direction.SOUTH, 5, 0);
            for (Direction side : Direction.values()) {
                line(end, SIDES.relative(side));
                end.setBlockAndUpdate(engines.relative(side), PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, side));
            }
            for (BlockPos line : List.of(corner.west(), corner.west().south(), corner.south()))
                line(end, line);
        });

        // Act
        context.waitTicks(40);

        // Assert
        List<Direction> joined = server.computeOnServer(s -> joined(s.getLevel(Level.END)));
        check(joined.equals(List.of(Direction.NORTH)), "of a line on each side of a lung only the one at its output joins it: " + joined);
        List<Direction> running = server.computeOnServer(s -> Arrays.stream(Direction.values())
            .filter(side -> ((AtmosphericEngineBlockEntity) s.getLevel(Level.END).getBlockEntity(engines.relative(side))).getSpeed() != 0).toList());
        check(running.equals(List.of(Direction.NORTH)), "and only the engine at its output runs: " + running);
        List<BlockPos> met = server.computeOnServer(s -> LineRun.of(s.getLevel(Level.END), corner.west()).holders());
        check(met.equals(List.of(corner)), "a run that passes a closed side of a lung still finds its output: " + met);

        // Act
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            BlockState lung = s.getLevel(Level.END).getBlockState(SIDES);
            ((VoidLungBlock) lung.getBlock()).onWrenched(lung, new UseOnContext(s.getLevel(Level.END), player, InteractionHand.MAIN_HAND,
                new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("create:wrench"))), new BlockHitResult(Vec3.atCenterOf(SIDES), Direction.UP, SIDES, false)));
        });

        // Assert
        List<Direction> turned = server.computeOnServer(s -> joined(s.getLevel(Level.END)));
        check(turned.equals(List.of(Direction.EAST)), "a wrench on its top turns the output round, and the lines follow: " + turned);
        float kept = server.computeOnServer(s -> lung(s.getLevel(Level.END), SIDES).amount());
        check(kept == 5, "it keeps its vacuum while it is turned: " + kept);
    }

    /** The sides of the lung at SIDES whose line joins it. */
    private static List<Direction> joined(ServerLevel end) {
        return Arrays.stream(Direction.values())
            .filter(side -> LineRun.of(end, SIDES.relative(side)).holders().contains(SIDES)).toList();
    }

    private static void line(ServerLevel end, BlockPos at) {
        end.setBlockAndUpdate(at, Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), end, at));
    }

    /** Set down by hand on each side of what a lung can join, looking every way. */
    private void setDown(TestServerContext server) {
        // Arrange
        BlockPos on = SIDES.offset(0, 0, 10);
        List<String> line = new ArrayList<>(), pump = new ArrayList<>(), engine = new ArrayList<>(), free = new ArrayList<>(), sneaking = new ArrayList<>();
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            float yRot = player.getYRot(), xRot = player.getXRot();

            // Act
            for (Direction side : Direction.values())
                for (int yaw = 0; yaw < 360; yaw += 30)
                    for (int pitch = -80; pitch <= 80; pitch += 40) {
                        player.setYRot(yaw);
                        player.setXRot(pitch);
                        String look = side + " " + yaw + "/" + pitch;
                        Direction to = side.getOpposite(), toPlayer = Direction.orderedByNearest(player)[0].getOpposite();
                        if (set(end, player, on, side, Blocks.STONE.defaultBlockState()) != toPlayer)
                            free.add(look);
                        if (set(end, player, on, side, PressureBlocks.VACUUM_LINE.defaultBlockState()) != to)
                            line.add(look);
                        for (Direction facing : Direction.values()) {
                            Direction beside = set(end, player, on, side, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
                            if (beside != (facing.getAxis() == side.getAxis() ? to : toPlayer))
                                pump.add(look + " pump " + facing);
                            Direction back = set(end, player, on, side, PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
                            if (back != (facing == to ? to : toPlayer))
                                engine.add(look + " engine " + facing);
                        }
                        player.setShiftKeyDown(true);
                        if (set(end, player, on, side, PressureBlocks.VACUUM_LINE.defaultBlockState()) != side)
                            sneaking.add(look);
                        if (set(end, player, on, side, Blocks.STONE.defaultBlockState()) != toPlayer.getOpposite())
                            sneaking.add(look + " free");
                        player.setShiftKeyDown(false);
                    }
            end.setBlockAndUpdate(on, Blocks.AIR.defaultBlockState());
            player.setYRot(yRot);
            player.setXRot(xRot);
        });

        // Assert
        check(free.isEmpty(), "a lung set down on anything else has its output to the player: " + free.size() + " not " + free.stream().limit(3).toList());
        check(line.isEmpty(), "on a line it has it on the line: " + line.size() + " not " + line.stream().limit(3).toList());
        check(pump.isEmpty(), "on the front or back of a pump too, but not on its side: " + pump.size() + " wrong " + pump.stream().limit(3).toList());
        check(engine.isEmpty(), "on the back of an engine too, but on no other side: " + engine.size() + " wrong " + engine.stream().limit(3).toList());
        check(sneaking.isEmpty(), "and the other way round when they sneak: " + sneaking.size() + " not " + sneaking.stream().limit(3).toList());
    }

    /** Which way a lung points that the player sets down on that side of a block. */
    private static Direction set(ServerLevel end, ServerPlayer player, BlockPos on, Direction side, BlockState block) {
        end.setBlock(on, block, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        return PressureBlocks.VOID_LUNG.getStateForPlacement(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(PressureBlocks.VOID_LUNG),
            new BlockHitResult(Vec3.atCenterOf(on).relative(side, 0.5), side, on, false))).getValue(VoidLungBlock.FACING);
    }

    private void hanging(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(PULLEY, block("create:rope_pulley").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            ((CableItem.Holder) end.getBlockEntity(PULLEY)).create_elsewhere$cable(new ItemStack(DepthsItems.UMBRITE_CABLE));
            lung(end, PULLEY.below(), Direction.SOUTH, 0, 0);
            Vacuums.put(end, PULLEY.below(), 1, 7);
            turn(end, -64);
        });

        // Act
        context.waitTicks(80);
        server.runOnServer(s -> turn(s.getLevel(Level.END), -8));
        context.waitTicks(80);

        // Assert
        float filled = server.computeOnServer(s -> hung(s.getLevel(Level.END)) == null ? -1 : hung(s.getLevel(Level.END)).nbt().getFloatOr("PressureAmount", -1));
        int hangs = server.computeOnServer(s -> hung(s.getLevel(Level.END)) == null ? -1 : hung(s.getLevel(Level.END)).nbt().getIntOr("PressureStrength", -1));
        check(filled > 2F && hangs >= 8, "on a rope pulley in the void a lung fills too, with the strength of where it hangs: " + filled + " of strength " + hangs);
        int shown = context.computeOnClient(mc -> hung(mc.level) == null ? -1 : hung(mc.level).state().getValue(VoidLungBlock.DIAL));
        check(shown >= 2, "and the contraption shows how full it is, on the client too: " + shown);
        check(context.computeOnClient(mc -> hung(mc.level) != null && hung(mc.level).state().getValue(VoidLungBlock.FACING) == Direction.SOUTH),
            "with its output where it was");

        // Act
        server.runOnServer(s -> {
            for (MutablePair<StructureBlockInfo, MovementContext> actor : contraption(s.getLevel(Level.END)).getContraption().getActors())
                if (actor.right.blockEntityData != null)
                    actor.right.blockEntityData.putFloat("Strain", 0.995F);
        });
        context.waitTicks(40);

        // Assert
        boolean gone = server.computeOnServer(s -> contraption(s.getLevel(Level.END)) != null
            && !contraption(s.getLevel(Level.END)).getContraption().getBlocks().get(BlockPos.ZERO).state().is(PressureBlocks.VOID_LUNG));
        check(gone, "a lung on a contraption that is strained to the end implodes, and the contraption still hangs");
        server.runOnServer(s -> turn(s.getLevel(Level.END), 0));
    }

    /**
     * Two lungs that Rope Pulleys let down to the bottom of the void from above it, and bring home: one at 128 RPM that turns round at
     * once, and one at 256 RPM that hangs down there until it creaks.
     */
    private void trips(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos pulley : List.of(STEADY, LATE)) {
                for (int y = pulley.getY(); y > end.getMinY(); y--)
                    end.setBlock(pulley.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                end.setBlockAndUpdate(pulley, block("create:rope_pulley").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
                ((CableItem.Holder) end.getBlockEntity(pulley)).create_elsewhere$cable(new ItemStack(DepthsItems.UMBRITE_CABLE));
                lung(end, pulley.below(), 0, 0);
            }
            turn(end, STEADY, -128);
            turn(end, LATE, -256);
        });
        context.waitTicks(20);

        // Act
        boolean home = false;
        for (int i = 0; i < 1200 && !home; i++) {
            context.waitTicks(5);
            home = server.computeOnServer(s -> {
                ServerLevel end = s.getLevel(Level.END);
                AbstractContraptionEntity steady = contraption(end, STEADY), late = contraption(end, LATE);
                if (steady != null && steady.getY() < -500)
                    turn(end, STEADY, 128);
                if (late != null && late.getY() < -495)
                    turn(end, LATE, hung(late).nbt().getFloatOr("Strain", 0) < 0.75F ? -1 : 256);
                return steady == null && late == null;
            });
        }

        // Assert
        check(home, "both pulleys are back up");
        for (BlockPos pulley : List.of(STEADY, LATE)) {
            int needle = server.computeOnServer(s -> s.getLevel(Level.END).getBlockState(pulley.below()).is(PressureBlocks.VOID_LUNG)
                ? s.getLevel(Level.END).getBlockState(pulley.below()).getValue(VoidLungBlock.DIAL) : -1);
            int strength = server.computeOnServer(s -> PressureHolder.at(s.getLevel(Level.END), pulley.below()) instanceof PressureHolder lung ? lung.strength() : -1);
            check(needle == 10 && strength == 10, (pulley == STEADY ? "a lung comes home from the bottom full and at strength 10 at 128 RPM: " : "and at 256 RPM when it is pulled up once it creaks: ")
                + needle + ", " + strength);
        }
    }

    private void looks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos row = ABOVE.east(20).above(110);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (int i = 0; i <= 4; i++) {
                lung(end, row.east(i * 2), Direction.NORTH, i * 2.5F, 0);
                end.setBlockAndUpdate(row.east(i * 2).south(2).above(), Blocks.LIGHT.defaultBlockState());
            }
            end.setBlockAndUpdate(row.east(10), PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
            end.setBlockAndUpdate(row.east(10).south(2).above(), Blocks.LIGHT.defaultBlockState());
        });

        // Act & Assert
        for (int shot = 0; shot < 2; shot++) {
            double x = shot == 0 ? 5.5 : 5, z = shot == 0 ? 5.5 : 2.8, y = shot == 0 ? 1.8 : -1;
            float pitch = shot == 0 ? 14 : 4;
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END), row.getX() + x, row.getY() + y,
                row.getZ() + z, Set.of(), 180, pitch, true));
            context.waitTicks(30);
            context.takeScreenshot(TestScreenshotOptions.of(shot == 0 ? "void_lungs" : "void_lungs_near").withSize(1280, 720)
                .disableCounterPrefix());
        }
    }

    private static void lung(ServerLevel end, BlockPos at, float amount, float strain) {
        lung(end, at, Direction.UP, amount, strain);
    }

    /** With vacuum from the bottom of the void. */
    private static void lung(ServerLevel end, BlockPos at, Direction output, float amount, float strain) {
        end.setBlockAndUpdate(at, PressureBlocks.VOID_LUNG.defaultBlockState().setValue(VoidLungBlock.FACING, output));
        ItemStack carried = Vacuums.item(PressureBlocks.VOID_LUNG, Held.BOTTOM, amount);
        carried.set(ElsewhereDataComponents.LUNG_STRAIN, strain);
        end.getBlockEntity(at).applyComponentsFromItemStack(carried);
    }

    private static VoidLungBlockEntity lung(Level level, BlockPos at) {
        return (VoidLungBlockEntity) level.getBlockEntity(at);
    }

    private static void turn(ServerLevel end, int rpm) {
        turn(end, PULLEY, rpm);
    }

    private static void turn(ServerLevel end, BlockPos pulley, int rpm) {
        BlockPos motor = pulley.east();
        if (!end.getBlockState(motor).is(block("create:creative_motor")))
            end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
    }

    private static AbstractContraptionEntity contraption(Level level) {
        return contraption(level, PULLEY);
    }

    private static AbstractContraptionEntity contraption(Level level, BlockPos pulley) {
        if (!(level.getBlockEntity(pulley) instanceof PulleyBlockEntity rope))
            return null;
        Entity entity = rope.getAttachedContraption();
        return entity instanceof AbstractContraptionEntity hanging && !hanging.isRemoved() ? hanging : null;
    }

    /** The lung on the rope. */
    private static StructureBlockInfo hung(Level level) {
        AbstractContraptionEntity hanging = contraption(level);
        return hanging == null ? null : hung(hanging);
    }

    private static StructureBlockInfo hung(AbstractContraptionEntity hanging) {
        return hanging.getContraption().getBlocks().get(BlockPos.ZERO);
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
