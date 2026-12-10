package io.github.soryyyn.sticky.client.detonation;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.detonation.DetonationChamberBlockEntity;
import io.github.soryyyn.sticky.detonation.DetonationChamberInventory;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Goggles on a Detonation Chamber: whether a cube lives in it, its TNT and batch, and why it is or isn't blasting. */
public class DetonationChamberTooltipBehaviour extends TooltipBehaviour<DetonationChamberBlockEntity>
    implements IHaveGoggleInformation {
    public DetonationChamberTooltipBehaviour(DetonationChamberBlockEntity chamber) {
        super(chamber);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateSticky.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        lang().translate("goggles.detonation_chamber").forGoggles(tooltip);
        DetonationChamberBlockEntity.Status status = blockEntity.status();
        lang().translate("goggles.detonation_chamber." + status.name().toLowerCase(Locale.ROOT))
            .style(status == DetonationChamberBlockEntity.Status.LIT || status == DetonationChamberBlockEntity.Status.READY
                ? ChatFormatting.GOLD : status == DetonationChamberBlockEntity.Status.NO_CUBE
                || status == DetonationChamberBlockEntity.Status.FULL ? ChatFormatting.RED : ChatFormatting.GRAY)
            .forGoggles(tooltip, 1);
        int tnt = blockEntity.inventory.getItem(DetonationChamberInventory.TNT).getCount();
        lang().translate("goggles.detonation_chamber.tnt", tnt).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        ItemStack batch = blockEntity.inventory.getItem(DetonationChamberInventory.BATCH);
        if (!batch.isEmpty())
            lang().translate("goggles.detonation_chamber.batch", batch.getCount(), batch.getHoverName())
                .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        return true;
    }
}
