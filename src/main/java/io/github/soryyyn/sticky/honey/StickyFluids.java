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
 * Molten Wax: a Create fluid (pipes, tanks, spouts, buckets), honeycomb melted in a heated mixer. Fills Beeswax Polish
 * and casts blank Wax Cylinders; it is water, as Create's honey is. Liquid Magma: magma cream melted in a heated mixer;
 * it fuels the Magma Burner by pipe and burns the top of a Magma Brulee; it is lava. Liquid Slime: what an Ooze Well
 * pumps up on a slime chunk; it is water. All three are thick ({@link ThickFluids}).
 */
public final class StickyFluids {
    private static final FluidEntry MOLTEN_WAX_ENTRY = new FluidEntry();
    public static final FlowableFluid MOLTEN_WAX = fluid("molten_wax", MOLTEN_WAX_ENTRY.still);
    public static final FlowableFluid FLOWING_MOLTEN_WAX = fluid("flowing_molten_wax", MOLTEN_WAX_ENTRY.flowing);
    public static final FluidBlock MOLTEN_WAX_BLOCK = block("molten_wax", MOLTEN_WAX, MapColor.SAND, 0, false);
    public static final BucketItem MOLTEN_WAX_BUCKET = bucket("molten_wax_bucket", MOLTEN_WAX);

    /** Lava, but for its looks: it burns, and water hardens it. */
    private static final LavaFluidEntry LIQUID_MAGMA_ENTRY = new LavaFluidEntry();
    public static final FlowableFluid LIQUID_MAGMA = fluid("liquid_magma", LIQUID_MAGMA_ENTRY.still);
    public static final FlowableFluid FLOWING_LIQUID_MAGMA = fluid("flowing_liquid_magma", LIQUID_MAGMA_ENTRY.flowing);
    /** It glows like magma blocks do. */
    public static final FluidBlock LIQUID_MAGMA_BLOCK = block("liquid_magma", LIQUID_MAGMA, MapColor.NETHER, 12, true);
    public static final BucketItem LIQUID_MAGMA_BUCKET = bucket("liquid_magma_bucket", LIQUID_MAGMA);

    private static final FluidEntry LIQUID_SLIME_ENTRY = new FluidEntry();
    public static final FlowableFluid LIQUID_SLIME = fluid("liquid_slime", LIQUID_SLIME_ENTRY.still);
    public static final FlowableFluid FLOWING_LIQUID_SLIME = fluid("flowing_liquid_slime", LIQUID_SLIME_ENTRY.flowing);
    public static final FluidBlock LIQUID_SLIME_BLOCK = block("liquid_slime", LIQUID_SLIME, MapColor.GRASS, 0, false);
    public static final BucketItem LIQUID_SLIME_BUCKET = bucket("liquid_slime_bucket", LIQUID_SLIME);

    static {
        LIQUID_SLIME_ENTRY.block = LIQUID_SLIME_BLOCK;
        LIQUID_SLIME_ENTRY.bucket = LIQUID_SLIME_BUCKET;
        MOLTEN_WAX_ENTRY.block = MOLTEN_WAX_BLOCK;
        MOLTEN_WAX_ENTRY.bucket = MOLTEN_WAX_BUCKET;
        LIQUID_MAGMA_ENTRY.block = LIQUID_MAGMA_BLOCK;
        LIQUID_MAGMA_ENTRY.bucket = LIQUID_MAGMA_BUCKET;
    }

    private StickyFluids() {
    }

    public static void register() {
    }

    private static FlowableFluid fluid(String name, FlowableFluid fluid) {
        return Registry.register(BuiltInRegistries.FLUID, ResourceKey.create(Registries.FLUID,
            CreateSticky.asResource(name)), fluid);
    }

    private static FluidBlock block(String name, FlowableFluid fluid, MapColor color, int light, boolean lava) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CreateSticky.asResource(name));
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(lava ? Blocks.LAVA : Blocks.WATER)
            .mapColor(color).lightLevel(state -> light).setId(key);
        return Registry.register(BuiltInRegistries.BLOCK, key, lava ? new LavaFluidBlock(fluid, properties)
            : new FluidBlock(fluid, properties));
    }

    private static BucketItem bucket(String name, FlowableFluid fluid) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CreateSticky.asResource(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new BucketItem(fluid,
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).setId(key)));
    }
}
