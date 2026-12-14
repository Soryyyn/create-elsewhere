package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneportBlock;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import io.github.soryyyn.elsewhere.end.UmbraGrassBlock;
import io.github.soryyyn.elsewhere.end.UmbraSaplingBlock;
import io.github.soryyyn.elsewhere.end.UmbraWood;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.material.PushReaction;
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

    // The End: Umbra wood, built like poplar; it doesn't burn (UmbraWood)
    public static final RotatedPillarBlock UMBRA_LOG = register("umbra_log", RotatedPillarBlock::new,
        log(MapColor.TERRACOTTA_BLUE, MapColor.COLOR_BLACK));
    public static final RotatedPillarBlock UMBRA_WOOD = register("umbra_wood", RotatedPillarBlock::new,
        log(MapColor.COLOR_BLACK, MapColor.COLOR_BLACK));
    public static final RotatedPillarBlock STRIPPED_UMBRA_LOG = register("stripped_umbra_log",
        RotatedPillarBlock::new, log(MapColor.TERRACOTTA_BLUE, MapColor.TERRACOTTA_BLUE));
    public static final RotatedPillarBlock STRIPPED_UMBRA_WOOD = register("stripped_umbra_wood",
        RotatedPillarBlock::new, log(MapColor.TERRACOTTA_BLUE, MapColor.TERRACOTTA_BLUE));
    public static final Block UMBRA_PLANKS = register("umbra_planks", Block::new, umbra().strength(2.0F, 3.0F)
        .sound(SoundType.WOOD));
    public static final StairBlock UMBRA_STAIRS = register("umbra_stairs",
        properties -> new StairBlock(UMBRA_PLANKS.defaultBlockState(), properties) {
        }, BlockBehaviour.Properties.ofLegacyCopy(UMBRA_PLANKS));
    public static final SlabBlock UMBRA_SLAB = register("umbra_slab", SlabBlock::new,
        BlockBehaviour.Properties.ofLegacyCopy(UMBRA_PLANKS));
    public static final FenceBlock UMBRA_FENCE = register("umbra_fence", FenceBlock::new,
        umbra().strength(2.0F, 3.0F).sound(SoundType.WOOD));
    public static final FenceGateBlock UMBRA_FENCE_GATE = register("umbra_fence_gate",
        properties -> new FenceGateBlock(UmbraWood.WOOD_TYPE, properties),
        umbra().forceSolidOn().strength(2.0F, 3.0F));
    public static final DoorBlock UMBRA_DOOR = register("umbra_door",
        properties -> new DoorBlock(UmbraWood.SET_TYPE, properties) {
        }, umbra().strength(3.0F).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final TrapDoorBlock UMBRA_TRAPDOOR = register("umbra_trapdoor",
        properties -> new TrapDoorBlock(UmbraWood.SET_TYPE, properties) {
        }, umbra().strength(3.0F).noOcclusion().isValidSpawn((state, level, pos, type) -> false));
    public static final PressurePlateBlock UMBRA_PRESSURE_PLATE = register("umbra_pressure_plate",
        properties -> new PressurePlateBlock(UmbraWood.SET_TYPE, properties) {
        }, umbra().forceSolidOn().noCollision().strength(0.5F).pushReaction(PushReaction.POPPED));
    public static final ButtonBlock UMBRA_BUTTON = register("umbra_button",
        properties -> new ButtonBlock(UmbraWood.SET_TYPE, 30, properties) {
        }, BlockBehaviour.Properties.of().noCollision().strength(0.5F).pushReaction(PushReaction.POPPED));
    public static final StandingSignBlock UMBRA_SIGN = register("umbra_sign",
        properties -> new StandingSignBlock(UmbraWood.WOOD_TYPE, properties), sign());
    public static final WallSignBlock UMBRA_WALL_SIGN = register("umbra_wall_sign",
        properties -> new WallSignBlock(UmbraWood.WOOD_TYPE, properties), wallVariant(UMBRA_SIGN, sign()));
    public static final CeilingHangingSignBlock UMBRA_HANGING_SIGN = register("umbra_hanging_sign",
        properties -> new CeilingHangingSignBlock(UmbraWood.WOOD_TYPE, properties), sign());
    public static final WallHangingSignBlock UMBRA_WALL_HANGING_SIGN = register("umbra_wall_hanging_sign",
        properties -> new WallHangingSignBlock(UmbraWood.WOOD_TYPE, properties),
        wallVariant(UMBRA_HANGING_SIGN, sign()));
    public static final ShelfBlock UMBRA_SHELF = register("umbra_shelf", ShelfBlock::new,
        umbra().sound(SoundType.SHELF).strength(2.0F, 3.0F));
    /** Not tinted by the biome: Umbra Grass's colour, so the trees match the ground. */
    public static final UntintedParticleLeavesBlock UMBRA_LEAVES = register("umbra_leaves",
        properties -> new UntintedParticleLeavesBlock(0.01F,
            ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFF5E8A93),
            AmbientLeavesBlockSoundPlayer.noAmbientSound(), properties),
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_CYAN)
            .strength(0.2F)
            .randomTicks()
            .sound(SoundType.POPLAR_LEAVES)
            .noOcclusion()
            .isValidSpawn((state, level, pos, type) -> false)
            .isSuffocating((state, level, pos) -> false)
            .pushReaction(PushReaction.POPPED)
            .isRedstoneConductor((state, level, pos) -> false));
    public static final UmbraSaplingBlock UMBRA_SAPLING = register("umbra_sapling", UmbraSaplingBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).noCollision().randomTicks().instabreak()
            .sound(SoundType.GRASS).pushReaction(PushReaction.POPPED));
    public static final FlowerPotBlock POTTED_UMBRA_SAPLING = register("potted_umbra_sapling",
        properties -> new FlowerPotBlock(UMBRA_SAPLING, properties),
        BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.POPPED));

    public static void register() {
    }

    /** Poplar wood's properties, in Umbra's dark violet, without {@code ignitedByLava}: it doesn't burn. */
    private static BlockBehaviour.Properties umbra() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.TERRACOTTA_BLUE)
            .instrument(NoteBlockInstrument.BASS);
    }

    /** A log's properties: {@code top} when it stands, {@code side} when it lies. */
    private static BlockBehaviour.Properties log(MapColor top, MapColor side) {
        return BlockBehaviour.Properties.of()
            .mapColor(state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? top : side)
            .instrument(NoteBlockInstrument.BASS)
            .strength(2.0F)
            .sound(SoundType.WOOD);
    }

    private static BlockBehaviour.Properties sign() {
        return umbra().forceSolidOn().noCollision().strength(1.0F);
    }

    /** A wall sign drops and is named as its standing sign, as vanilla's are. */
    private static BlockBehaviour.Properties wallVariant(Block standing, BlockBehaviour.Properties properties) {
        return properties.overrideLootTable(standing.getLootTable()).overrideDescription(standing.getDescriptionId());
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
