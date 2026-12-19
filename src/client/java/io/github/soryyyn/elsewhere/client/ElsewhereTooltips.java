package io.github.soryyyn.elsewhere.client;

import com.zurrtum.create.client.catnip.lang.FontHelper;
import com.zurrtum.create.client.foundation.item.ItemDescription;
import com.zurrtum.create.client.foundation.item.KineticStats;
import com.zurrtum.create.client.foundation.item.TooltipModifier;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.EndBlocks;
import java.util.List;
import net.minecraft.world.item.Item;

/**
 * Item descriptions as Create shows its own: "Hold [Shift] for Summary", then the summary and what the item does, cut
 * to the tooltip's width. The text is in the lang file under {@code <item key>.tooltip.summary},
 * {@code .tooltip.condition1}, {@code .tooltip.behaviour1} and so on. Machines also get Create's stress lines.
 */
public final class ElsewhereTooltips {
    private ElsewhereTooltips() {
    }

    public static void register() {
        for (Item item : List.of(ElsewhereItems.GLOAM_TETHER, ElsewhereItems.SAMPLING_SYRINGE,
            ElsewhereItems.CLONING_CHAMBER, ElsewhereItems.COAGULATED_GLOAM,
            ElsewhereItems.ABYSSAL_PULLEY, ElsewhereItems.GLOAM_GULLET, ElsewhereItems.GLOAM_SIPHON,
            ElsewhereItems.BLOCK_OF_GLOAM, EndBlocks.UPWELL.asItem(), EndBlocks.GLOAMTHORN.asItem(), ElsewhereItems.CAIRNLIGHT,
        ElsewhereItems.UNMAKER))
            TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                .andThen(TooltipModifier.mapNull(KineticStats.create(item))));
    }
}
