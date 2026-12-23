package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.ChargeBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** Goggles on a Charge: the atm it pulls, and how many blocks away it will take them from. */
public class ChargeGoggles extends TooltipBehaviour<ChargeBlockEntity> implements IHaveGoggleInformation {
    public ChargeGoggles(ChargeBlockEntity charge) {
        super(charge);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        lang().add(blockEntity.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
        lang().translate("goggles.pressure", PressureHolder.shown(blockEntity.atm())).forGoggles(tooltip, 1);
        lang().translate("goggles.charge.reach", String.format(Locale.ROOT, "%.1f", blockEntity.reach())).forGoggles(tooltip, 1);
        return true;
    }
}
