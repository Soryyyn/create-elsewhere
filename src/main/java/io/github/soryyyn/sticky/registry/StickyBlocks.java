package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.droneport.DroneportBlock;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

public final class StickyBlocks {
    public static final DroneportBlock DRONEPORT = register("droneport", DroneportBlock::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_YELLOW)
            .sound(SoundType.METAL)
            .strength(2.0F)
            .noOcclusion()
            .isSuffocating((state, level, pos) -> false));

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

    private StickyBlocks() {
    }

    /** Grows ooze copies of a mob from Mysterious Ooze, turned by a shaft below. */
    public static final io.github.soryyyn.sticky.ooze.CloningChamberBlock CLONING_CHAMBER = register("cloning_chamber",
        io.github.soryyyn.sticky.ooze.CloningChamberBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_GREEN)
            .sound(SoundType.METAL)
            .strength(3.0F)
            .requiresCorrectToolForDrops()
            .noOcclusion());

    public static void register() {
    }

    private static <T extends Block> T register(String name, Function<BlockBehaviour.Properties, T> factory,
        BlockBehaviour.Properties properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CreateSticky.asResource(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
    }
}
