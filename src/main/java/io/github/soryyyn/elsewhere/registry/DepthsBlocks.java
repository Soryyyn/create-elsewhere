package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.depths.PlumbglobeBlock;
import io.github.soryyyn.elsewhere.depths.PlumbvineBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.HangingRootsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** The blocks of the void under the End, with their items. */
public final class DepthsBlocks {
    /** In the order of the creative tab. */
    public static final List<ItemLike> ITEMS = new ArrayList<>();

    public static final Block DRIFTSTONE = item("driftstone", Block::new, stone(MapColor.TERRACOTTA_PURPLE, SoundType.STONE));
    public static final Block DRIFTSTONE_BRICKS = item("driftstone_bricks", Block::new, stone(MapColor.TERRACOTTA_PURPLE, SoundType.STONE));
    public static final Block UNDERMOSS = item("undermoss", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
        .sound(SoundType.MOSS).strength(0.6F).lightLevel(state -> 3));
    public static final Block UNDERMOSS_STRANDS = item("undermoss_strands", HangingRootsBlock::new,
        plant(MapColor.COLOR_LIGHT_BLUE).replaceable().sound(SoundType.HANGING_ROOTS).offsetType(BlockBehaviour.OffsetType.XZ));
    public static final Block PLUMBWOOD_LOG = burns("plumbwood_log", RotatedPillarBlock::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.CHERRY_WOOD).strength(2), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
    public static final Block PLUMBWOOD_PLANKS = burns("plumbwood_planks", Block::new, wood(), ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
    public static final Block PLUMBWOOD_SLAB = burns("plumbwood_slab", SlabBlock::new, wood(), ContextIntProviders.COOKING_TIME_WOOD_SLABS);
    public static final Block PLUMBWOOD_FENCE = burns("plumbwood_fence", FenceBlock::new, wood().forceSolidOn(),
        ContextIntProviders.COOKING_TIME_WOOD_BLOCKS);
    public static final Block PLUMBWOOD_LEAVES = item("plumbwood_leaves", own -> new UntintedParticleLeavesBlock(0.02F,
        ColorParticleOption.create(DepthsParticles.VOID_MOTE, 0xFF8BDCF7), AmbientLeavesBlockSoundPlayer.noAmbientSound(), own),
        BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_LEAVES).mapColor(MapColor.COLOR_LIGHT_BLUE));
    public static final Block PLUMBVINE = item("plumbvine", PlumbvineBlock::new, plant(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.CAVE_VINES)
        .lightLevel(state -> state.getValue(PlumbvineBlock.BERRIES) ? 8 : 0));
    public static final Block PLUMBGLOBE = item("plumbglobe", PlumbglobeBlock::new, plant(MapColor.COLOR_PINK).sound(SoundType.SHROOMLIGHT)
        .lightLevel(state -> 14));

    public static final Block DARK_DRIFTSTONE = item("dark_driftstone", RotatedPillarBlock::new, stone(MapColor.COLOR_BLACK, SoundType.DEEPSLATE));
    public static final Block DARK_DRIFTSTONE_BRICKS =
        item("dark_driftstone_bricks", Block::new, stone(MapColor.COLOR_BLACK, SoundType.DEEPSLATE_BRICKS));
    public static final Block TIDESTONE = item("tidestone", RotatedPillarBlock::new, stone(MapColor.TERRACOTTA_BLACK, SoundType.DEEPSLATE));
    public static final Block TIDESTONE_BRICKS =
        item("tidestone_bricks", Block::new, stone(MapColor.TERRACOTTA_BLACK, SoundType.DEEPSLATE_BRICKS));
    public static final Block MOORING_IRON = item("mooring_iron", Block::new,
        stone(MapColor.COLOR_GRAY, SoundType.NETHERITE_BLOCK).strength(30, 1200));

    public static final Block DRIFTSILVER_ORE = item("driftsilver_ore", Block::new, stone(MapColor.TERRACOTTA_PURPLE, SoundType.STONE));
    public static final Block DRIFTSILVER_BLOCK = item("driftsilver_block", Block::new, stone(MapColor.ICE, SoundType.METAL));
    /** The crystal of the Shallows. So far only comets are made of it. */
    public static final Block LITTORITE_BLOCK = item("littorite_block", Block::new, crystal(MapColor.COLOR_PURPLE).lightLevel(state -> 8));
    public static final Block LITTORITE_CLUSTER = item("littorite_cluster", own -> new AmethystClusterBlock(7, 10, own),
        crystal(MapColor.COLOR_PURPLE).forceSolidOn().noOcclusion().lightLevel(state -> 6).pushReaction(PushReaction.POPPED));
    public static final Block PELAGITE_BLOCK = item("pelagite_block", Block::new, crystal(MapColor.COLOR_LIGHT_BLUE).lightLevel(state -> 10));
    public static final Block PELAGITE_CLUSTER = item("pelagite_cluster", own -> new AmethystClusterBlock(7, 10, own),
        crystal(MapColor.COLOR_LIGHT_BLUE).forceSolidOn().noOcclusion().lightLevel(state -> 10).pushReaction(PushReaction.POPPED));
    public static final Block UMBRITE_BLOCK = item("umbrite_block", Block::new, crystal(MapColor.COLOR_ORANGE).lightLevel(state -> 12));
    public static final Block UMBRITE_CLUSTER = item("umbrite_cluster", own -> new AmethystClusterBlock(7, 10, own),
        crystal(MapColor.COLOR_ORANGE).forceSolidOn().noOcclusion().lightLevel(state -> 12).pushReaction(PushReaction.POPPED));
    public static final Block UMBRITE_LAMP = item("umbrite_lamp", Block::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).sound(SoundType.LANTERN).strength(1).lightLevel(state -> 15));
    public static final Block HADALITE_BLOCK = item("hadalite_block", Block::new, crystal(MapColor.EMERALD).lightLevel(state -> 10));
    public static final Block HADALITE_CLUSTER = item("hadalite_cluster", own -> new AmethystClusterBlock(10, 10, own),
        crystal(MapColor.EMERALD).forceSolidOn().noOcclusion().lightLevel(state -> 9).pushReaction(PushReaction.POPPED));

    private DepthsBlocks() {
    }

    public static void register() {
    }

    private static BlockBehaviour.Properties stone(MapColor colour, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(colour).sound(sound).requiresCorrectToolForDrops().strength(3, 9);
    }

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PURPLE).sound(SoundType.CHERRY_WOOD).strength(2, 3).ignitedByLava();
    }

    private static BlockBehaviour.Properties crystal(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).sound(SoundType.AMETHYST).requiresCorrectToolForDrops().strength(1.5F);
    }

    private static BlockBehaviour.Properties plant(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).noCollision().instabreak().pushReaction(PushReaction.POPPED);
    }

    private static Block item(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
        Block block = ElsewhereBlocks.register(name, factory, properties);
        ITEMS.add(ElsewhereItems.registerBlock(name, block));
        return block;
    }

    private static Block burns(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties,
        ResourceKey<ContextIntProvider> time) {
        Block block = ElsewhereBlocks.register(name, factory, properties);
        ITEMS.add(ElsewhereItems.registerBlock(name, block, item -> item.cookingFuel(time)));
        return block;
    }
}
