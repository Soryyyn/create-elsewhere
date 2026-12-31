package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.content.kinetics.belt.item.BeltConnectorItem;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.trains.track.TrackBlock;
import com.zurrtum.create.content.trains.track.TrackShape;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.unstablematter.UnstableMatterTank;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.slf4j.Logger;

/**
 * Not a test: writes the Ponder schematics (assets/create_elsewhere/ponder/*.nbt) the scenes in client/ponder play in.
 * Runs only with {@code -PponderSchematics}. Each one is built in the world on a base plate (white concrete and snow,
 * like Create's), left to settle, and saved; multiblock positions are made relative to the schematic.
 */
public class PonderSchematicsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String OUT = System.getProperty("create_elsewhere.ponderSchematics", "");
    private static final int Y = 200;
    /** Schematics to a row, so each is built within simulation distance, where its block entities tick and settle. */
    private static final int ROW = 8;

    private record Schematic(String name, Vec3i size, BiConsumer<ServerLevel, BlockPos> build) {
    }

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (OUT.isEmpty() || TestFilter.skip(getClass()))
            return;
        List<Schematic> schematics = List.of(
            new Schematic("cloning_chamber_sampling", new Vec3i(7, 2, 7), PonderSchematicsClientGameTest::cloningSampling),
            new Schematic("cloning_chamber_growing", new Vec3i(7, 3, 8), PonderSchematicsClientGameTest::cloningGrowing),
            new Schematic("vacuum_tank", new Vec3i(7, 3, 8), PonderSchematicsClientGameTest::vacuumTank),
            new Schematic("atmospheric_engine", new Vec3i(7, 3, 7), PonderSchematicsClientGameTest::atmosphericEngine),
            new Schematic("condenser", new Vec3i(5, 4, 5), PonderSchematicsClientGameTest::condenser),
            new Schematic("destabilizer", new Vec3i(5, 4, 6), PonderSchematicsClientGameTest::destabilizer),
            new Schematic("void_tap", new Vec3i(7, 16, 6), PonderSchematicsClientGameTest::voidTap),
            new Schematic("vacuum_regulator", new Vec3i(7, 2, 7), PonderSchematicsClientGameTest::vacuumRegulator),
            new Schematic("intake", new Vec3i(9, 3, 10), PonderSchematicsClientGameTest::intake),
            new Schematic("voidport", new Vec3i(9, 4, 8), PonderSchematicsClientGameTest::voidport),
            new Schematic("vacuum_canister", new Vec3i(9, 5, 8), PonderSchematicsClientGameTest::vacuumCanister),
            new Schematic("unstable_station", new Vec3i(19, 4, 11), PonderSchematicsClientGameTest::unstableStation));

        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (int i = 0; i < schematics.size(); i++) {
                Schematic schematic = schematics.get(i);
                BlockPos origin = new BlockPos(i % ROW * 20, Y, i / ROW * 40);
                server.runOnServer(s -> schematic.build().accept(s.overworld(), origin));
                context.waitTicks(100);
                server.runOnServer(s -> {
                    ServerLevel level = s.overworld();
                    save(level, origin, schematic);
                });
            }
        }
        if (!failures.isEmpty())
            throw new AssertionError("Ponder schematics failed: " + failures);
        LOGGER.info("Ponder schematics written to {}", OUT);
    }

    /** The base plate: a checkerboard of white concrete and snow, or {@code all} of one block. */
    private static void plate(ServerLevel level, BlockPos origin, int size, BlockState all) {
        for (int x = 0; x < size; x++)
            for (int z = 0; z < size; z++)
                level.setBlock(origin.offset(x, 0, z), all != null ? all
                    : (x + z) % 2 == 0 ? block("minecraft:white_concrete").defaultBlockState()
                    : Blocks.SNOW_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void save(ServerLevel level, BlockPos origin, Schematic schematic) {
        StructureTemplate template = new StructureTemplate();
        template.fillFromWorld(level, origin, schematic.size(), false, List.of(Blocks.STRUCTURE_VOID));
        CompoundTag tag = template.save(new CompoundTag());
        // a multiblock part remembers its controller and its own position: relative to the schematic, so they match
        // where Ponder puts the blocks
        tag.getList("blocks").ifPresent(blocks -> {
            for (int i = 0; i < blocks.size(); i++)
                blocks.getCompound(i).flatMap(block -> block.getCompound("nbt")).ifPresent(nbt -> {
                    for (String key : List.of("Controller", "LastKnownPos"))
                        nbt.getIntArray(key).ifPresent(pos -> nbt.putIntArray(key, new int[] {
                            pos[0] - origin.getX(), pos[1] - origin.getY(), pos[2] - origin.getZ()}));
                });
        });
        Path path = Path.of(OUT, schematic.name() + ".nbt");
        try {
            Files.createDirectories(path.getParent());
            NbtIo.writeCompressed(tag, path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        LOGGER.info("Ponder schematic {} written", path);
    }

    private static void cloningSampling(ServerLevel level, BlockPos origin) {
        plate(level, origin, 7, null);
        level.setBlockAndUpdate(origin.offset(3, 1, 5), ElsewhereBlocks.CLONING_CHAMBER.defaultBlockState());
    }

    private static void cloningGrowing(ServerLevel level, BlockPos origin) {
        plate(level, origin, 7, null);
        BlockPos chamber = origin.offset(3, 1, 5);
        level.setBlockAndUpdate(chamber, ElsewhereBlocks.CLONING_CHAMBER.defaultBlockState());
        level.setBlockAndUpdate(chamber.north(), Blocks.LEVER.defaultBlockState()
            .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        for (BlockPos cog : List.of(origin.offset(5, 1, 5), origin.offset(5, 1, 6)))
            level.setBlockAndUpdate(cog, alongX(AllBlocks.COGWHEEL));
        level.setBlockAndUpdate(origin.offset(5, 0, 7), alongX(AllBlocks.LARGE_COGWHEEL));

        BlockPos tank = origin.offset(6, 1, 5);
        level.setBlockAndUpdate(tank, AllBlocks.FLUID_TANK.defaultBlockState());
        ((FluidTankBlockEntity) level.getBlockEntity(tank)).getTankInventory()
            .insert(new FluidStack(ElsewhereFluids.UNSTABLE_MATTER, 8000 * UnstableMatterTank.MB));
        level.setBlockAndUpdate(origin.offset(5, 2, 5), AllBlocks.MECHANICAL_PUMP.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.WEST));
        level.setBlockAndUpdate(origin.offset(4, 2, 5), alongX(AllBlocks.GLASS_FLUID_PIPE));
        for (BlockPos corner : List.of(origin.offset(3, 2, 5), origin.offset(6, 2, 5)))
            level.setBlockAndUpdate(corner, AllBlocks.FLUID_PIPE.updateBlockState(AllBlocks.FLUID_PIPE.defaultBlockState(),
                Direction.DOWN, null, level, corner));
    }

    private static void islandEdge(ServerLevel level, BlockPos origin, int south) {
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        for (int x = 0; x <= 6; x++)
            for (int z = 2; z <= south; z++) {
                level.setBlock(origin.offset(x, 14, z), stone, Block.UPDATE_CLIENTS);
                if (x >= 1 && x <= 5 && z < south)
                    level.setBlock(origin.offset(x, 13, z), stone, Block.UPDATE_CLIENTS);
            }
        for (BlockPos pos : List.of(origin.offset(5, 14, 1), origin.offset(6, 14, 1), origin.offset(5, 13, 1),
            origin.offset(3, 12, 2), origin.offset(4, 12, 2)))
            level.setBlock(pos, stone, Block.UPDATE_CLIENTS);
    }

    /** The thin north edge of an End island with a line hanging over it, a Void Tap at its end, and a pump that fills a tank with an engine on it. */
    private static void voidTap(ServerLevel level, BlockPos origin) {
        islandEdge(level, origin, 5);
        level.setBlockAndUpdate(origin.offset(3, 8, 1), PressureBlocks.VOID_TAP.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(3, 15, 4), PressureBlocks.VACUUM_TANK.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(3, 15, 2), PressureBlocks.VACUUM_PUMP.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(origin.offset(4, 15, 2), alongZ(AllBlocks.COGWHEEL));
        level.setBlockAndUpdate(origin.offset(5, 14, 2), alongZ(AllBlocks.LARGE_COGWHEEL));
        engine(level, origin.offset(2, 15, 4), Direction.WEST);
        level.setBlockAndUpdate(origin.offset(1, 15, 4), alongX(AllBlocks.SHAFT));
        BlockPos[] line = new BlockPos[8];
        for (int i = 0; i < 7; i++)
            line[i] = origin.offset(3, 9 + i, 1);
        line[7] = origin.offset(3, 15, 3);
        pipes(level, line);
    }

    private static void vacuumRegulator(ServerLevel level, BlockPos origin) {
        plate(level, origin, 7, null);
        level.setBlockAndUpdate(origin.offset(6, 1, 3), PressureBlocks.VACUUM_TANK.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(3, 1, 3), PressureBlocks.VACUUM_REGULATOR.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.WEST));
        level.setBlockAndUpdate(origin.offset(0, 1, 3), PressureMachines.INTAKE.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.NORTH));
        pipes(level, origin.offset(1, 1, 3), origin.offset(2, 1, 3), origin.offset(4, 1, 3), origin.offset(5, 1, 3));
    }

    /** An Intake with a belt behind it and a lever on it, a regulator and a tank on a line at its side, and a bush in front of it. */
    private static void intake(ServerLevel level, BlockPos origin) {
        plate(level, origin, 9, null);
        level.setBlockAndUpdate(origin.offset(5, 1, 7), PressureBlocks.VACUUM_TANK.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(5, 1, 6), PressureBlocks.VACUUM_REGULATOR.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.NORTH));
        level.setBlockAndUpdate(origin.offset(5, 1, 4), PressureMachines.INTAKE.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.WEST));
        pipes(level, origin.offset(5, 1, 5));
        level.setBlockAndUpdate(origin.offset(5, 2, 4), Blocks.LEVER.defaultBlockState()
            .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        for (int z = 5; z <= 8; z++)
            level.setBlockAndUpdate(origin.offset(8, 1, z), alongZ(AllBlocks.SHAFT));
        level.setBlockAndUpdate(origin.offset(6, 1, 4), alongZ(AllBlocks.SHAFT));
        level.setBlockAndUpdate(origin.offset(8, 1, 4), alongZ(AllBlocks.SHAFT));
        BeltConnectorItem.createBelts(level, origin.offset(6, 1, 4), origin.offset(8, 1, 4));
        level.setBlockAndUpdate(origin.offset(8, 1, 9), alongZ(AllBlocks.COGWHEEL));
        level.setBlockAndUpdate(origin.offset(7, 0, 9), alongZ(AllBlocks.LARGE_COGWHEEL));
        for (BlockPos leaf : BlockPos.betweenClosed(origin.offset(1, 1, 3), origin.offset(2, 2, 5)))
            if (leaf.getY() == origin.getY() + 1 || leaf.getZ() != origin.getZ() + 4)
                level.setBlockAndUpdate(leaf, Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
    }

    /** Two plates with a gap between them, the second one of End stone, each with a belt, a Voidport over it and all that feeds that. */
    private static void voidport(ServerLevel level, BlockPos origin) {
        floor(level, origin, 0, 3, block("minecraft:white_concrete"), Blocks.SNOW_BLOCK);
        floor(level, origin, 5, 8, Blocks.END_STONE, Blocks.END_STONE_BRICKS);
        for (int x : new int[] {0, 5}) {
            BlockPos start = origin.offset(x, 1, 2), port = start.offset(2, 1, 0), end = start.east(3);
            for (BlockPos shaft : List.of(start, end, end.south(2), end.south(3), end.south(4)))
                level.setBlockAndUpdate(shaft, alongZ(AllBlocks.SHAFT));
            BeltConnectorItem.createBelts(level, start, end);
            level.setBlockAndUpdate(port, PressureMachines.VOIDPORT.defaultBlockState());
            for (int y = 0; y < 3; y++) {
                level.setBlockAndUpdate(end.offset(0, y, 1), alongZ(AllBlocks.COGWHEEL));
                level.setBlockAndUpdate(start.offset(2, y, 2), PressureBlocks.VACUUM_TANK.defaultBlockState());
            }
            level.setBlockAndUpdate(port.offset(0, 1, 1), PressureBlocks.VACUUM_PUMP.defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH));
            pipes(level, port.above());
            level.setBlockAndUpdate(end.south(5), alongZ(AllBlocks.COGWHEEL));
            level.setBlockAndUpdate(end.offset(-1, -1, 5), alongZ(AllBlocks.LARGE_COGWHEEL));
        }
    }

    /** A Canister Pump with all that feeds it, four racks with an engine on top, and an arm that brings canisters from the racks to the pump. */
    private static void vacuumCanister(ServerLevel level, BlockPos origin) {
        floor(level, origin, 0, 8, block("minecraft:white_concrete"), Blocks.SNOW_BLOCK);
        BlockPos pump = origin.offset(2, 1, 2), rack = origin.offset(6, 1, 2), arm = origin.offset(4, 1, 2);
        VacuumCanisterClientGameTest.place(level, pump);
        level.setBlockAndUpdate(pump.south(3), PressureBlocks.VACUUM_TANK.defaultBlockState());
        level.setBlockAndUpdate(pump.south(2), PressureBlocks.VACUUM_PUMP.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.NORTH));
        pipes(level, pump.south());
        level.setBlockAndUpdate(pump.offset(1, 0, 2), alongZ(AllBlocks.COGWHEEL));
        for (int z = 3; z <= 4; z++)
            level.setBlockAndUpdate(pump.offset(1, 0, z), alongZ(AllBlocks.SHAFT));
        level.setBlockAndUpdate(pump.offset(1, 0, 5), alongZ(AllBlocks.COGWHEEL));
        level.setBlockAndUpdate(pump.offset(0, -1, 5), alongZ(AllBlocks.LARGE_COGWHEEL));
        for (BlockPos at : List.of(rack, rack.east(), rack.above(), rack.offset(1, 1, 0)))
            VacuumCanisterClientGameTest.rack(level, at, ItemStack.EMPTY);
        engine(level, rack.offset(1, 2, 0), Direction.UP);
        level.setBlockAndUpdate(rack.offset(1, 3, 0), AllBlocks.COGWHEEL.defaultBlockState());
        VacuumCanisterClientGameTest.arm(level, arm, rack, pump);
        level.setBlockAndUpdate(arm.offset(0, -1, 1), Blocks.SNOW_BLOCK.defaultBlockState());
        for (int z = 1; z <= 4; z++)
            level.setBlockAndUpdate(arm.south(z), AllBlocks.COGWHEEL.defaultBlockState());
        level.setBlockAndUpdate(arm.offset(1, 0, 5), AllBlocks.LARGE_COGWHEEL.defaultBlockState());
    }

    /**
     * Two plates that stand next to each other on the screen, the left one of End stone, each with a track and an Unstable Station. On the right one a wagon
     * stands, lamps are let into the plate with redstone on them, and a tank and a pump feed the station.
     */
    private static void unstableStation(ServerLevel level, BlockPos origin) {
        BlockPos home = origin.south(6), other = origin.east(12);
        floor(level, home, 0, 10, 4, block("minecraft:white_concrete"), Blocks.SNOW_BLOCK);
        floor(level, other, 0, 6, 4, Blocks.END_STONE, Blocks.END_STONE_BRICKS);
        for (int x = 0; x <= 10; x++)
            level.setBlockAndUpdate(home.offset(x, 1, 3), block("create:track").defaultBlockState().setValue(TrackBlock.SHAPE, TrackShape.XO));
        for (int x = 0; x <= 6; x++)
            level.setBlockAndUpdate(other.offset(x, 1, 3), block("create:track").defaultBlockState().setValue(TrackBlock.SHAPE, TrackShape.XO));
        BlockPos sends = home.offset(7, 1, 1);
        for (BlockPos station : List.of(sends, other.offset(4, 1, 1)))
            level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack(),
                "setblock %d %d %d create_elsewhere:unstable_station{TargetTrack:[I;0,0,2],TargetDirection:0b}".formatted(station.getX(), station.getY(), station.getZ()));

        for (int x = 0; x <= 6; x++) {
            level.setBlockAndUpdate(home.offset(x, 0, 1), Blocks.REDSTONE_LAMP.defaultBlockState());
            level.setBlockAndUpdate(home.offset(x, 1, 1), Blocks.REDSTONE_WIRE.defaultBlockState());
        }

        BlockPos pump = sends.east(2);
        level.setBlockAndUpdate(pump.east(), PressureBlocks.VACUUM_TANK.defaultBlockState());
        level.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        pipes(level, pump.west());
        level.setBlockAndUpdate(pump.above(), alongX(AllBlocks.COGWHEEL));
        level.setBlockAndUpdate(pump.offset(1, 1, 0), alongX(AllBlocks.SHAFT));
        level.setBlockAndUpdate(pump.offset(2, 1, 0), alongX(AllBlocks.COGWHEEL));
        level.setBlockAndUpdate(pump.offset(2, 0, 0), alongX(AllBlocks.COGWHEEL));
        level.setBlockAndUpdate(pump.offset(2, -1, 1), alongX(AllBlocks.LARGE_COGWHEEL));

        BlockPos bogey = home.offset(6, 2, 3);
        level.setBlockAndUpdate(bogey, block("create:small_bogey").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        for (int x : new int[] {-1, 1})
            level.setBlockAndUpdate(bogey.east(x), AllBlocks.RAILWAY_CASING.defaultBlockState());
        for (int x = -1; x <= 1; x++)
            for (Direction side : List.of(Direction.NORTH, Direction.SOUTH))
                level.setBlockAndUpdate(bogey.east(x).relative(side), board(side));
        for (Direction end : List.of(Direction.WEST, Direction.EAST))
            level.setBlockAndUpdate(bogey.relative(end, 2), board(end));
        level.setBlockAndUpdate(bogey.offset(-1, 1, 0), Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        level.setBlockAndUpdate(bogey.above(), block("create:cyan_seat").defaultBlockState());
        level.setBlockAndUpdate(bogey.offset(1, 1, 0), block("create:controls").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
    }

    /** A wall of a wagon on that side, as in Create's own scenes. */
    private static BlockState board(Direction side) {
        return block("create:train_trapdoor").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, side)
            .setValue(BlockStateProperties.HALF, Half.TOP).setValue(BlockStateProperties.OPEN, true);
    }

    /** A plate seven blocks deep, a checkerboard of those two. */
    private static void floor(ServerLevel level, BlockPos origin, int from, int to, Block even, Block odd) {
        floor(level, origin, from, to, 6, even, odd);
    }

    private static void floor(ServerLevel level, BlockPos origin, int from, int to, int back, Block even, Block odd) {
        for (int x = from; x <= to; x++)
            for (int z = 0; z <= back; z++)
                level.setBlock(origin.offset(x, 0, z), ((x + z) % 2 == 0 ? even : odd).defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    private static void vacuumTank(ServerLevel level, BlockPos origin) {
        plate(level, origin, 7, null);
        level.setBlockAndUpdate(origin.offset(5, 1, 2), AllBlocks.BLAZE_BURNER.defaultBlockState()
            .setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
        level.setBlockAndUpdate(origin.offset(5, 2, 2), PressureMachines.CONDENSER.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(2, 1, 3), PressureBlocks.VACUUM_TANK.defaultBlockState());
        engine(level, origin.offset(1, 1, 3), Direction.WEST);
        level.setBlockAndUpdate(origin.offset(0, 1, 3), alongX(AllBlocks.SHAFT));
        vacuumPumpWest(level, origin.offset(4, 1, 3));
        pipes(level, origin.offset(5, 1, 3), origin.offset(5, 2, 3), origin.offset(3, 1, 3));
    }

    private static void atmosphericEngine(ServerLevel level, BlockPos origin) {
        plate(level, origin, 7, null);
        level.setBlockAndUpdate(origin.offset(3, 1, 3), PressureBlocks.VACUUM_TANK.defaultBlockState());
        engine(level, origin.offset(2, 1, 3), Direction.WEST);
        engine(level, origin.offset(4, 1, 3), Direction.EAST);
        for (int x : new int[] {0, 1, 5, 6})
            level.setBlockAndUpdate(origin.offset(x, 1, 3), alongX(AllBlocks.SHAFT));
    }

    private static void condenser(ServerLevel level, BlockPos origin) {
        plate(level, origin, 5, null);
        level.setBlockAndUpdate(origin.offset(2, 1, 2), AllBlocks.BLAZE_BURNER.defaultBlockState()
            .setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING));
        level.setBlockAndUpdate(origin.offset(2, 2, 2), PressureMachines.CONDENSER.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(1, 1, 2), AllBlocks.INDUSTRIAL_IRON_BLOCK.defaultBlockState());
        engine(level, origin.offset(1, 2, 2), Direction.WEST);
        level.setBlockAndUpdate(origin.offset(0, 2, 2), alongX(AllBlocks.SHAFT));
    }

    private static void destabilizer(ServerLevel level, BlockPos origin) {
        plate(level, origin, 5, null);
        level.setBlockAndUpdate(origin.offset(1, 1, 2), AllBlocks.BASIN.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(1, 3, 2), PressureMachines.DESTABILIZER.defaultBlockState());
        for (int y = 1; y <= 3; y++)
            level.setBlockAndUpdate(origin.offset(4, y, 2), PressureBlocks.VACUUM_TANK.defaultBlockState());
        level.setBlockAndUpdate(origin.offset(3, 3, 2), PressureBlocks.VACUUM_PUMP.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.WEST));
        pipes(level, origin.offset(2, 3, 2));
        for (BlockPos cog : List.of(origin.offset(3, 3, 3), origin.offset(3, 2, 3), origin.offset(3, 1, 3), origin.offset(3, 1, 4)))
            level.setBlockAndUpdate(cog, alongX(AllBlocks.COGWHEEL));
        level.setBlockAndUpdate(origin.offset(3, 0, 5), alongX(AllBlocks.LARGE_COGWHEEL));
    }

    /** A vacuum pump facing west, its cog turned through two cogwheels behind it by a large one sunk in the ground. */
    private static void vacuumPumpWest(ServerLevel level, BlockPos pump) {
        level.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.WEST));
        for (int z = 1; z <= 3; z++)
            level.setBlockAndUpdate(pump.south(z), alongX(AllBlocks.COGWHEEL));
        level.setBlockAndUpdate(pump.offset(0, -1, 4), alongX(AllBlocks.LARGE_COGWHEEL));
    }

    private static void engine(ServerLevel level, BlockPos pos, Direction facing) {
        level.setBlockAndUpdate(pos, PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState()
            .setValue(BlockStateProperties.FACING, facing));
    }

    /** Vacuum lines there, joined to what is beside them once all are placed. */
    private static void pipes(ServerLevel level, BlockPos... at) {
        for (BlockPos pipe : at)
            level.setBlockAndUpdate(pipe, PressureBlocks.VACUUM_LINE.defaultBlockState());
        for (BlockPos pipe : at)
            level.setBlockAndUpdate(pipe, Block.updateFromNeighbourShapes(level.getBlockState(pipe), level, pipe));
    }

    private static BlockState alongX(Block block) {
        return block.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
    }

    private static BlockState alongZ(Block block) {
        return block.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }
}
