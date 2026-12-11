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
 * Molten Wax: a Create fluid (pipes, tanks, spouts, buckets), honeycomb melted in a heated mixer. Waxes with a fan,
 * fills Grease Syringes and casts blank Wax Cylinders; it is water, as Create's honey is, and thick ({@link ThickFluids}). Mysterious Ooze
 * is the same kind of fluid, for the Cloning Chamber.
 */
public final class StickyFluids {
    private static final FluidEntry MOLTEN_WAX_ENTRY = new FluidEntry();
    public static final FlowableFluid MOLTEN_WAX = fluid("molten_wax", MOLTEN_WAX_ENTRY.still);
    public static final FlowableFluid FLOWING_MOLTEN_WAX = fluid("flowing_molten_wax", MOLTEN_WAX_ENTRY.flowing);
    public static final FluidBlock MOLTEN_WAX_BLOCK = block("molten_wax", MOLTEN_WAX, MapColor.SAND);
    public static final BucketItem MOLTEN_WAX_BUCKET = bucket("molten_wax_bucket", MOLTEN_WAX);

    /** Mysterious Ooze: slime balls stirred in a mixer; a Cloning Chamber grows its copies from it. */
    private static final FluidEntry OOZE_ENTRY = new FluidEntry();
    public static final FlowableFluid MYSTERIOUS_OOZE = fluid("mysterious_ooze", OOZE_ENTRY.still);
    public static final FlowableFluid FLOWING_MYSTERIOUS_OOZE = fluid("flowing_mysterious_ooze", OOZE_ENTRY.flowing);
    public static final FluidBlock MYSTERIOUS_OOZE_BLOCK = block("mysterious_ooze", MYSTERIOUS_OOZE, MapColor.COLOR_GREEN);
    public static final BucketItem MYSTERIOUS_OOZE_BUCKET = bucket("mysterious_ooze_bucket", MYSTERIOUS_OOZE);

    static {
        MOLTEN_WAX_ENTRY.block = MOLTEN_WAX_BLOCK;
        MOLTEN_WAX_ENTRY.bucket = MOLTEN_WAX_BUCKET;
        OOZE_ENTRY.block = MYSTERIOUS_OOZE_BLOCK;
        OOZE_ENTRY.bucket = MYSTERIOUS_OOZE_BUCKET;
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
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(color)
            .setId(key);
        return Registry.register(BuiltInRegistries.BLOCK, key, new FluidBlock(fluid, properties));
    }

    private static BucketItem bucket(String name, FlowableFluid fluid) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CreateSticky.asResource(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new BucketItem(fluid,
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).setId(key)));
    }
}
