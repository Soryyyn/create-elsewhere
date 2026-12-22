package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.drift.BlockOfUnstableMatter;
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
import net.minecraft.world.level.pathfinder.PathType;

public final class ElsewhereBlocks {
    private ElsewhereBlocks() {
    }

    /** Grows unstable copies of a mob from Unstable Matter. */
    public static final io.github.soryyyn.elsewhere.unstablematter.CloningChamberBlock CLONING_CHAMBER = register("cloning_chamber",
        io.github.soryyyn.elsewhere.unstablematter.CloningChamberBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_PURPLE)
            .sound(SoundType.METAL)
            .strength(3.0F)
            .requiresCorrectToolForDrops()
            .noOcclusion());

    /** Everything flies through it and keeps its speed. */
    public static final BlockOfUnstableMatter BLOCK_OF_UNSTABLE_MATTER = register("unstable_matter_block", BlockOfUnstableMatter::new,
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

    public static void register() {
        // not POWDER_SNOW: mobs still walk over that, and would drop in
        LandPathTypeRegistry.register(BLOCK_OF_UNSTABLE_MATTER, PathType.DAMAGING, null);
    }

    static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory,
        BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
    }
}
