package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ruins.FlickergrassBlock;
import io.github.soryyyn.elsewhere.ruins.UpwellBlock;
import io.github.soryyyn.elsewhere.ruins.UpwellBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** The blocks of the Ruins, with their items. */
public final class RuinsBlocks {
    /** In the order of the creative tab. */
    public static final List<ItemLike> ITEMS = new ArrayList<>();
    /** What Flickergrass takes root on. */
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
    public static final Block FALLSTONE_PILLAR = item("fallstone_pillar", RotatedPillarBlock::new, stone());
    public static final Block CHISELED_FALLSTONE = item("chiseled_fallstone", Block::new, stone());

    /** A current that lifts whoever steps in. */
    public static final UpwellBlock UPWELL = item("upwell", UpwellBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.NETHERITE_BLOCK)
            .strength(3.5F, 1200F).requiresCorrectToolForDrops().lightLevel(state -> 13)
            .isValidSpawn((state, level, pos, type) -> false));

    public static final Block FLICKERTURF = item("flickerturf", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).sound(SoundType.WART_BLOCK).strength(0.9F));
    public static final FlickergrassBlock FLICKERGRASS = item("flickergrass", FlickergrassBlock::new,
        growth(SoundType.NETHER_SPROUTS).replaceable().offsetType(BlockBehaviour.OffsetType.XYZ));

    public static final BlockEntityType<UpwellBlockEntity> UPWELL_ENTITY = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("upwell"),
        FabricBlockEntityTypeBuilder.create(UpwellBlockEntity::new, UPWELL).build());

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

    private static Block stairs(String name, Block of) {
        return item(name, properties -> new StairBlock(of.defaultBlockState(), properties), stone());
    }

    private static <T extends Block> T item(String name, Function<BlockBehaviour.Properties, T> factory,
        BlockBehaviour.Properties properties) {
        T block = ElsewhereBlocks.register(name, factory, properties);
        ITEMS.add(ElsewhereItems.registerBlock(name, block));
        return block;
    }
}
