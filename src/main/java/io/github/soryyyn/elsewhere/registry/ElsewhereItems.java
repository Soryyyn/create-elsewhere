package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.AbyssalGlueItem;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;

public final class ElsewhereItems {
    /** Takes a sample from each mob it is used on, 30 of one kind for a Cloning Chamber. */
    public static final io.github.soryyyn.elsewhere.unstablematter.SamplingSyringeItem SAMPLING_SYRINGE = register("sampling_syringe",
        io.github.soryyyn.elsewhere.unstablematter.SamplingSyringeItem::new);
    /** Keeps the mob it grows when broken (shown in its tooltip). */
    public static final BlockItem CLONING_CHAMBER = register("cloning_chamber",
        properties -> new BlockItem(ElsewhereBlocks.CLONING_CHAMBER, properties.useBlockDescriptionPrefix()) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext context,
                net.minecraft.world.item.component.TooltipDisplay display,
                java.util.function.Consumer<net.minecraft.network.chat.Component> tooltip,
                net.minecraft.world.item.TooltipFlag flag) {
                net.minecraft.world.entity.EntityType<?> mob = stack.get(ElsewhereDataComponents.CLONED_MOB);
                if (mob != null)
                    tooltip.accept(net.minecraft.network.chat.Component.translatable(
                        "block.create_elsewhere.cloning_chamber.mob", mob.getDescription())
                        .withStyle(net.minecraft.ChatFormatting.GREEN));
            }
        });

    /** Left by a dead unstable copy, or Unstable Matter that End Stone Dust has set; mixes back into Unstable Matter. */
    public static final Item STABILIZED_MATTER = register("stabilized_matter",
        properties -> new Item(properties.rarity(Rarity.UNCOMMON)));
    public static final Item END_STONE_DUST = register("end_stone_dust", Item::new);

    private ElsewhereItems() {
    }

    /** Glues like Super Glue, and holds what it glued against the pressure of the void. */
    public static final AbyssalGlueItem ABYSSAL_GLUE = register("abyssal_glue", AbyssalGlueItem::new);

    public static void register() {
    }

    static <T extends Item> T register(String name, Function<Item.Properties, T> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    static BlockItem registerBlock(String name, Block block) {
        return registerBlock(name, block, UnaryOperator.identity());
    }

    static BlockItem registerBlock(String name, Block block, UnaryOperator<Item.Properties> with) {
        return registerBlock(name, block, with, BlockItem::new);
    }

    static <T extends BlockItem> T registerBlock(String name, Block block, UnaryOperator<Item.Properties> with,
        BiFunction<Block, Item.Properties, T> factory) {
        return register(name, properties -> factory.apply(block, with.apply(properties.useBlockDescriptionPrefix())));
    }
}
