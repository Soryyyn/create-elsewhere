package io.github.soryyyn.elsewhere.client.lost;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.GeneratingKineticTooltipBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.lost.HeartBlockEntity;
import java.util.List;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Goggles on a lost machine: a line on what it does right now, if there is something to say. */
public class LostMachineGoggles<T extends KineticBlockEntity> extends KineticTooltipBehaviour<T> {
    private final Function<T, @Nullable LangBuilder> line;

    public LostMachineGoggles(T machine, Function<T, @Nullable LangBuilder> line) {
        super(machine);
        this.line = line;
    }

    private static void title(List<Component> tooltip, KineticBlockEntity machine) {
        LostMachineParts.lang().add(machine.getBlockState().getBlock().getName()).text(":").forGoggles(tooltip);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        LangBuilder now = line.apply(blockEntity);
        if (now == null)
            return super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        title(tooltip, blockEntity);
        now.forGoggles(tooltip, 1);
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return true;
    }

    public static class Heart extends GeneratingKineticTooltipBehaviour<HeartBlockEntity> {
        public Heart(HeartBlockEntity heart) {
            super(heart);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            title(tooltip, blockEntity);
            if (blockEntity.starves())
                LostMachineParts.lang().translate("goggles.heart.starves").style(ChatFormatting.RED).forGoggles(tooltip, 1);
            else
                LostMachineParts.lang().translate("goggles.heart.kinds", blockEntity.kinds()).forGoggles(tooltip, 1);
            super.addToGoggleTooltip(tooltip, isPlayerSneaking);
            return true;
        }
    }
}
