package io.github.soryyyn.elsewhere.client.gullet;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.tether.GloamTetherItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Goggles on a Gloam Gullet: what it does or why it doesn't. Its screen has the rest. */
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
        lang().translate("goggles.gullet").forGoggles(tooltip);
        lang().add(GulletNames.status(gullet)).style(GulletNames.colour(gullet.status())).forGoggles(tooltip, 1);
        if (GloamTetherItem.carries(Minecraft.getInstance().player, gullet.channel()))
            lang().translate("goggles.gullet.tether").style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
        if (gullet.inventory.count(false) > 0 && !gullet.hasOutlet())
            lang().translate("goggles.gullet.no_outlet").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }
}
