package io.github.soryyyn.elsewhere.end;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import net.fabricmc.fabric.api.item.v1.BlockTransformerHelper;
import net.fabricmc.fabric.api.object.builder.v1.block.type.BlockSetTypeBuilder;
import net.fabricmc.fabric.api.object.builder.v1.block.type.WoodTypeBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.stateproviders.CopyPropertiesProvider;

/**
 * Umbra wood, the End biome's trees: built like vanilla's poplar (its sounds, its shapes), but from the End, so it
 * doesn't burn, like crimson and warped wood. The tree is the feature {@code create_elsewhere:umbra_tree} in data, a
 * tall narrow poplar.
 */
public final class UmbraWood {
    public static final BlockSetType SET_TYPE = BlockSetTypeBuilder.copyOf(BlockSetType.POPLAR)
        .register(CreateElsewhere.asResource("umbra"));
    public static final WoodType WOOD_TYPE = WoodTypeBuilder.copyOf(WoodType.POPLAR)
        .register(CreateElsewhere.asResource("umbra"), SET_TYPE);
    public static final ResourceKey<Feature> TREE =
        ResourceKey.create(Registries.FEATURE, CreateElsewhere.asResource("umbra_tree"));
    public static final TreeGrower TREE_GROWER = new TreeGrower(CreateElsewhere.asResource("umbra").toString(),
        WeightedList.of(TREE), WeightedList.of(), WeightedList.of(), TREE);

    private UmbraWood() {
    }

    /** Axe stripping, and the signs and shelf in vanilla's block entity types. After the blocks. */
    public static void register() {
        BlockTransformerHelper.registerStripping(ElsewhereBlocks.UMBRA_LOG,
            new CopyPropertiesProvider(ElsewhereBlocks.STRIPPED_UMBRA_LOG));
        BlockTransformerHelper.registerStripping(ElsewhereBlocks.UMBRA_WOOD,
            new CopyPropertiesProvider(ElsewhereBlocks.STRIPPED_UMBRA_WOOD));
        BlockEntityTypes.SIGN.addValidBlock(ElsewhereBlocks.UMBRA_SIGN);
        BlockEntityTypes.SIGN.addValidBlock(ElsewhereBlocks.UMBRA_WALL_SIGN);
        BlockEntityTypes.HANGING_SIGN.addValidBlock(ElsewhereBlocks.UMBRA_HANGING_SIGN);
        BlockEntityTypes.HANGING_SIGN.addValidBlock(ElsewhereBlocks.UMBRA_WALL_HANGING_SIGN);
        BlockEntityTypes.SHELF.addValidBlock(ElsewhereBlocks.UMBRA_SHELF);
    }
}
