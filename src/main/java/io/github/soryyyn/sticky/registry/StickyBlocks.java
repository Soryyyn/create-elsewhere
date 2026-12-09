package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.duster.PollenDusterBlock;
import io.github.soryyyn.sticky.hive.ApiaryBlock;
import io.github.soryyyn.sticky.honey.RoyalJellyBlock;
import io.github.soryyyn.sticky.rebound.SlimeRebounderBlock;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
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

    /** Like a honey block, of Royal Jelly. */
    public static final RoyalJellyBlock ROYAL_JELLY_BLOCK = register("royal_jelly_block", RoyalJellyBlock::new,
        BlockBehaviour.Properties.ofFullCopy(Blocks.HONEY_BLOCK).mapColor(MapColor.COLOR_ORANGE));

    /** Blows pollen over the crops in front of it. */
    public static final PollenDusterBlock POLLEN_DUSTER = register("pollen_duster", PollenDusterBlock::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_YELLOW)
            .sound(SoundType.METAL)
            .strength(2.0F)
            .noOcclusion());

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
