package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.end.EndBellBlock;
import io.github.soryyyn.elsewhere.end.EndBloomBlock;
import io.github.soryyyn.elsewhere.end.EndGrassBlock;
import io.github.soryyyn.elsewhere.end.EndPetalsBlock;
import io.github.soryyyn.elsewhere.end.GloamthornBlock;
import io.github.soryyyn.elsewhere.end.UpwellBlock;
import io.github.soryyyn.elsewhere.end.UpwellBlockEntity;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** The blocks of the End biomes, with their items. */
public final class EndBlocks {
    /** In the order of the creative tab. */
    public static final List<ItemLike> ITEMS = new ArrayList<>();
    /** What the grass of the End biomes takes root on. */
    public static final TagKey<Block> GRASS_GROWS_ON =
        TagKey.create(Registries.BLOCK, CreateElsewhere.asResource("end_grass_grows_on"));

    /** The stone of one biome in its shapes, and what grows there. */
    public record Set(Block stone, Block stairs, Block slab, Block wall, Block bricks, Block crackedBricks, Block brickStairs,
                      Block brickSlab, Block brickWall, Block pillar, Block chiseled, Block turf, Block grass, Block bell,
                      Block petals, Block leaves, Block bloom) {
        public List<Block> all() {
            return List.of(stone, stairs, slab, wall, bricks, crackedBricks, brickStairs, brickSlab, brickWall, pillar, chiseled,
                turf, grass, bell, petals, leaves, bloom);
        }
    }

    public static final Set FALLSTONE =
        set("fallstone", MapColor.TERRACOTTA_BLUE, SoundType.DEEPSLATE_BRICKS, "flicker", MapColor.COLOR_CYAN, MapColor.COLOR_PINK, 0xFFF47DB8);
    public static final Set SPIRESTONE =
        set("spirestone", MapColor.TERRACOTTA_MAGENTA, SoundType.DRIPSTONE_BLOCK, "dusk", MapColor.ICE, MapColor.GOLD, 0xFFFCCF55);
    public static final Set STEPSTONE =
        set("stepstone", MapColor.COLOR_LIGHT_GREEN, SoundType.BASALT, "deep", MapColor.COLOR_GREEN, MapColor.COLOR_RED, 0xFFFA9A7C);

    /** A current that lifts whoever steps in. */
    public static final UpwellBlock UPWELL = item("upwell", UpwellBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.NETHERITE_BLOCK)
            .strength(3.5F, 1200F).requiresCorrectToolForDrops().lightLevel(state -> 13)
            .isValidSpawn((state, level, pos, type) -> false));

    public static final BlockEntityType<UpwellBlockEntity> UPWELL_ENTITY = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, CreateElsewhere.asResource("upwell"),
        FabricBlockEntityTypeBuilder.create(UpwellBlockEntity::new, UPWELL).build());

    /** Sweats Gloam in the End. Only found on the spires. */
    public static final GloamthornBlock GLOAMTHORN = item("gloamthorn", GloamthornBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.POINTED_DRIPSTONE).strength(1.5F, 3)
            .requiresCorrectToolForDrops().randomTicks().noOcclusion().lightLevel(state -> 3).pushReaction(PushReaction.POPPED)
            .isRedstoneConductor((state, level, pos) -> false));

    private EndBlocks() {
    }

    public static void register() {
    }

    /** @param light the colour of the motes that rise there */
    private static Set set(String name, MapColor colour, SoundType sound, String plant, MapColor green, MapColor blossom, int light) {
        Block stone = item(name, Block::new, stone(colour, sound));
        Block stairs = stairs(name + "_stairs", stone, stone(colour, sound));
        Block slab = item(name + "_slab", SlabBlock::new, stone(colour, sound));
        Block wall = item(name + "_wall", WallBlock::new, stone(colour, sound).forceSolidOn());
        Block bricks = item(name + "_bricks", Block::new, stone(colour, sound));
        return new Set(stone, stairs, slab, wall, bricks,
            item("cracked_" + name + "_bricks", Block::new, stone(colour, sound)),
            stairs(name + "_brick_stairs", bricks, stone(colour, sound)),
            item(name + "_brick_slab", SlabBlock::new, stone(colour, sound)),
            item(name + "_brick_wall", WallBlock::new, stone(colour, sound).forceSolidOn()),
            item(name + "_pillar", RotatedPillarBlock::new, stone(colour, sound)),
            item("chiseled_" + name, Block::new, stone(colour, sound)),
            item(plant + "turf", Block::new, BlockBehaviour.Properties.of().mapColor(green).sound(SoundType.WART_BLOCK).strength(0.9F)),
            item(plant + "grass", EndGrassBlock::new, plant(green).replaceable().offsetType(BlockBehaviour.OffsetType.XYZ)),
            item(plant + "bell", own -> new EndBellBlock(light, own),
                plant(blossom).offsetType(BlockBehaviour.OffsetType.XZ).lightLevel(state -> 8)),
            item(plant + "petals", EndPetalsBlock::new, plant(blossom).sound(SoundType.PINK_PETALS)),
            item(plant + "leaves", own -> new UntintedParticleLeavesBlock(0.02F, EndBloomBlock.mote(light),
                AmbientLeavesBlockSoundPlayer.noAmbientSound(), own),
                BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_LEAVES).mapColor(blossom)),
            item(plant + "bloom", own -> new EndBloomBlock(light, own), BlockBehaviour.Properties.of().mapColor(blossom)
                .sound(SoundType.SHROOMLIGHT).strength(1).lightLevel(state -> 13)));
    }

    private static BlockBehaviour.Properties plant(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).noCollision().instabreak().sound(SoundType.NETHER_SPROUTS)
            .pushReaction(PushReaction.POPPED);
    }

    private static BlockBehaviour.Properties stone(MapColor colour, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(colour).instrument(NoteBlockInstrument.BASEDRUM).sound(sound)
            .requiresCorrectToolForDrops().strength(2.5F, 9.0F);
    }

    private static Block stairs(String name, Block of, BlockBehaviour.Properties properties) {
        return item(name, own -> new StairBlock(of.defaultBlockState(), own), properties);
    }

    private static <T extends Block> T item(String name, Function<BlockBehaviour.Properties, T> factory,
        BlockBehaviour.Properties properties) {
        T block = ElsewhereBlocks.register(name, factory, properties);
        ITEMS.add(ElsewhereItems.registerBlock(name, block));
        return block;
    }
}
