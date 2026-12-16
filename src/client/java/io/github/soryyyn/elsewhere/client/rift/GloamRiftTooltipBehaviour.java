package io.github.soryyyn.elsewhere.client.rift;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity.Status;
import io.github.soryyyn.elsewhere.rift.RiftDirection;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Goggles on a Gloam Rift: what it does or why it doesn't, its mode, the Rifts it reaches, its items and Gloam. */
public class GloamRiftTooltipBehaviour extends TooltipBehaviour<GloamRiftBlockEntity> implements IHaveGoggleInformation {
    public GloamRiftTooltipBehaviour(GloamRiftBlockEntity rift) {
        super(rift);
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
        GloamRiftBlockEntity rift = blockEntity;
        Status status = rift.status();
        RiftDirection direction = rift.direction();
        lang().translate("goggles.rift").forGoggles(tooltip);
        lang().translate("goggles.rift." + status.name().toLowerCase(Locale.ROOT)).style(colour(status))
            .forGoggles(tooltip, 1);
        MutableComponent mode = RiftModeScrollBehaviour.name(direction);
        if (direction.sends())
            mode.append(", ").append(RiftModeScrollBehaviour.name(rift.mode().split()));
        lang().add(mode).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        if (direction.sends() && !rift.channel().isEmpty())
            lang().translate("goggles.rift.receivers", rift.receivers()).style(ChatFormatting.GRAY)
                .forGoggles(tooltip, 1);
        int waiting = rift.inventory.count(true), arrived = rift.inventory.count(false);
        if (waiting > 0)
            lang().translate("goggles.rift.waiting", waiting).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        if (arrived > 0)
            lang().translate("goggles.rift.arrived", arrived).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        if (arrived > 0 && !rift.hasOutlet())
            lang().translate("goggles.rift.no_outlet").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        lang().translate("goggles.rift.gloam", rift.gloam().millibuckets(), rift.gloam().capacityMillibuckets())
            .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        return true;
    }
}
