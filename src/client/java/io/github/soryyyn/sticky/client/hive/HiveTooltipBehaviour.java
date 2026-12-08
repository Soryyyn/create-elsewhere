package io.github.soryyyn.sticky.client.hive;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.hive.MechanicalHiveBlockEntity;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a hive: its address, bees home and out, and honey. */
public class HiveTooltipBehaviour extends TooltipBehaviour<MechanicalHiveBlockEntity> implements IHaveGoggleInformation {
    public HiveTooltipBehaviour(MechanicalHiveBlockEntity be) {
        super(be);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateSticky.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        MechanicalHiveBlockEntity hive = blockEntity.getControllerBE();
        if (hive == null)
            return false;
        lang().translate("goggles.hive").forGoggles(tooltip);
        String address = hive.ownAddress();
        if (!address.isEmpty())
            lang().translate("goggles.address", address).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        else
            lang().translate("goggles.no_address").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        lang().translate(hive.network() != null ? "goggles.network" : "goggles.no_network")
            .style(hive.network() != null ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        if (!hive.acceptsPackages())
            lang().translate("goggles.closed").style(ChatFormatting.RED).forGoggles(tooltip, 1);
        lang().translate("goggles.bees", hive.bees(null), hive.beeCapacity()).style(ChatFormatting.GRAY)
            .forGoggles(tooltip, 1);
        Map<BeeVariant, Integer> counts = hive.beeCounts();
        for (BeeVariant variant : BeeVariant.values())
            if (variant != BeeVariant.COMMON && counts.getOrDefault(variant, 0) > 0)
                lang().translate("goggles.of_them", counts.get(variant), variant.displayName())
                    .style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 2);
        if (hive.beesOut() > 0)
            lang().translate("goggles.bees_out", hive.beesOut()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        lang().translate(hive.honey().royalJelly() ? "goggles.royal_jelly" : "goggles.honey", hive.honey().millibuckets(),
                hive.honey().capacityMillibuckets())
            .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        if (hive.bees(null) == 0 && hive.beesOut() == 0)
            lang().translate("goggles.no_bees").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        return true;
    }
}
