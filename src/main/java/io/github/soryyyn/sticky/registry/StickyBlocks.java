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

    /** Slime squashed to store rotation; joins like Create's fluid tanks. */
    public static final io.github.soryyyn.sticky.slimeline.SlimeAccumulatorBlock SLIME_ACCUMULATOR = register(
        "slime_accumulator", io.github.soryyyn.sticky.slimeline.SlimeAccumulatorBlock::new,
        BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_ORANGE)
            .sound(SoundType.COPPER)
            .strength(3.0F)
            .requiresCorrectToolForDrops()
            .noOcclusion()
            .isSuffocating((state, level, pos) -> false));

    /** Charges the Slime Accumulator or Slimeline it sits on, turned by a shaft. */
    public static final io.github.soryyyn.sticky.slimeline.SqueezerBlock SQUEEZER = register("squeezer",
        io.github.soryyyn.sticky.slimeline.SqueezerBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_ORANGE)
            .sound(SoundType.COPPER)
            .strength(2.0F)
            .requiresCorrectToolForDrops()
            .noOcclusion());

    /** Turns the charge of the Slime Accumulator or Slimeline it sits on back into rotation. */
    public static final io.github.soryyyn.sticky.slimeline.OozeEngineBlock OOZE_ENGINE = register("ooze_engine",
        io.github.soryyyn.sticky.slimeline.OozeEngineBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_ORANGE)
            .sound(SoundType.COPPER)
            .strength(2.0F)
            .requiresCorrectToolForDrops()
            .noOcclusion());

    /** Holds Slimeline hoses up; joins the Slime Accumulators it touches. */
    public static final io.github.soryyyn.sticky.slimeline.SlimelinePylonBlock SLIMELINE_PYLON = register(
        "slimeline_pylon", io.github.soryyyn.sticky.slimeline.SlimelinePylonBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_ORANGE)
            .sound(SoundType.COPPER)
            .strength(2.0F)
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
