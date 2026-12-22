package io.github.soryyyn.elsewhere.fluid;

import com.zurrtum.create.infrastructure.fluids.FlowableFluid;
import com.zurrtum.create.infrastructure.fluids.FluidBlock;
import io.github.soryyyn.elsewhere.CreateElsewhere;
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
import net.minecraft.world.level.material.MapColor;

/**
 * Unstable Matter: a Create fluid (pipes, tanks, spouts, buckets), the dark matter from the End. A Cloning Chamber grows its copies from it. It falls upward (UnstableMatterFluid).
 */
public final class ElsewhereFluids {
    private static final UnstableMatterFluid[] UNSTABLE_MATTER_PAIR = UnstableMatterFluid.pair();
    /** Falls upward (UnstableMatterFluid). */
    public static final FlowableFluid UNSTABLE_MATTER = fluid("unstable_matter", UNSTABLE_MATTER_PAIR[0]);
    public static final FlowableFluid FLOWING_UNSTABLE_MATTER = fluid("flowing_unstable_matter", UNSTABLE_MATTER_PAIR[1]);
    public static final FluidBlock UNSTABLE_MATTER_BLOCK = block("unstable_matter", UNSTABLE_MATTER, MapColor.COLOR_BLACK);
    public static final BucketItem BUCKET_OF_UNSTABLE_MATTER = bucket("bucket_of_unstable_matter", UNSTABLE_MATTER);

    static {
        for (UnstableMatterFluid fluid : UNSTABLE_MATTER_PAIR) {
            fluid.block = UNSTABLE_MATTER_BLOCK;
            fluid.bucket = BUCKET_OF_UNSTABLE_MATTER;
        }
    }

    private ElsewhereFluids() {
    }

    public static void register() {
    }

    private static FlowableFluid fluid(String name, FlowableFluid fluid) {
        return Registry.register(BuiltInRegistries.FLUID, ResourceKey.create(Registries.FLUID,
            CreateElsewhere.asResource(name)), fluid);
    }

    private static FluidBlock block(String name, FlowableFluid fluid, MapColor color) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, CreateElsewhere.asResource(name));
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(color)
            .setId(key);
        return Registry.register(BuiltInRegistries.BLOCK, key, new UnstableMatterBlock(fluid, properties));
    }

    private static BucketItem bucket(String name, FlowableFluid fluid) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new BucketItem(fluid,
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).setId(key)));
    }
}
