package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.buzzer.BuzzerItem;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ElsewhereItems {
    public static final BlockItem DRONEPORT = registerBlock("droneport", ElsewhereBlocks.DRONEPORT);
    /** Lives in a Droneport (4 at most) and flies one stack at a time. */
    public static final Item GLOAM_DRONE = register("gloam_drone", properties -> new Item(properties.stacksTo(16)));
    public static final BuzzerItem BUZZER = register("buzzer", BuzzerItem::new);
    /** Takes a sample from each mob it is used on, 50 of one kind for a Cloning Chamber. */
    public static final io.github.soryyyn.elsewhere.gloam.GloamSyringeItem GLOAM_SYRINGE = register("gloam_syringe",
        io.github.soryyyn.elsewhere.gloam.GloamSyringeItem::new);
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

    /** Pressed from a slimeball; the skin of a Gel Cube. */
    public static final Item SLIME_SHEET = register("slime_sheet", Item::new);
    /** A slime skin in a copper frame: a spout fills it with any fluid, a bucket at a time. */
    // one a stack: a depot under a spout grows only the item it holds, so a stack would come out as small cubes
    public static final Item EMPTY_GEL_CUBE = register("empty_gel_cube", properties -> new Item(properties.stacksTo(1)));
    /** Holds 1 to 8 buckets of one fluid ({@link ElsewhereDataComponents#GEL_CONTENTS}). */
    public static final io.github.soryyyn.elsewhere.gel.GelCubeItem GEL_CUBE = register("gel_cube",
        io.github.soryyyn.elsewhere.gel.GelCubeItem::new);

    // The End's blocks
    public static final BlockItem UMBRA_GRASS = registerBlock("umbra_grass", ElsewhereBlocks.UMBRA_GRASS);
    public static final BlockItem GLOAM_STAINED_END_STONE = registerBlock("gloam_stained_end_stone",
        ElsewhereBlocks.GLOAM_STAINED_END_STONE);
    public static final BlockItem VESTIGE_BLOCK = registerBlock("vestige_block", ElsewhereBlocks.VESTIGE_BLOCK);
    public static final BlockItem VESTIGE_STAIRS = registerBlock("vestige_stairs", ElsewhereBlocks.VESTIGE_STAIRS);
    public static final BlockItem VESTIGE_SLAB = registerBlock("vestige_slab", ElsewhereBlocks.VESTIGE_SLAB);
    public static final BlockItem VESTIGE_PILLAR = registerBlock("vestige_pillar", ElsewhereBlocks.VESTIGE_PILLAR);
    public static final BlockItem VESTIGE_BRICKS = registerBlock("vestige_bricks", ElsewhereBlocks.VESTIGE_BRICKS);
    public static final BlockItem VESTIGE_BRICK_STAIRS = registerBlock("vestige_brick_stairs",
        ElsewhereBlocks.VESTIGE_BRICK_STAIRS);
    public static final BlockItem VESTIGE_BRICK_SLAB = registerBlock("vestige_brick_slab",
        ElsewhereBlocks.VESTIGE_BRICK_SLAB);
    public static final BlockItem VESTIGE_BRICK_WALL = registerBlock("vestige_brick_wall",
        ElsewhereBlocks.VESTIGE_BRICK_WALL);
    public static final BlockItem CRACKED_VESTIGE_BRICKS = registerBlock("cracked_vestige_bricks",
        ElsewhereBlocks.CRACKED_VESTIGE_BRICKS);
    public static final BlockItem CARVED_VESTIGE = registerBlock("carved_vestige", ElsewhereBlocks.CARVED_VESTIGE);

    private ElsewhereItems() {
    }

    public static void register() {
    }

    private static <T extends Item> T register(String name, Function<Item.Properties, T> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    private static BlockItem registerBlock(String name, Block block) {
        return register(name, properties -> new BlockItem(block, properties.useBlockDescriptionPrefix()));
    }
}
