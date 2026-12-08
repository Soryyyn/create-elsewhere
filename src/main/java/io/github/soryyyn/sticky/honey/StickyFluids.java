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
 */
public final class StickyFluids {
    private static final FluidEntry ROYAL_JELLY_ENTRY = new FluidEntry();
    public static final FlowableFluid ROYAL_JELLY = fluid("royal_jelly", ROYAL_JELLY_ENTRY.still);
    public static final FlowableFluid FLOWING_ROYAL_JELLY = fluid("flowing_royal_jelly", ROYAL_JELLY_ENTRY.flowing);
    public static final FluidBlock ROYAL_JELLY_BLOCK = block("royal_jelly");
    public static final BucketItem ROYAL_JELLY_BUCKET = bucket("royal_jelly_bucket");

    static {
        ROYAL_JELLY_ENTRY.block = ROYAL_JELLY_BLOCK;
        ROYAL_JELLY_ENTRY.bucket = ROYAL_JELLY_BUCKET;
    }

    private StickyFluids() {
    }

    public static void register() {
    }

    private static FlowableFluid fluid(String name, FlowableFluid fluid) {
        return Registry.register(BuiltInRegistries.FLUID, ResourceKey.create(Registries.FLUID,
            CreateSticky.asResource(name)), fluid);
    }

    private static FluidBlock block(String name) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CreateSticky.asResource(name));
        return Registry.register(BuiltInRegistries.BLOCK, key, new FluidBlock(ROYAL_JELLY,
            BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_ORANGE).setId(key)));
    }

    private static BucketItem bucket(String name) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CreateSticky.asResource(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new BucketItem(ROYAL_JELLY,
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).setId(key)));
    }

    public static boolean isRoyalJelly(Fluid fluid) {
        return fluid.isSame(ROYAL_JELLY);
    }
}
