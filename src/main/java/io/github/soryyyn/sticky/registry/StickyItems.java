package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BottledBeeItem;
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
    public static final BlockItem MECHANICAL_HIVE = registerBlock("mechanical_hive", StickyBlocks.MECHANICAL_HIVE);
    public static final BottledBeeItem BOTTLED_BEE = register("bottled_bee", BottledBeeItem::new);
    public static final HiveLinkItem HIVE_LINK = register("hive_link", HiveLinkItem::new);
    /** Sheared off bees full of nectar; goes into Royal Jelly. */
    public static final Item POLLEN = register("pollen", Item::new);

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
