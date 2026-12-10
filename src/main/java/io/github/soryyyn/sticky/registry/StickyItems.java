package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.grease.WaxGreaseItem;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.buzzer.BuzzerItem;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import io.github.soryyyn.sticky.rebound.SlimeRebounderItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class StickyItems {
    public static final BlockItem APIARY = registerBlock("apiary", StickyBlocks.APIARY);
    /** Create's ejector item: sneak-click a block to pick the target before placing it. */
    public static final SlimeRebounderItem SLIME_REBOUNDER = register("slime_rebounder",
        properties -> new SlimeRebounderItem(StickyBlocks.SLIME_REBOUNDER, properties.useBlockDescriptionPrefix()));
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
    /** Greases a machine for less stress; 5 coats, then it's an empty tube. */
    public static final WaxGreaseItem WAX_GREASE = register("wax_grease", WaxGreaseItem::new);
    /** An empty Wax Grease tube: fill it with Molten Wax (spout, or a honeycomb). */
    public static final Item GREASE_TUBE = register("grease_tube", Item::new);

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
    /** A Magma Burner's cage: use it on a magma cube to catch it. */
    public static final BlockItem EMPTY_MAGMA_BURNER = register("empty_magma_burner",
        properties -> new io.github.soryyyn.sticky.magma.EmptyMagmaBurnerItem(StickyBlocks.EMPTY_MAGMA_BURNER,
            properties.useBlockDescriptionPrefix()));
    public static final BlockItem MAGMA_BURNER = registerBlock("magma_burner", StickyBlocks.MAGMA_BURNER);
    /** Magma cream, an egg and honey mixed: a spout burns its top with Liquid Magma into a Magma Brulee. */
    public static final Item BRULEE_BASE = register("brulee_base", Item::new);
    /** The Magma Burner's blaze cake: fed to one it superheats it for 320 s. */
    public static final Item MAGMA_BRULEE = register("magma_brulee", Item::new);
    /** Carries Magma Burners' heat to the basins and boilers sitting on it. */
    public static final BlockItem HEAT_PIPE = registerBlock("heat_pipe", StickyBlocks.HEAT_PIPE);
    /** A well pump: pumps Liquid Slime up on a slime chunk, Liquid Magma in the basalt deltas. */
    public static final BlockItem OOZE_WELL = registerBlock("ooze_well", StickyBlocks.OOZE_WELL);
    /** Tells whether there is slime or magma under you. */
    public static final io.github.soryyyn.sticky.ooze.DowsingRodItem DOWSING_ROD = register("dowsing_rod",
        properties -> new io.github.soryyyn.sticky.ooze.DowsingRodItem(properties.stacksTo(1)));
    /** A bendy shaft: click two shaft ends up to 8 blocks apart, one item per 2 blocks of cable. */
    public static final io.github.soryyyn.sticky.bendy.BendyShaftItem BENDY_SHAFT = register("bendy_shaft",
        io.github.soryyyn.sticky.bendy.BendyShaftItem::new);

    /** A sulfur brick chamber a sulfur cube lives in: blasts whole stacks with TNT. */
    public static final BlockItem DETONATION_HOOD = registerBlock("detonation_hood", StickyBlocks.DETONATION_HOOD);
    public static final BlockItem TUNNEL_CHARGE = registerBlock("tunnel_charge", StickyBlocks.TUNNEL_CHARGE);
    public static final BlockItem LAYER_CHARGE = registerBlock("layer_charge", StickyBlocks.LAYER_CHARGE);
    /** Blasted out of coal blocks in a Detonation Chamber; nine make a diamond. */
    public static final Item DIAMOND_DUST = register("diamond_dust", Item::new);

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
