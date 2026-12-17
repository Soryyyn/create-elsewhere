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
 * Gloam: a Create fluid (pipes, tanks, spouts, buckets), the dark matter from the End. A bucket of it opens a
 * Gloam Gullet and a Cloning Chamber grows its copies from it. It falls upward (GloamFluid).
 */
public final class ElsewhereFluids {
    private static final GloamFluid[] GLOAM_PAIR = GloamFluid.pair();
    /** Falls upward (GloamFluid). */
    public static final FlowableFluid GLOAM = fluid("gloam", GLOAM_PAIR[0]);
    public static final FlowableFluid FLOWING_GLOAM = fluid("flowing_gloam", GLOAM_PAIR[1]);
    public static final FluidBlock GLOAM_BLOCK = block("gloam", GLOAM, MapColor.COLOR_BLACK);
    public static final BucketItem BUCKET_OF_GLOAM = bucket("bucket_of_gloam", GLOAM);

    static {
        for (GloamFluid fluid : GLOAM_PAIR) {
            fluid.block = GLOAM_BLOCK;
            fluid.bucket = BUCKET_OF_GLOAM;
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
        return Registry.register(BuiltInRegistries.BLOCK, key, new GloamBlock(fluid, properties));
    }

    private static BucketItem bucket(String name, FlowableFluid fluid) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.ITEM, key, new BucketItem(fluid,
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1).setId(key)));
    }
}
