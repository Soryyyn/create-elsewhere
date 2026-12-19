package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GloamGulletItem;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonItem;
import io.github.soryyyn.elsewhere.tether.GloamTetherItem;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Block;

public final class ElsewhereItems {
    /** Takes a sample from each mob it is used on, 30 of one kind for a Cloning Chamber. */
    public static final io.github.soryyyn.elsewhere.gloam.SamplingSyringeItem SAMPLING_SYRINGE = register("sampling_syringe",
        io.github.soryyyn.elsewhere.gloam.SamplingSyringeItem::new);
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

    /** Left by a dead Gloam copy; mixes back into Gloam. */
    public static final Item COAGULATED_GLOAM = register("coagulated_gloam",
        properties -> new Item(properties.rarity(Rarity.UNCOMMON)));

    /** Everything flies through it and keeps its speed. */
    public static final BlockItem BLOCK_OF_GLOAM = registerBlock("gloam_block", ElsewhereBlocks.BLOCK_OF_GLOAM);

    private ElsewhereItems() {
    }

    /** Draws Gloam from the void under the End. */
    public static final BlockItem ABYSSAL_PULLEY = registerBlock("abyssal_pulley", ElsewhereBlocks.ABYSSAL_PULLEY);

    /** Puts down all nine blocks of a Gloam Gullet. */
    public static final GloamGulletItem GLOAM_GULLET = register("gloam_gullet",
        properties -> new GloamGulletItem(ElsewhereBlocks.GLOAM_GULLET, properties.useBlockDescriptionPrefix()));

    /** A Gloam Siphon, which can copy the settings of another. */
    public static final GloamSiphonItem GLOAM_SIPHON = register("gloam_siphon",
        properties -> new GloamSiphonItem(ElsewhereBlocks.GLOAM_SIPHON, properties.useBlockDescriptionPrefix()));

    /** Lets the Gloam Gullets on its links bring packages to its player. */
    public static final GloamTetherItem GLOAM_TETHER = register("gloam_tether", GloamTetherItem::new);

    public static final BlockItem UNMAKER = registerBlock("unmaker", ElsewhereBlocks.UNMAKER);

    /** What held up the stones of a Cairn. */
    public static final Item CAIRNLIGHT = register("cairnlight", properties -> new Item(properties.rarity(Rarity.UNCOMMON)));
    public static final SpawnEggItem CAIRN_SPAWN_EGG = register("cairn_spawn_egg",
        properties -> new SpawnEggItem(properties.spawnEgg(ElsewhereEntityTypes.CAIRN)));

    public static void register() {
    }

    static <T extends Item> T register(String name, Function<Item.Properties, T> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    static BlockItem registerBlock(String name, Block block) {
        return register(name, properties -> new BlockItem(block, properties.useBlockDescriptionPrefix()));
    }
}
