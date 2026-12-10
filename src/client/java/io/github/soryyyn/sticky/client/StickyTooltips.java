package io.github.soryyyn.sticky.client;

import com.zurrtum.create.client.catnip.lang.FontHelper;
import com.zurrtum.create.client.foundation.item.ItemDescription;
import com.zurrtum.create.client.foundation.item.KineticStats;
import com.zurrtum.create.client.foundation.item.TooltipModifier;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.List;
import net.minecraft.world.item.Item;

/**
 * Item descriptions as Create shows its own: "Hold [Shift] for Summary", then the summary and what the item does, cut
 * to the tooltip's width. The text is in the lang file under {@code <item key>.tooltip.summary},
 * {@code .tooltip.condition1}, {@code .tooltip.behaviour1} and so on. Machines also get Create's stress lines.
 */
public final class StickyTooltips {
    private StickyTooltips() {
    }

    public static void register() {
        for (Item item : List.of(StickyItems.APIARY, StickyItems.MECHANICAL_BEE, StickyItems.BLAZE_FRAME,
            StickyItems.CHORUS_FRAME, StickyItems.COMPASS_FRAME, StickyItems.SLIME_REBOUNDER, StickyItems.BUZZER,
            StickyItems.WAX_GREASE, StickyItems.GREASE_TUBE, StickyItems.COMB_HIVE, StickyItems.EMPTY_COMB,
            StickyItems.CAPPED_COMB, StickyItems.UNCAPPED_COMB, StickyItems.WAX_CAPPINGS, StickyItems.HONEY_BLOB,
            StickyItems.BEESWAX_POLISH, StickyItems.POLISH_TIN, StickyItems.PATINA_SPRAY, StickyItems.SPRAY_BOTTLE,
            StickyItems.BLANK_WAX_CYLINDER, StickyItems.WAX_CYLINDER, StickyItems.WAX_RECORDER,
            StickyItems.CYLINDER_PLAYER, StickyItems.EMPTY_MAGMA_BURNER, StickyItems.MAGMA_BURNER,
            StickyItems.BRULEE_BASE, StickyItems.MAGMA_BRULEE, StickyItems.HEAT_PIPE, StickyItems.OOZE_WELL,
            StickyItems.DOWSING_ROD, StickyItems.BENDY_SHAFT, StickyItems.DETONATION_HOOD, StickyItems.TUNNEL_CHARGE, StickyItems.LAYER_CHARGE))
            TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                .andThen(TooltipModifier.mapNull(KineticStats.create(item))));
    }
}
