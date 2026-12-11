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
    public static final BlockItem APIARY = registerBlock("apiary", StickyBlocks.APIARY);
    /** Lives in an Apiary (4 at most) and flies one stack at a time. */
    public static final Item MECHANICAL_BEE = register("mechanical_bee", properties -> new Item(properties.stacksTo(16)));
    /** Apiary upgrade: its bees fly into, out of and within the Nether. */
    public static final Item BLAZE_FRAME = register("blaze_frame",
        properties -> new Item(properties.stacksTo(1).fireResistant()));
    /** Apiary upgrade: its bees fly into, out of and within the End. */
    public static final Item CHORUS_FRAME = register("chorus_frame", properties -> new Item(properties.stacksTo(1)));
    /** Apiary upgrade: its bees find players (packages addressed to @Name). */
    public static final Item COMPASS_FRAME = register("compass_frame", properties -> new Item(properties.stacksTo(1)));
    public static final BuzzerItem BUZZER = register("buzzer", BuzzerItem::new);
    /** Honey's slimeball: whatever sticks or glues (sticky pistons, Stickers, Super Glue, chassis) takes this. */
    public static final Item HONEY_BLOB = register("honey_blob", Item::new);
    /** Cast from Molten Wax; the Wax Recorder records onto it. */
    public static final Item BLANK_WAX_CYLINDER = register("blank_wax_cylinder", Item::new);
    /** A recorded Wax Cylinder: the Cylinder Player plays it. */
    public static final io.github.soryyyn.sticky.wax.WaxCylinderItem WAX_CYLINDER = register("wax_cylinder",
        io.github.soryyyn.sticky.wax.WaxCylinderItem::new);
    public static final BlockItem WAX_RECORDER = registerBlock("wax_recorder", StickyBlocks.WAX_RECORDER);
    public static final BlockItem CYLINDER_PLAYER = registerBlock("cylinder_player", StickyBlocks.CYLINDER_PLAYER);
    /** Waxes copper, 50 uses; the empty tin fills with 1000 mB of Molten Wax at a spout. */
    public static final io.github.soryyyn.sticky.wax.BeeswaxPolishItem BEESWAX_POLISH = register("beeswax_polish",
        io.github.soryyyn.sticky.wax.BeeswaxPolishItem::new);
    public static final Item POLISH_TIN = register("polish_tin", properties -> new Item(properties.stacksTo(16)));
    /** Ages copper a stage per spray, 50 uses; the empty bottle fills with 1000 mB of water at a spout. */
    public static final io.github.soryyyn.sticky.wax.PatinaSprayItem PATINA_SPRAY = register("patina_spray",
        io.github.soryyyn.sticky.wax.PatinaSprayItem::new);
    public static final Item SPRAY_BOTTLE = register("spray_bottle", properties -> new Item(properties.stacksTo(16)));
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

    /** A hive for vanilla bees that fills combs. */
    public static final BlockItem COMB_HIVE = registerBlock("comb_hive", StickyBlocks.COMB_HIVE);
    /** A comb frame without honey: goes into a Comb Hive. */
    public static final Item EMPTY_COMB = register("empty_comb", properties -> new Item(properties.stacksTo(16)));
    /** A comb full of honey under wax caps, out of a Comb Hive; a Mechanical Saw uncaps it. */
    public static final Item CAPPED_COMB = register("capped_comb", properties -> new Item(properties.stacksTo(16)));
    /** A comb with its caps cut off; a mixer spins the honey out of it. */
    public static final Item UNCAPPED_COMB = register("uncapped_comb", properties -> new Item(properties.stacksTo(16)));
    /** The wax caps a saw cuts off a comb; a heated mixer melts them into Molten Wax. */
    public static final Item WAX_CAPPINGS = register("wax_cappings", Item::new);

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
