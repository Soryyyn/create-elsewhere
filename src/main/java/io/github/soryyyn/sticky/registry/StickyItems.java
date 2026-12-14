package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.grease.GreaseSyringeItem;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.buzzer.BuzzerItem;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class StickyItems {
    public static final BlockItem DRONEPORT = registerBlock("droneport", StickyBlocks.DRONEPORT);
    /** Lives in a Droneport (4 at most) and flies one stack at a time. */
    public static final Item WAX_DRONE = register("wax_drone", properties -> new Item(properties.stacksTo(16)));
    /** Droneport module: its drones fly into, out of and within the Nether. */
    public static final Item BLAZE_MODULE = register("blaze_module",
        properties -> new Item(properties.stacksTo(1).fireResistant()));
    /** Droneport module: its drones fly into, out of and within the End. */
    public static final Item CHORUS_MODULE = register("chorus_module", properties -> new Item(properties.stacksTo(1)));
    /** Droneport module: its drones find players (packages addressed to @Name). */
    public static final Item COMPASS_MODULE = register("compass_module", properties -> new Item(properties.stacksTo(1)));
    public static final BuzzerItem BUZZER = register("buzzer", BuzzerItem::new);
    /** Cast from Molten Wax; the Wax Recorder records onto it. */
    public static final Item BLANK_WAX_CYLINDER = register("blank_wax_cylinder", Item::new);
    /** A recorded Wax Cylinder: the Cylinder Player plays it. */
    public static final io.github.soryyyn.sticky.wax.WaxCylinderItem WAX_CYLINDER = register("wax_cylinder",
        io.github.soryyyn.sticky.wax.WaxCylinderItem::new);
    public static final BlockItem WAX_RECORDER = registerBlock("wax_recorder", StickyBlocks.WAX_RECORDER);
    public static final BlockItem CYLINDER_PLAYER = registerBlock("cylinder_player", StickyBlocks.CYLINDER_PLAYER);
    /** Greases a machine for less stress; 5 coats, its bar shows what is left. Refill it empty with Molten Wax. */
    public static final GreaseSyringeItem GREASE_SYRINGE = register("grease_syringe", GreaseSyringeItem::new);
    /** Takes a sample from each mob it is used on, 50 of one kind for a Cloning Chamber. */
    public static final io.github.soryyyn.sticky.ooze.OozeSyringeItem OOZE_SYRINGE = register("ooze_syringe",
        io.github.soryyyn.sticky.ooze.OozeSyringeItem::new);
    /** Keeps the mob it grows when broken (shown in its tooltip). */
    public static final BlockItem CLONING_CHAMBER = register("cloning_chamber",
        properties -> new BlockItem(StickyBlocks.CLONING_CHAMBER, properties.useBlockDescriptionPrefix()) {
            @Override
            public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext context,
                net.minecraft.world.item.component.TooltipDisplay display,
                java.util.function.Consumer<net.minecraft.network.chat.Component> tooltip,
                net.minecraft.world.item.TooltipFlag flag) {
                net.minecraft.world.entity.EntityType<?> mob = stack.get(StickyDataComponents.CLONED_MOB);
                if (mob != null)
                    tooltip.accept(net.minecraft.network.chat.Component.translatable(
                        "block.create_sticky.cloning_chamber.mob", mob.getDescription())
                        .withStyle(net.minecraft.ChatFormatting.GREEN));
            }
        });

    /** Pressed from a slimeball; the skin of a Gel Cube. */
    public static final Item SLIME_SHEET = register("slime_sheet", Item::new);
    /** A slime skin in a copper frame: a spout fills it with any fluid, a bucket at a time. */
    // one a stack: a depot under a spout grows only the item it holds, so a stack would come out as small cubes
    public static final Item EMPTY_GEL_CUBE = register("empty_gel_cube", properties -> new Item(properties.stacksTo(1)));
    /** Holds 1 to 8 buckets of one fluid ({@link StickyDataComponents#GEL_CONTENTS}). */
    public static final io.github.soryyyn.sticky.gel.GelCubeItem GEL_CUBE = register("gel_cube",
        io.github.soryyyn.sticky.gel.GelCubeItem::new);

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
