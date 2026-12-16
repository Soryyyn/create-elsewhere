package io.github.soryyyn.elsewhere.client.gullet;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity.Status;
import io.github.soryyyn.elsewhere.tether.GloamTetherItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Goggles on a Gloam Gullet: what it does or why it doesn't, nothing while it is just open. Its screen has the rest. */
public class GloamGulletTooltipBehaviour extends TooltipBehaviour<GloamGulletBlockEntity> implements IHaveGoggleInformation {
    public GloamGulletTooltipBehaviour(GloamGulletBlockEntity gullet) {
        super(gullet);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GloamGulletBlockEntity gullet = blockEntity;
        List<Component> lines = new ArrayList<>();
        if (gullet.status() != Status.IDLE)
            lang().add(GulletNames.status(gullet)).style(GulletNames.colour(gullet.status())).forGoggles(lines, 1);
        if (GloamTetherItem.carries(Minecraft.getInstance().player, gullet.channel()))
            lang().translate("goggles.gullet.tether").forGoggles(lines, 1);
        if (gullet.inventory.count(false) > 0 && !gullet.hasOutlet())
            lang().translate("goggles.gullet.no_outlet").style(ChatFormatting.RED).forGoggles(lines, 1);
        if (lines.isEmpty())
            return false;
        lang().translate("goggles.gullet").forGoggles(tooltip);
        tooltip.addAll(lines);
        return true;
    }
}
