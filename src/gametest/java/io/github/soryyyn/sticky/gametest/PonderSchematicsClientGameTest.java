package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.logistics.depot.EjectorBlockEntity;
import io.github.soryyyn.sticky.belt.BeltCoat;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.rebound.SlimeRebounderBlockEntity;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyItems;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Not a test: writes the Ponder schematics (assets/create_sticky/ponder/*.nbt) the scenes in client/ponder play in.
 * Runs only with {@code -PponderSchematics}. Each one is built in the world on a base plate (white concrete and snow,
 * like Create's), left to settle (hives join up), and saved; multiblock positions are made relative to the schematic.
 */
public class PonderSchematicsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String OUT = System.getProperty("create_sticky.ponderSchematics", "");
    private static final int Y = 200;

    private record Schematic(String name, Vec3i size, BiConsumer<ServerLevel, BlockPos> build) {
    }

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (OUT.isEmpty() || TestFilter.skip(getClass()))
            return;
        List<Schematic> schematics = List.of(
            new Schematic("apiary/intro", new Vec3i(5, 3, 5), (level, o) -> {
                plate(level, o, 5, null);
                for (BlockPos pos : BlockPos.betweenClosed(o.offset(1, 1, 1), o.offset(3, 2, 3)))
                    level.setBlockAndUpdate(pos, StickyBlocks.APIARY.defaultBlockState());
            }),
            new Schematic("apiary/sending", new Vec3i(7, 3, 7), (level, o) -> {
                plate(level, o, 7, null);
                // sending side, on the left of the view: chest, packager (with a Stock Link) and hive along x
                level.setBlockAndUpdate(o.offset(6, 1, 1), Blocks.CHEST.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
                level.setBlockAndUpdate(o.offset(5, 1, 1), block("create:packager").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.WEST));
                level.setBlockAndUpdate(o.offset(5, 2, 1), block("create:stock_link").defaultBlockState()
                    .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
                level.setBlockAndUpdate(o.offset(4, 1, 1), StickyBlocks.APIARY.defaultBlockState());
                // receiving side, on the right: hive, packager and chest along z
                level.setBlockAndUpdate(o.offset(1, 1, 4), StickyBlocks.APIARY.defaultBlockState());
                level.setBlockAndUpdate(o.offset(1, 1, 5), block("create:packager").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.NORTH));
                level.setBlockAndUpdate(o.offset(1, 1, 6), Blocks.CHEST.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
            }),
            new Schematic("pollen_duster", new Vec3i(5, 6, 5), (level, o) -> {
                plate(level, o, 5, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
                Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES};
                for (int x = 0; x < 5; x++)
                    for (int z = 0; z < 5; z++)
                        level.setBlock(o.offset(x, 1, z), crops[(x + 2 * z) % 3].defaultBlockState()
                            .setValue(BlockStateProperties.AGE_7, (x * 3 + z) % 3), Block.UPDATE_CLIENTS);
                level.setBlockAndUpdate(o.offset(2, 3, 2), StickyBlocks.POLLEN_DUSTER.defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.DOWN));
                level.setBlockAndUpdate(o.offset(2, 4, 2), block("create:shaft").defaultBlockState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
                level.setBlockAndUpdate(o.offset(2, 5, 2), block("create:creative_motor").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.DOWN));
            }),
            new Schematic("bulk_waxing", new Vec3i(5, 2, 5), (level, o) -> {
                plate(level, o, 5, null);
                level.setBlockAndUpdate(o.offset(1, 1, 2), block("create:depot").defaultBlockState());
                level.setBlockAndUpdate(o.offset(2, 1, 2), Blocks.HONEYCOMB_BLOCK.defaultBlockState());
                level.setBlockAndUpdate(o.offset(3, 1, 2), block("create:encased_fan").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.WEST));
                level.setBlockAndUpdate(o.offset(4, 1, 2), block("create:creative_motor").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.WEST));
            }),
            new Schematic("honey_grease", new Vec3i(5, 3, 5), (level, o) -> {
                plate(level, o, 5, null);
                level.setBlockAndUpdate(o.offset(2, 1, 2), block("create:creative_motor").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.UP));
                level.setBlockAndUpdate(o.offset(2, 2, 2), block("create:millstone").defaultBlockState());
            }),
            new Schematic("slime_rebounder", new Vec3i(7, 2, 7), (level, o) -> {
                plate(level, o, 7, null);
                level.setBlockAndUpdate(o.offset(0, 1, 3), block("create:depot").defaultBlockState());
                level.setBlockAndUpdate(o.offset(3, 1, 3), StickyBlocks.SLIME_REBOUNDER.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
                if (level.getBlockEntity(o.offset(3, 1, 3)) instanceof SlimeRebounderBlockEntity rebounder)
                    rebounder.setTarget(3, 0, Direction.WEST);
                level.setBlockAndUpdate(o.offset(6, 1, 3), block("create:weighted_ejector").defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
                if (level.getBlockEntity(o.offset(6, 1, 3)) instanceof EjectorBlockEntity ejector)
                    ejector.setTarget(3, 0);
                level.setBlockAndUpdate(o.offset(6, 1, 4), block("create:creative_motor").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.NORTH));
            }),
            new Schematic("sticky_belt", new Vec3i(5, 5, 5), (level, o) -> {
                plate(level, o, 5, null);
                BlockState shaft = block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
                for (BlockPos pos : BlockPos.betweenClosed(o.offset(2, 1, 1), o.offset(4, 3, 3)))
                    level.setBlockAndUpdate(pos, Blocks.POLISHED_ANDESITE.defaultBlockState());
                for (BlockPos pos : List.of(o.offset(1, 1, 2), o.offset(1, 4, 2), o.offset(2, 4, 2), o.offset(3, 4, 2)))
                    level.setBlockAndUpdate(pos, shaft);
                level.setBlockAndUpdate(o.offset(1, 1, 3), block("create:creative_motor").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.NORTH));
                belt(level, AllItems.BELT_CONNECTOR, o.offset(1, 1, 2), o.offset(1, 4, 2));
                belt(level, AllItems.BELT_CONNECTOR, o.offset(2, 4, 2), o.offset(3, 4, 2));
                if (!(level.getBlockEntity(o.offset(1, 1, 2)) instanceof BeltBlockEntity bottom && bottom.isController()
                    && bottom.beltLength == 4))
                    failures.add("sticky_belt: the belt isn't linked");
            }),
            new Schematic("sticky_belt_scraper", new Vec3i(5, 5, 5), (level, o) -> {
                plate(level, o, 5, null);
                BlockState shaft = block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
                level.setBlockAndUpdate(o.offset(0, 3, 2), shaft);
                level.setBlockAndUpdate(o.offset(4, 3, 2), shaft);
                level.setBlockAndUpdate(o.offset(0, 1, 3), Blocks.POLISHED_ANDESITE.defaultBlockState());
                level.setBlockAndUpdate(o.offset(0, 2, 3), Blocks.POLISHED_ANDESITE.defaultBlockState());
                level.setBlockAndUpdate(o.offset(0, 3, 3), block("create:creative_motor").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.NORTH));
                belt(level, AllItems.BELT_CONNECTOR, o.offset(0, 3, 2), o.offset(4, 3, 2));
                StickyBelt.setChain(level, o.offset(0, 3, 2), BeltCoat.HONEY);
                level.setBlockAndUpdate(o.offset(2, 1, 2), Blocks.CHEST.defaultBlockState());
                level.setBlockAndUpdate(o.offset(2, 2, 2), StickyBlocks.SCRAPER.defaultBlockState());
                if (!StickyBelt.isSticky(level, o.offset(3, 3, 2)))
                    failures.add("sticky_belt_scraper: the belt isn't coated");
            }));

        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (int i = 0; i < schematics.size(); i++) {
                Schematic schematic = schematics.get(i);
                BlockPos origin = new BlockPos(i * 20, Y, 0);
                server.runOnServer(s -> schematic.build().accept(s.overworld(), origin));
                context.waitTicks(30);
                server.runOnServer(s -> {
                    ServerLevel level = s.overworld();
                    if (schematic.name().equals("apiary/intro")
                        && !(level.getBlockEntity(origin.offset(1, 1, 1)) instanceof ApiaryBlockEntity hive
                        && hive.isController() && hive.getWidth() == 3 && hive.getHeight() == 2))
                        failures.add("apiary/intro: the hive didn't join into 3x3x2");
                    // the field may have dried out meanwhile: build it again just before saving
                    if (schematic.name().equals("pollen_duster"))
                        schematic.build().accept(level, origin);
                    save(level, origin, schematic);
                });
            }
        }
        if (!failures.isEmpty())
            throw new AssertionError("Ponder schematics failed: " + failures);
        LOGGER.info("Ponder schematics written to {}", OUT);
    }

    /**
     * A belt between two shafts, placed with {@code item} as a player would (click one shaft, then the other), and
     * linked right away: Create links a belt's blocks on its first server tick, which the schematics' far-off chunks
     * don't get, and Ponder never does it.
     */
    private static void belt(ServerLevel level, Item item, BlockPos first, BlockPos second) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        for (BlockPos end : List.of(first, second))
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(end), Direction.UP, end, false)));
        BeltBlock.initBelt(level, first);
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

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }
}
