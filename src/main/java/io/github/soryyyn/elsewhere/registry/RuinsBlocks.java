package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ruins.Accent;
import io.github.soryyyn.elsewhere.ruins.FlickerturfBlock;
import io.github.soryyyn.elsewhere.ruins.DriftingRubbleBlock;
import io.github.soryyyn.elsewhere.ruins.FlickergrassBlock;
import io.github.soryyyn.elsewhere.ruins.FrayingBlock;
import io.github.soryyyn.elsewhere.ruins.GlyphBlock;
import io.github.soryyyn.elsewhere.ruins.RisevineBlock;
import io.github.soryyyn.elsewhere.ruins.RisevinePlantBlock;
import io.github.soryyyn.elsewhere.ruins.TallFlickergrassBlock;
import io.github.soryyyn.elsewhere.ruins.UpwellBlock;
import io.github.soryyyn.elsewhere.ruins.UpwellBlockEntity;
import io.github.soryyyn.elsewhere.ruins.VoidglassBlock;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** The blocks of the Ruins, the End biome that fell up, with their items. */
public final class RuinsBlocks {
    /** In the order of the creative tab. */
    public static final List<ItemLike> ITEMS = new ArrayList<>();
    /** What Flickergrass and Risevine take root on. */
    public static final TagKey<Block> FLICKER_GROWS_ON =
        TagKey.create(Registries.BLOCK, CreateElsewhere.asResource("flicker_grows_on"));

    public static final Block FALLSTONE = item("fallstone", Block::new, stone());
    public static final Block FALLSTONE_STAIRS = stairs("fallstone_stairs", FALLSTONE);
    public static final Block FALLSTONE_SLAB = item("fallstone_slab", SlabBlock::new, stone());
    public static final Block FALLSTONE_WALL = item("fallstone_wall", WallBlock::new, stone().forceSolidOn());
    public static final Block FALLSTONE_BRICKS = item("fallstone_bricks", Block::new, stone());
    public static final Block CRACKED_FALLSTONE_BRICKS = item("cracked_fallstone_bricks", Block::new, stone());
    public static final Block FALLSTONE_BRICK_STAIRS = stairs("fallstone_brick_stairs", FALLSTONE_BRICKS);
    public static final Block FALLSTONE_BRICK_SLAB = item("fallstone_brick_slab", SlabBlock::new, stone());
    public static final Block FALLSTONE_BRICK_WALL =
        item("fallstone_brick_wall", WallBlock::new, stone().forceSolidOn());
    public static final Block FALLSTONE_TILES = item("fallstone_tiles", Block::new, stone());
    public static final Block FALLSTONE_TILE_STAIRS = stairs("fallstone_tile_stairs", FALLSTONE_TILES);
    public static final Block FALLSTONE_TILE_SLAB = item("fallstone_tile_slab", SlabBlock::new, stone());
    public static final Block FALLSTONE_PILLAR = item("fallstone_pillar", RotatedPillarBlock::new, stone());
    public static final Block CHISELED_FALLSTONE = item("chiseled_fallstone", Block::new, stone());

    /** Stone with a line of light in it. */
    public static final Map<Accent, Block> SEAMLIT_FALLSTONE = seamlit();

