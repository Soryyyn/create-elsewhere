package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneportBlock;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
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

    /** Grows ooze copies of a mob from Mysterious Ooze, turned by a shaft below. */
    public static final io.github.soryyyn.elsewhere.ooze.CloningChamberBlock CLONING_CHAMBER = register("cloning_chamber",
        io.github.soryyyn.elsewhere.ooze.CloningChamberBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GREEN)
            .sound(SoundType.METAL)
            .strength(3.0F)
            .requiresCorrectToolForDrops()
            .noOcclusion());

    public static void register() {
    }

    private static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory,
        BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
    }
}
