package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.drift.BlockOfGloam;
import io.github.soryyyn.elsewhere.funnel.GloamFunnelBlock;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlock;
import io.github.soryyyn.elsewhere.gullet.GloamGulletEdgeBlock;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlock;
import java.util.function.Function;
import net.fabricmc.fabric.api.registry.LandPathTypeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;

public final class ElsewhereBlocks {
    private ElsewhereBlocks() {
    }

    /** Grows gloam copies of a mob from Gloam. */
    public static final io.github.soryyyn.elsewhere.gloam.CloningChamberBlock CLONING_CHAMBER = register("cloning_chamber",
        io.github.soryyyn.elsewhere.gloam.CloningChamberBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE)
            .sound(SoundType.METAL)
            .strength(3.0F)
            .requiresCorrectToolForDrops()
            .noOcclusion());

    /** Lowers a hose into the void under the End and draws Gloam from it. */
    public static final io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlock ABYSSAL_PULLEY = register("abyssal_pulley",
        io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .sound(SoundType.NETHERITE_BLOCK)
            .strength(3.5F, 1200F)
            .requiresCorrectToolForDrops()
            .noOcclusion());

    /** Sends packages to other Gloam Gullets, in any dimension. The front of nine blocks. */
    public static final GloamGulletBlock GLOAM_GULLET = register("gloam_gullet", GloamGulletBlock::new, opened());

    /** The other eight blocks of a Gloam Gullet. It has no item. */
    public static final GloamGulletEdgeBlock GLOAM_GULLET_EDGE = register("gloam_gullet_edge", GloamGulletEdgeBlock::new,
        opened().noLootTable());

    /** Passes liquids on to other Gloam Siphons, in any dimension. */
    public static final GloamSiphonBlock GLOAM_SIPHON = register("gloam_siphon", GloamSiphonBlock::new, opened());

    /** Swallows items off a belt, and the one it is linked to spits them out. */
    public static final GloamFunnelBlock GLOAM_FUNNEL = register("gloam_funnel", GloamFunnelBlock::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .sound(SoundType.NETHERITE_BLOCK)
            .strength(3.0F)
            .requiresCorrectToolForDrops()
            .pushReaction(PushReaction.IMMOVEABLE)
            .noOcclusion());

    /** Everything flies through it and keeps its speed. */
    public static final BlockOfGloam BLOCK_OF_GLOAM = register("gloam_block", BlockOfGloam::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .sound(SoundType.WOOL)
            .strength(0.3F)
            .noCollision()
            // without a collision shape rain would fall through it
            .forceSolidOn()
            .isValidSpawn((state, level, pos, type) -> false)
            .isRedstoneConductor((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false)
            .isViewBlocking((state, level, pos, box) -> false));

    /** What a bucket of Gloam opens: it lights up then. */
    private static BlockBehaviour.Properties opened() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_BLACK)
            .sound(SoundType.NETHERITE_BLOCK)
            .strength(3.5F, 1200F)
            .requiresCorrectToolForDrops()
            .pushReaction(PushReaction.IMMOVEABLE)
            .lightLevel(state -> state.getValue(GloamGulletBlock.OPEN) ? 7 : 0)
            .isValidSpawn((state, level, pos, type) -> false)
            .noOcclusion();
    }

    public static void register() {
        // not POWDER_SNOW: mobs still walk over that, and would drop in
        LandPathTypeRegistry.register(BLOCK_OF_GLOAM, PathType.DAMAGING, null);
    }

    private static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory,
        BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
    }
}
