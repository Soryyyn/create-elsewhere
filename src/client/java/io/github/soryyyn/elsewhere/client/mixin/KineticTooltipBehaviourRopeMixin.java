package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.CrystalRopeItem;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Goggles on a Rope Pulley say which crystal rope it holds, and how deep that goes in the End. */
@Mixin(KineticTooltipBehaviour.class)
public abstract class KineticTooltipBehaviourRopeMixin {
    @ModifyReturnValue(method = "addToGoggleTooltip", at = @At("RETURN"))
    private boolean create_elsewhere$rope(boolean added, List<Component> tooltip, boolean isPlayerSneaking) {
        if (!(((BlockEntityBehaviour<?>) (Object) this).blockEntity instanceof CrystalRopeItem.Holder holder))
            return added;
        ItemStack rope = holder.create_elsewhere$rope();
        if (rope.isEmpty())
            return added;
        new LangBuilder(CreateElsewhere.ID).translate("goggles.crystal_rope", rope.getHoverName(), CrystalRopeItem.floor(rope)).forGoggles(tooltip);
        return true;
    }
}
