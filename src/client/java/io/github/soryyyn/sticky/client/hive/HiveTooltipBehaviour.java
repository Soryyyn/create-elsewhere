package io.github.soryyyn.sticky.client.hive;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.hive.ApiaryInventory;
import io.github.soryyyn.sticky.hive.HiveUpgrade;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Goggles on a hive: its address, network, bees home and out, honey and upgrades. */
public class HiveTooltipBehaviour extends TooltipBehaviour<ApiaryBlockEntity> implements IHaveGoggleInformation {
    public HiveTooltipBehaviour(ApiaryBlockEntity be) {
        super(be);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateSticky.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        ApiaryBlockEntity hive = blockEntity;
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
        lang().translate("goggles.bees", hive.bees(), ApiaryInventory.BEE_SLOTS).style(ChatFormatting.GRAY)
            .forGoggles(tooltip, 1);
        if (hive.beesOut() > 0)
            lang().translate("goggles.bees_out", hive.beesOut()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        lang().translate("goggles.honey", hive.honey().millibuckets(), hive.honey().capacityMillibuckets())
            .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        for (HiveUpgrade upgrade : HiveUpgrade.values())
            if (hive.has(upgrade))
                lang().add(upgrade.displayName().copy()).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        if (hive.bees() == 0 && hive.beesOut() == 0)
            lang().translate("goggles.no_bees").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
        return true;
    }
}
