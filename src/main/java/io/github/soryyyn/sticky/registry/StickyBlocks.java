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
    /** A well pump: pumps Liquid Slime up on a slime chunk, Liquid Magma in the basalt deltas. */
    public static final io.github.soryyyn.sticky.ooze.OozeWellBlock OOZE_WELL = register("ooze_well",
        io.github.soryyyn.sticky.ooze.OozeWellBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .sound(SoundType.METAL)
            .strength(2.0F)
            .requiresCorrectToolForDrops()
            .pushReaction(PushReaction.IMMOVEABLE)
            .noOcclusion());

    /** A shaft end a Bendy Shaft hangs from; the Bendy Shaft item makes it from a plain shaft. */
    public static final io.github.soryyyn.sticky.bendy.BendyCouplingBlock BENDY_COUPLING = register("bendy_coupling",
        io.github.soryyyn.sticky.bendy.BendyCouplingBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .sound(SoundType.SLIME_BLOCK)
            .strength(1.5F)
            .noOcclusion());
    /** A sulfur brick hood over a basin with a sulfur cube in its bell: blasts what is in the basin with TNT. */
    public static final io.github.soryyyn.sticky.detonation.DetonationHoodBlock DETONATION_HOOD = register(
        "detonation_hood", io.github.soryyyn.sticky.detonation.DetonationHoodBlock::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_YELLOW)
            .sound(SoundType.STONE)
            .strength(3.0F, 12.0F)
            .requiresCorrectToolForDrops()
            .noOcclusion());
    /** Set off with redstone, clears a 3x3 tunnel 16 deep in front of it. */
    public static final io.github.soryyyn.sticky.charge.MiningChargeBlock TUNNEL_CHARGE = register("tunnel_charge",
        p -> new io.github.soryyyn.sticky.charge.MiningChargeBlock(
            io.github.soryyyn.sticky.charge.MiningChargeBlock.Shape.TUNNEL, p),
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).instabreak().sound(SoundType.GRASS));
    /** Set off with redstone, clears a flat 9x9 layer in front of it. */
    public static final io.github.soryyyn.sticky.charge.MiningChargeBlock LAYER_CHARGE = register("layer_charge",
        p -> new io.github.soryyyn.sticky.charge.MiningChargeBlock(
            io.github.soryyyn.sticky.charge.MiningChargeBlock.Shape.LAYER, p),
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).instabreak().sound(SoundType.GRASS));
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
