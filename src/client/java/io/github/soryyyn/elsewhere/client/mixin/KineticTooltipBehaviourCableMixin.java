package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.CableItem;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Goggles on a Rope Pulley say which cable it holds, and how deep that goes in the End. */
@Mixin(KineticTooltipBehaviour.class)
public abstract class KineticTooltipBehaviourCableMixin {
    @ModifyReturnValue(method = "addToGoggleTooltip", at = @At("RETURN"))
    private boolean create_elsewhere$cable(boolean added, List<Component> tooltip, boolean isPlayerSneaking) {
        if (!(((BlockEntityBehaviour<?>) (Object) this).blockEntity instanceof CableItem.Holder holder))
            return added;
        ItemStack cable = holder.create_elsewhere$cable();
        if (cable.isEmpty())
            return added;
        new LangBuilder(CreateElsewhere.ID).translate("goggles.cable", cable.getHoverName(), CableItem.floor(cable)).forGoggles(tooltip);
        return true;
    }
}
