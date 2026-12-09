package io.github.soryyyn.sticky.registry;

import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponents;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import java.util.Map;
import java.util.EnumMap;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.grease.HoneyGreaseItem;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.CagedBeeItem;
import io.github.soryyyn.sticky.link.HiveLinkItem;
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
    public static final BlockItem ROYAL_JELLY_BLOCK = registerBlock("royal_jelly_block", StickyBlocks.ROYAL_JELLY_BLOCK);
    public static final BlockItem POLLEN_DUSTER = registerBlock("pollen_duster", StickyBlocks.POLLEN_DUSTER);
    /** Create's ejector item: sneak-click a block to pick the target before placing it. */
    public static final SlimeRebounderItem SLIME_REBOUNDER = register("slime_rebounder",
        properties -> new SlimeRebounderItem(StickyBlocks.SLIME_REBOUNDER, properties.useBlockDescriptionPrefix()));
    /** Catches a bee (right-click it, or an Apiary to take one out). */
    public static final Item BEE_CAGE = register("bee_cage", properties -> new Item(properties.stacksTo(16)));
    public static final CagedBeeItem CAGED_BEE = register("caged_bee", CagedBeeItem::new);
    public static final HiveLinkItem HIVE_LINK = register("hive_link", HiveLinkItem::new);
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
    /** Sheared off bees full of nectar; goes into Royal Jelly. */
    public static final Item POLLEN = register("pollen", Item::new);
    /** Greases a machine for less stress; 5 coats, then it's an empty tube. */
    public static final HoneyGreaseItem HONEY_GREASE = register("honey_grease", HoneyGreaseItem::new);
    /** An empty Honey Grease tube: fill it with honey (spout, or a honey bottle). */
    public static final Item GREASE_TUBE = register("grease_tube", Item::new);
    /** A spawn egg for each bee but the common one (that's vanilla's): the bee comes out as that variant. */
    public static final Map<BeeVariant, SpawnEggItem> BEE_SPAWN_EGGS = beeSpawnEggs();

    private StickyItems() {
    }

    public static void register() {
    }

    private static <T extends Item> T register(String name, Function<Item.Properties, T> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CreateSticky.asResource(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    private static Map<BeeVariant, SpawnEggItem> beeSpawnEggs() {
        Map<BeeVariant, SpawnEggItem> eggs = new EnumMap<>(BeeVariant.class);
        for (BeeVariant variant : BeeVariant.values()) {
            if (variant == BeeVariant.COMMON)
                continue;
            // the variant goes onto the bee as its attachment, the way a saved bee keeps it
            CompoundTag attachments = new CompoundTag();
            attachments.putString(CreateSticky.asResource("bee_variant").toString(), variant.getSerializedName());
            CompoundTag data = new CompoundTag();
            data.put(AttachmentTarget.NBT_ATTACHMENT_KEY, attachments);
            TypedEntityData<EntityType<?>> entity = TypedEntityData.of(EntityTypes.BEE, data);
            eggs.put(variant, register(variant.getSerializedName() + "_bee_spawn_egg", properties -> new SpawnEggItem(
                properties.spawnEgg(EntityTypes.BEE).component(DataComponents.ENTITY_DATA, entity))));
        }
        return eggs;
    }

    private static BlockItem registerBlock(String name, Block block) {
        return register(name, properties -> new BlockItem(block, properties.useBlockDescriptionPrefix()));
    }
}
