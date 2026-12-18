package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.content.kinetics.belt.item.BeltConnectorItem;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.EjectorBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlock;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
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

    private record Schematic(String name, Vec3i size, BiConsumer<ServerLevel, BlockPos> build) {
    }

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (OUT.isEmpty() || TestFilter.skip(getClass()))
            return;
        List<Schematic> schematics = List.of(
            new Schematic("gloam_gullet_opening", new Vec3i(9, 3, 9), PonderSchematicsClientGameTest::gulletOpening),
            new Schematic("gloam_gullet_feeding", new Vec3i(9, 3, 9), PonderSchematicsClientGameTest::gulletFeeding),
            new Schematic("gloam_gullet_falling", new Vec3i(7, 7, 7), PonderSchematicsClientGameTest::gulletFalling),
            new Schematic("gloam_gullet_dimensions", new Vec3i(7, 6, 7), PonderSchematicsClientGameTest::gulletDimensions),
            new Schematic("gloam_gullet_many", new Vec3i(9, 3, 9), PonderSchematicsClientGameTest::gulletMany),
            new Schematic("abyssal_pulley", new Vec3i(7, 29, 7), PonderSchematicsClientGameTest::abyssalPulley),
            new Schematic("cloning_chamber_sampling", new Vec3i(7, 2, 7), PonderSchematicsClientGameTest::cloningSampling),
            new Schematic("cloning_chamber_growing", new Vec3i(7, 4, 8), PonderSchematicsClientGameTest::cloningGrowing));

        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (int i = 0; i < schematics.size(); i++) {
                Schematic schematic = schematics.get(i);
                BlockPos origin = new BlockPos(i * 20, Y, 0);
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

    private static void gulletOpening(ServerLevel level, BlockPos origin) {
        plate(level, origin, 9, null);
        gullet(level, origin.offset(6, 1, 2));
        gullet(level, origin.offset(2, 1, 6));
    }

    private static void gulletFeeding(ServerLevel level, BlockPos origin) {
        plate(level, origin, 9, null);
        open(gullet(level, origin.offset(6, 1, 2)), GulletDirection.SEND);
        open(gullet(level, origin.offset(3, 1, 6)), GulletDirection.RECEIVE);
        BlockPos belt = origin.offset(6, 1, 8);
        for (BlockPos end : List.of(belt, belt.north(4)))
            level.setBlockAndUpdate(end, AllBlocks.SHAFT.defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        BeltConnectorItem.createBelts(level, belt, belt.north(4));
        motor(level, belt.east(), Direction.WEST, 32);
        BlockPos ejector = origin.offset(1, 1, 2);
        level.setBlockAndUpdate(ejector, AllBlocks.WEIGHTED_EJECTOR.defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        ((EjectorBlockEntity) level.getBlockEntity(ejector)).setTarget(5, 0);
        motor(level, ejector.north(), Direction.SOUTH, 64);
    }

    private static void gulletFalling(ServerLevel level, BlockPos origin) {
        plate(level, origin, 7, null);
        open(gullet(level, origin.offset(4, 5, 4)), GulletDirection.RECEIVE);
        for (int y = 1; y <= 4; y++)
            for (BlockPos post : List.of(origin.offset(3, y, 5), origin.offset(5, y, 3)))
                level.setBlockAndUpdate(post, AllBlocks.METAL_GIRDER.defaultBlockState());
        BlockPos belt = origin.offset(4, 1, 4);
        for (BlockPos end : List.of(belt, belt.west(4)))
            level.setBlockAndUpdate(end, AllBlocks.SHAFT.defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        BeltConnectorItem.createBelts(level, belt, belt.west(4));
        motor(level, belt.south(), Direction.NORTH, -32);
    }

    private static void gulletDimensions(ServerLevel level, BlockPos origin) {
        plate(level, origin, 7, null);
        open(gullet(level, origin.offset(4, 1, 2)), GulletDirection.SEND);
        open(gullet(level, origin.offset(2, 4, 5)), GulletDirection.RECEIVE);
        BlockPos belt = origin.offset(2, 1, 5);
        for (BlockPos end : List.of(belt, belt.north(4)))
            level.setBlockAndUpdate(end, AllBlocks.SHAFT.defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        BeltConnectorItem.createBelts(level, belt, belt.north(4));
        motor(level, belt.east(), Direction.WEST, 32);
    }

    private static void gulletMany(ServerLevel level, BlockPos origin) {
        plate(level, origin, 9, null);
        open(gullet(level, origin.offset(7, 1, 1)), GulletDirection.SEND);
        for (BlockPos middle : List.of(origin.offset(1, 1, 1), origin.offset(1, 1, 7), origin.offset(7, 1, 5)))
            open(gullet(level, middle), GulletDirection.RECEIVE);
        level.setBlockAndUpdate(origin.offset(1, 1, 5), Blocks.LEVER.defaultBlockState()
            .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
    }

    /** The north edge of an End island, with nothing under it but the block that ends the hose. */
    private static void abyssalPulley(ServerLevel level, BlockPos origin) {
        BlockState stone = Blocks.END_STONE.defaultBlockState();
        level.setBlock(origin.offset(3, 0, 1), stone, Block.UPDATE_CLIENTS);
        BlockPos edge = origin.above(20);
        for (int y = 3; y <= 5; y++)
            for (int x = 5 - y; x <= y + 1; x++)
                for (int z = 2; z <= y + 1; z++)
                    level.setBlock(edge.offset(x, y, z), stone, Block.UPDATE_CLIENTS);
        for (BlockPos pos : List.of(edge.offset(5, 5, 1), edge.offset(6, 5, 1), edge.offset(5, 4, 1),
            edge.offset(3, 3, 1)))
            level.setBlock(pos, stone, Block.UPDATE_CLIENTS);
        for (int y = 6; y <= 7; y++)
            level.setBlock(edge.offset(1, y, 5), Blocks.CHORUS_PLANT.defaultBlockState()
                .setValue(BlockStateProperties.UP, true).setValue(BlockStateProperties.DOWN, true), Block.UPDATE_CLIENTS);
        level.setBlock(edge.offset(1, 8, 5), Blocks.CHORUS_FLOWER.defaultBlockState(), Block.UPDATE_CLIENTS);

        level.setBlockAndUpdate(edge.offset(3, 6, 1), ElsewhereBlocks.ABYSSAL_PULLEY.defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        level.setBlockAndUpdate(edge.offset(2, 6, 1), alongX(AllBlocks.COGWHEEL));
        for (int x = 0; x <= 5; x++)
            level.setBlockAndUpdate(edge.offset(x, 6, 2), alongX(x == 1 || x == 3 || x == 4 ? AllBlocks.SHAFT : AllBlocks.COGWHEEL));
        level.setBlockAndUpdate(edge.offset(0, 5, 3), alongX(AllBlocks.LARGE_COGWHEEL));

        for (int y = 6; y <= 7; y++)
            level.setBlockAndUpdate(edge.offset(6, y, 1), AllBlocks.FLUID_TANK.defaultBlockState());
        level.setBlockAndUpdate(edge.offset(5, 6, 1), AllBlocks.MECHANICAL_PUMP.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(edge.offset(4, 6, 1), alongX(AllBlocks.GLASS_FLUID_PIPE));
    }

    private static void cloningSampling(ServerLevel level, BlockPos origin) {
        plate(level, origin, 7, null);
        level.setBlockAndUpdate(origin.offset(3, 1, 5), ElsewhereBlocks.CLONING_CHAMBER.defaultBlockState());
    }

    private static void cloningGrowing(ServerLevel level, BlockPos origin) {
        plate(level, origin, 7, null);
        BlockPos gearbox = origin.offset(3, 1, 5);
        level.setBlockAndUpdate(gearbox, AllBlocks.GEARBOX.defaultBlockState()
            .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        level.setBlockAndUpdate(gearbox.above(), ElsewhereBlocks.CLONING_CHAMBER.defaultBlockState());
        level.setBlockAndUpdate(gearbox.above().north(), Blocks.LEVER.defaultBlockState()
            .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        level.setBlockAndUpdate(gearbox.east(), alongX(AllBlocks.SHAFT));
        for (BlockPos cog : List.of(origin.offset(5, 1, 5), origin.offset(5, 2, 5), origin.offset(5, 1, 6)))
            level.setBlockAndUpdate(cog, alongX(AllBlocks.COGWHEEL));
        level.setBlockAndUpdate(origin.offset(5, 0, 7), alongX(AllBlocks.LARGE_COGWHEEL));

        BlockPos tank = origin.offset(6, 1, 5);
        for (int y = 0; y <= 1; y++)
            level.setBlockAndUpdate(tank.above(y), AllBlocks.FLUID_TANK.defaultBlockState());
        ((FluidTankBlockEntity) level.getBlockEntity(tank)).getTankInventory()
            .insert(new FluidStack(ElsewhereFluids.GLOAM, 8000 * GloamTank.MB));
        level.setBlockAndUpdate(origin.offset(5, 3, 5), AllBlocks.MECHANICAL_PUMP.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.WEST));
        level.setBlockAndUpdate(origin.offset(4, 3, 5), alongX(AllBlocks.GLASS_FLUID_PIPE));
        for (BlockPos corner : List.of(origin.offset(3, 3, 5), origin.offset(6, 3, 5)))
            level.setBlockAndUpdate(corner, AllBlocks.FLUID_PIPE.updateBlockState(AllBlocks.FLUID_PIPE.defaultBlockState(),
                Direction.DOWN, null, level, corner));
    }

    private static BlockState alongX(Block block) {
        return block.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
    }

    /** A Gullet facing north with its middle there. */
    private static GloamGulletBlockEntity gullet(ServerLevel level, BlockPos middle) {
        level.setBlockAndUpdate(middle.north(), ElsewhereBlocks.GLOAM_GULLET.defaultBlockState()
            .setValue(GloamGulletBlock.FACING, Direction.NORTH));
        return (GloamGulletBlockEntity) level.getBlockEntity(middle.north());
    }

    private static void open(GloamGulletBlockEntity gullet, GulletDirection direction) {
        gullet.frequency().setFrequency(true, new ItemStack(Items.ENDER_PEARL));
        gullet.frequency().setFrequency(false, new ItemStack(Items.AMETHYST_SHARD));
        gullet.setMode(direction, GulletSplit.ROUND_ROBIN);
        gullet.activate();
    }

    private static void motor(ServerLevel level, BlockPos pos, Direction facing, int speed) {
        level.setBlockAndUpdate(pos, AllBlocks.CREATIVE_MOTOR.defaultBlockState()
            .setValue(BlockStateProperties.FACING, facing));
        ((CreativeMotorBlockEntity) level.getBlockEntity(pos)).generatedSpeed.setValue(speed);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }
}
