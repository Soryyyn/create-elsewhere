package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.hive.ApiaryBlock;
import io.github.soryyyn.sticky.rebound.SlimeRebounderBlock;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class StickyBlocks {
    public static final ApiaryBlock APIARY = register("apiary", ApiaryBlock::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_YELLOW)
            .sound(SoundType.WOOD)
            .strength(2.0F)
            .noOcclusion()
            .isSuffocating((state, level, pos) -> false));

    /** Throws on what an ejector throws at it. */
    public static final SlimeRebounderBlock SLIME_REBOUNDER = register("slime_rebounder", SlimeRebounderBlock::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.GRASS)
            .sound(SoundType.SLIME_BLOCK)
            .strength(1.5F)
            .noOcclusion());

    /** Records a Linked Controller onto a blank Wax Cylinder. */
    public static final io.github.soryyyn.sticky.wax.WaxRecorderBlock WAX_RECORDER = register("wax_recorder",
        io.github.soryyyn.sticky.wax.WaxRecorderBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_YELLOW)
            .sound(SoundType.METAL)
            .strength(2.0F)
            .noOcclusion());

    /** Plays a recorded Wax Cylinder on Redstone Link, turned by a shaft. */
    public static final io.github.soryyyn.sticky.wax.CylinderPlayerBlock CYLINDER_PLAYER = register("cylinder_player",
        io.github.soryyyn.sticky.wax.CylinderPlayerBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_YELLOW)
            .sound(SoundType.METAL)
            .strength(2.0F)
            .noOcclusion());

    /** A beehive for vanilla bees that fills combs instead of a honey level. */
    public static final io.github.soryyyn.sticky.harvest.CombHiveBlock COMB_HIVE = register("comb_hive",
        io.github.soryyyn.sticky.harvest.CombHiveBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD)
            .sound(SoundType.WOOD)
            .strength(0.6F)
            .ignitedByLava());

    /** A Magma Burner's cage without a cube. */
    public static final io.github.soryyyn.sticky.magma.EmptyMagmaBurnerBlock EMPTY_MAGMA_BURNER = register(
        "empty_magma_burner", io.github.soryyyn.sticky.magma.EmptyMagmaBurnerBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .sound(SoundType.NETHERITE_BLOCK)
            .strength(2.0F)
            .requiresCorrectToolForDrops()
            .noOcclusion());
    /** A caged magma cube: Create's blaze burner for magma cubes, eating whatever it is fed. */
    public static final io.github.soryyyn.sticky.magma.MagmaBurnerBlock MAGMA_BURNER = register("magma_burner",
        io.github.soryyyn.sticky.magma.MagmaBurnerBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .sound(SoundType.NETHERITE_BLOCK)
            .strength(2.0F)
            .requiresCorrectToolForDrops()
            .noOcclusion()
            .lightLevel(io.github.soryyyn.sticky.magma.MagmaBurnerBlock::light));
    /** A pumpjack: pumps Liquid Slime up on a slime chunk, Liquid Magma in the basalt deltas. */
    public static final io.github.soryyyn.sticky.ooze.OozeWellBlock OOZE_WELL = register("ooze_well",
        io.github.soryyyn.sticky.ooze.OozeWellBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .sound(SoundType.METAL)
            .strength(2.0F)
            .requiresCorrectToolForDrops()
            .pushReaction(PushReaction.IMMOVEABLE)
            .noOcclusion());
    /** The Ooze Well's samson post and the space its beam swings through. */
    public static final io.github.soryyyn.sticky.ooze.OozeWellPartBlock OOZE_WELL_PART = register("ooze_well_part",
        io.github.soryyyn.sticky.ooze.OozeWellPartBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .sound(SoundType.METAL)
            .strength(2.0F)
            .noLootTable()
            .pushReaction(PushReaction.IMMOVEABLE)
            .noOcclusion());
    /** The Ooze Well's wellhead, where pumps take what it pumped. */
    public static final io.github.soryyyn.sticky.ooze.OozeWellheadBlock OOZE_WELLHEAD = register("ooze_wellhead",
        io.github.soryyyn.sticky.ooze.OozeWellheadBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .sound(SoundType.METAL)
            .strength(2.0F)
            .noLootTable()
            .pushReaction(PushReaction.IMMOVEABLE)
            .noOcclusion());
    /** Carries Magma Burners' heat to the basins and boilers sitting on it. */
    public static final io.github.soryyyn.sticky.heat.HeatPipeBlock HEAT_PIPE = register("heat_pipe",
        io.github.soryyyn.sticky.heat.HeatPipeBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .sound(SoundType.METAL)
            .strength(1.5F)
            .requiresCorrectToolForDrops()
            .noOcclusion()
            .lightLevel(io.github.soryyyn.sticky.heat.HeatPipeBlock::light));

    private StickyBlocks() {
    }

    public static void register() {
    }

    private static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory,
        BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CreateSticky.asResource(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
    }
}