    /** Its glyphs light up as the player comes near. */
    public static final GlyphBlock GLYPH_FALLSTONE = item("glyph_fallstone", GlyphBlock::new, stone());
    /** Bricks that come apart into cubes at the top. */
    public static final FrayingBlock FRAYING_FALLSTONE_BRICKS =
        item("fraying_fallstone_bricks", FrayingBlock::new, stone().noOcclusion());
    /** Pieces of a wall that hang in the air. */
    public static final DriftingRubbleBlock DRIFTING_RUBBLE = item("drifting_rubble", DriftingRubbleBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).sound(SoundType.DEEPSLATE_BRICKS).strength(0.8F)
            .noOcclusion().dynamicShape().isValidSpawn((state, level, pos, type) -> false)
            .isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false));
    /** A window to stars that aren't there. */
    public static final VoidglassBlock VOIDGLASS = item("voidglass", VoidglassBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.HAT)
            .sound(SoundType.AMETHYST).strength(0.6F).lightLevel(state -> 4)
            .isValidSpawn((state, level, pos, type) -> false));
    /** A current that lifts whoever steps in. */
    public static final UpwellBlock UPWELL = item("upwell", UpwellBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.NETHERITE_BLOCK)
            .strength(3.5F, 1200F).requiresCorrectToolForDrops().lightLevel(state -> 13)
            .isValidSpawn((state, level, pos, type) -> false));

    public static final FlickerturfBlock FLICKERTURF = item("flickerturf", FlickerturfBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.WART_BLOCK).strength(0.9F));
    public static final FlickergrassBlock FLICKERGRASS = item("flickergrass", FlickergrassBlock::new,
        growth(SoundType.NETHER_SPROUTS).replaceable().offsetType(BlockBehaviour.OffsetType.XYZ));
    public static final TallFlickergrassBlock TALL_FLICKERGRASS = ElsewhereBlocks.register("tall_flickergrass",
        TallFlickergrassBlock::new,
        growth(SoundType.NETHER_SPROUTS).replaceable().offsetType(BlockBehaviour.OffsetType.XZ));
    /** Grows upward; climbable. */
    public static final RisevineBlock RISEVINE = item("risevine", RisevineBlock::new,
        growth(SoundType.WEEPING_VINES).randomTicks().lightLevel(state -> 8));
    public static final RisevinePlantBlock RISEVINE_PLANT = ElsewhereBlocks.register("risevine_plant",
        RisevinePlantBlock::new, growth(SoundType.WEEPING_VINES).lightLevel(state -> 3));

    public static final BlockEntityType<BlockEntity> GLYPH_ENTITY = drawn("glyph_fallstone", GLYPH_FALLSTONE);
    public static final BlockEntityType<BlockEntity> VOIDGLASS_ENTITY = drawn("voidglass", VOIDGLASS);
    public static final BlockEntityType<BlockEntity> RUBBLE_ENTITY = drawn("drifting_rubble", DRIFTING_RUBBLE);
    public static final BlockEntityType<UpwellBlockEntity> UPWELL_ENTITY = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("upwell"),
        FabricBlockEntityTypeBuilder.create(UpwellBlockEntity::new, UPWELL).build());

    static {
        BlockItem tall = ElsewhereItems.register("tall_flickergrass",
            properties -> new DoubleHighBlockItem(TALL_FLICKERGRASS, properties.useBlockDescriptionPrefix()));
        ITEMS.add(ITEMS.indexOf(RISEVINE.asItem()), tall);
    }

    private RuinsBlocks() {
    }

    public static void register() {
    }

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).instrument(NoteBlockInstrument.BASEDRUM)
            .sound(SoundType.DEEPSLATE_BRICKS).requiresCorrectToolForDrops().strength(2.5F, 9.0F);
    }

    private static BlockBehaviour.Properties growth(SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).noCollision().instabreak().sound(sound)
            .pushReaction(PushReaction.POPPED);
    }

    private static Map<Accent, Block> seamlit() {
        Map<Accent, Block> blocks = new EnumMap<>(Accent.class);
        for (Accent accent : Accent.values())
            blocks.put(accent, item(accent.getSerializedName() + "_seamlit_fallstone", RotatedPillarBlock::new,
                stone().lightLevel(state -> 9)));
        return blocks;
    }

    private static Block stairs(String name, Block of) {
        return item(name, properties -> new StairBlock(of.defaultBlockState(), properties), stone());
    }

    private static <T extends Block> T item(String name, Function<BlockBehaviour.Properties, T> factory,
        BlockBehaviour.Properties properties) {
        T block = ElsewhereBlocks.register(name, factory, properties);
        ITEMS.add(ElsewhereItems.registerBlock(name, block));
        return block;
    }

    /** A block entity that holds nothing: its block is drawn by a renderer. */
    private static BlockEntityType<BlockEntity> drawn(String name, Block block) {
        BlockEntityType<BlockEntity>[] type = new BlockEntityType[1];
        type[0] = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource(name),
            FabricBlockEntityTypeBuilder.<BlockEntity>create((pos, state) -> new BlockEntity(type[0], pos, state) {
            }, block).build());
        return type[0];
    }
}
