package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneportBlock;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import io.github.soryyyn.elsewhere.end.UmbraGrassBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

public final class ElsewhereBlocks {
    public static final DroneportBlock DRONEPORT = register("droneport", DroneportBlock::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_YELLOW)
            .sound(SoundType.METAL)
            .strength(2.0F)
            .noOcclusion()
            .isSuffocating((state, level, pos) -> false));

    private ElsewhereBlocks() {
    }

    /** Grows gloam copies of a mob from Gloam, turned by a shaft below. */
    public static final io.github.soryyyn.elsewhere.gloam.CloningChamberBlock CLONING_CHAMBER = register("cloning_chamber",
        io.github.soryyyn.elsewhere.gloam.CloningChamberBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GREEN)
            .sound(SoundType.METAL)
            .strength(3.0F)
            .requiresCorrectToolForDrops()
            .noOcclusion());

    // The End: Vestige, the stone of ruins someone left there, built like purpur
    public static final Block VESTIGE_BLOCK = register("vestige_block", Block::new, vestige());
    public static final RotatedPillarBlock VESTIGE_PILLAR = register("vestige_pillar", RotatedPillarBlock::new,
        vestige());
    public static final StairBlock VESTIGE_STAIRS = register("vestige_stairs",
        properties -> new StairBlock(VESTIGE_BLOCK.defaultBlockState(), properties) {
        }, vestige());
    public static final SlabBlock VESTIGE_SLAB = register("vestige_slab", SlabBlock::new, vestige().destroyTime(2.0F));
    public static final Block VESTIGE_BRICKS = register("vestige_bricks", Block::new, vestige());
    public static final StairBlock VESTIGE_BRICK_STAIRS = register("vestige_brick_stairs",
        properties -> new StairBlock(VESTIGE_BRICKS.defaultBlockState(), properties) {
        }, vestige());
    public static final SlabBlock VESTIGE_BRICK_SLAB = register("vestige_brick_slab", SlabBlock::new,
        vestige().destroyTime(2.0F));
    public static final WallBlock VESTIGE_BRICK_WALL = register("vestige_brick_wall", WallBlock::new,
        vestige().forceSolidOn());
    public static final Block CRACKED_VESTIGE_BRICKS = register("cracked_vestige_bricks", Block::new, vestige());
    /** Its carved lines glow, a little dimmer than a sea lantern. */
    public static final Block CARVED_VESTIGE = register("carved_vestige", Block::new,
        vestige().lightLevel(state -> 12));
    /** The biome's ground: End stone with grass on top, like nylium. */
    public static final UmbraGrassBlock UMBRA_GRASS = register("umbra_grass", UmbraGrassBlock::new,
        endStone().mapColor(MapColor.WARPED_NYLIUM).sound(SoundType.NYLIUM).randomTicks());
    /** End stone with Gloam soaked into it, round the Gloam pools. */
    public static final Block GLOAM_STAINED_END_STONE = register("gloam_stained_end_stone", Block::new,
        endStone().mapColor(MapColor.COLOR_PURPLE));

    public static void register() {
    }

    /** Purpur's properties, in Vestige's grey. */
    private static BlockBehaviour.Properties vestige() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.DEEPSLATE)
            .instrument(NoteBlockInstrument.BASEDRUM)
            .requiresCorrectToolForDrops()
            .strength(1.5F, 6.0F);
    }

    /** End stone's properties. */
    private static BlockBehaviour.Properties endStone() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.SAND)
            .instrument(NoteBlockInstrument.BASEDRUM)
            .requiresCorrectToolForDrops()
            .strength(3.0F, 9.0F);
    }

    private static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory,
        BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
    }
}
