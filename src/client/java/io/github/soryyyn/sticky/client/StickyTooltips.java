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
        for (Item item : List.of(StickyItems.APIARY, StickyItems.POLLEN_DUSTER, StickyItems.SLIME_REBOUNDER,
            StickyItems.STICKY_BELT, StickyItems.BEE_CAGE, StickyItems.CAGED_BEE, StickyItems.HIVE_LINK,
            StickyItems.HONEY_GREASE, StickyItems.GREASE_TUBE, StickyItems.POLLEN))
            TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                .andThen(TooltipModifier.mapNull(KineticStats.create(item))));
    }
}
