package io.github.soryyyn.elsewhere.client;

import com.zurrtum.create.client.catnip.lang.FontHelper;
import com.zurrtum.create.client.foundation.item.ItemDescription;
import com.zurrtum.create.client.foundation.item.KineticStats;
import com.zurrtum.create.client.foundation.item.TooltipModifier;
import io.github.soryyyn.elsewhere.depths.VoidResistance;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.ItemLike;

/**
 * Item descriptions as Create shows its own: "Hold [Shift] for Summary", then the summary and what the item does, cut
 * to the tooltip's width. The text is in the lang file under {@code <item key>.tooltip.summary},
 * {@code .tooltip.condition1}, {@code .tooltip.behaviour1} and so on. Machines also get Create's stress lines.
 */
public final class ElsewhereTooltips {
    private ElsewhereTooltips() {
    }

    public static void register() {
        for (Item item : Stream.of(Stream.of(ElsewhereItems.SAMPLING_SYRINGE,
            ElsewhereItems.CLONING_CHAMBER, ElsewhereItems.STABILIZED_MATTER, ElsewhereItems.END_STONE_DUST, DepthsBlocks.HULL_CASING.asItem()), PressureBlocks.ITEMS.stream().map(ItemLike::asItem), DepthsItems.DUSTS.stream(),
            DepthsItems.CABLES.stream(), PressureMachines.ITEMS.stream().map(ItemLike::asItem)).flatMap(items -> items).toList())
            TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                .andThen(TooltipModifier.mapNull(KineticStats.create(item))));
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            for (MobEffectInstance effect : stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects())
                if (effect.is(VoidResistance.EFFECT))
                    lines.add(Component.translatable("create_elsewhere.tooltip.void_resistance").withStyle(ChatFormatting.GRAY));
        });
    }
}
