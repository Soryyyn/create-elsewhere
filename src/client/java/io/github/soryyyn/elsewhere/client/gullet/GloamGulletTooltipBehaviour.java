package io.github.soryyyn.elsewhere.client.gullet;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity.Status;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Goggles on a Gloam Gullet: what it does or why it doesn't, its mode, the Gullets it reaches, its items and Gloam. */
public class GloamGulletTooltipBehaviour extends TooltipBehaviour<GloamGulletBlockEntity> implements IHaveGoggleInformation {
    public GloamGulletTooltipBehaviour(GloamGulletBlockEntity gullet) {
        super(gullet);
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    private static ChatFormatting colour(Status status) {
        return switch (status) {
            case IDLE, SENDING -> ChatFormatting.GREEN;
            case WAKING -> ChatFormatting.GOLD;
            default -> ChatFormatting.RED;
        };
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GloamGulletBlockEntity gullet = blockEntity;
        Status status = gullet.status();
        GulletDirection direction = gullet.direction();
        lang().translate("goggles.gullet").forGoggles(tooltip);
        lang().translate("goggles.gullet." + status.name().toLowerCase(Locale.ROOT)).style(colour(status))
            .forGoggles(tooltip, 1);
        MutableComponent mode = GulletModeScrollBehaviour.name(direction);
        if (direction.sends())
            mode.append(", ").append(GulletModeScrollBehaviour.name(gullet.mode().split()));
        lang().add(mode).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        if (direction.sends() && !gullet.channel().isEmpty())
            lang().translate("goggles.gullet.receivers", gullet.receivers()).style(ChatFormatting.GRAY)
                .forGoggles(tooltip, 1);
        int waiting = gullet.inventory.count(true), arrived = gullet.inventory.count(false);
        if (waiting > 0)
            lang().translate("goggles.gullet.waiting", waiting).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        if (arrived > 0)
            lang().translate("goggles.gullet.arrived", arrived).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        if (arrived > 0 && !gullet.hasOutlet())
            lang().translate("goggles.gullet.no_outlet").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        lang().translate("goggles.gullet.gloam", gullet.gloam().millibuckets(), gullet.gloam().capacityMillibuckets())
            .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        return true;
    }
}
