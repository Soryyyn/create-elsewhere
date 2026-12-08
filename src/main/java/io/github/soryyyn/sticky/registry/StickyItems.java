package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.grease.HoneyGreaseItem;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.CagedBeeItem;
import io.github.soryyyn.sticky.link.HiveLinkItem;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class StickyItems {
    public static final BlockItem APIARY = registerBlock("apiary", StickyBlocks.APIARY);
    public static final BlockItem ROYAL_JELLY_BLOCK = registerBlock("royal_jelly_block", StickyBlocks.ROYAL_JELLY_BLOCK);
    public static final BlockItem POLLEN_DUSTER = registerBlock("pollen_duster", StickyBlocks.POLLEN_DUSTER);
    /** Catches a bee (right-click it, or an Apiary to take one out). */
    public static final Item BEE_CAGE = register("bee_cage", properties -> new Item(properties.stacksTo(16)));
    public static final CagedBeeItem CAGED_BEE = register("caged_bee", CagedBeeItem::new);
    public static final HiveLinkItem HIVE_LINK = register("hive_link", HiveLinkItem::new);
    /** Sheared off bees full of nectar; goes into Royal Jelly. */
    public static final Item POLLEN = register("pollen", Item::new);
    /** Greases a machine for less stress; 5 coats, then it's an empty tube. */
    public static final HoneyGreaseItem HONEY_GREASE = register("honey_grease", HoneyGreaseItem::new);
    /** An empty Honey Grease tube: fill it with honey (spout, or a honey bottle). */
    public static final Item GREASE_TUBE = register("grease_tube", Item::new);

    private StickyItems() {
    }

    public static void register() {
    }

    private static <T extends Item> T register(String name, Function<Item.Properties, T> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CreateSticky.asResource(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    private static BlockItem registerBlock(String name, Block block) {
        return register(name, properties -> new BlockItem(block, properties.useBlockDescriptionPrefix()));
    }
}
