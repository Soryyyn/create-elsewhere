package io.github.soryyyn.sticky.honey;

import com.zurrtum.create.infrastructure.fluids.FlowableFluid;
import com.zurrtum.create.infrastructure.fluids.FluidBlock;
import com.zurrtum.create.infrastructure.fluids.FluidEntry;
import io.github.soryyyn.sticky.CreateSticky;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;

/**
 * Royal Jelly: a Create fluid (pipes, tanks, spouts, buckets) mixed from honey, pollen and glow berries over a
 * superheated blaze burner. Bees of a hive running on it fly 1.5 times as fast.
 * Molten Wax: honeycomb melted in a heated mixer. Fills Beeswax Polish and casts blank Wax Cylinders.
 */
public final class StickyFluids {
    private static final FluidEntry ROYAL_JELLY_ENTRY = new FluidEntry();
    public static final FlowableFluid ROYAL_JELLY = fluid("royal_jelly", ROYAL_JELLY_ENTRY.still);
    public static final FlowableFluid FLOWING_ROYAL_JELLY = fluid("flowing_royal_jelly", ROYAL_JELLY_ENTRY.flowing);
    public static final FluidBlock ROYAL_JELLY_BLOCK = block("royal_jelly", ROYAL_JELLY, MapColor.COLOR_ORANGE);
    public static final BucketItem ROYAL_JELLY_BUCKET = bucket("royal_jelly_bucket", ROYAL_JELLY);

    private static final FluidEntry MOLTEN_WAX_ENTRY = new FluidEntry();
    public static final FlowableFluid MOLTEN_WAX = fluid("molten_wax", MOLTEN_WAX_ENTRY.still);
    public static final FlowableFluid FLOWING_MOLTEN_WAX = fluid("flowing_molten_wax", MOLTEN_WAX_ENTRY.flowing);
    public static final FluidBlock MOLTEN_WAX_BLOCK = block("molten_wax", MOLTEN_WAX, MapColor.SAND);
    public static final BucketItem MOLTEN_WAX_BUCKET = bucket("molten_wax_bucket", MOLTEN_WAX);

    static {
        ROYAL_JELLY_ENTRY.block = ROYAL_JELLY_BLOCK;
        ROYAL_JELLY_ENTRY.bucket = ROYAL_JELLY_BUCKET;
        MOLTEN_WAX_ENTRY.block = MOLTEN_WAX_BLOCK;
        MOLTEN_WAX_ENTRY.bucket = MOLTEN_WAX_BUCKET;
    }

    private StickyFluids() {
    }

    public static void register() {
    }

    private static FlowableFluid fluid(String name, FlowableFluid fluid) {
        return Registry.register(BuiltInRegistries.FLUID, ResourceKey.create(Registries.FLUID,
            CreateSticky.asResource(name)), fluid);
    }

    private static FluidBlock block(String name, FlowableFluid fluid, MapColor color) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CreateSticky.asResource(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, new FluidBlock(fluid,
            BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(color).setId(key)));
    }

    private static BucketItem bucket(String name, FlowableFluid fluid) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CreateSticky.asResource(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new BucketItem(fluid,
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).setId(key)));
    }

    public static boolean isRoyalJelly(Fluid fluid) {
        return fluid.isSame(ROYAL_JELLY);
    }
}
