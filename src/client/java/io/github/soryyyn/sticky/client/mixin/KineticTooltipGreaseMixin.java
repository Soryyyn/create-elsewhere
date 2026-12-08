package io.github.soryyyn.sticky.client.mixin;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.grease.Grease;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Goggles on a greased machine: the lower stress it really puts on the network, and how much grease is left. */
@Mixin(KineticTooltipBehaviour.class)
public abstract class KineticTooltipGreaseMixin {
    @Unique
    private KineticBlockEntity create_sticky$machine() {
        return (KineticBlockEntity) ((BlockEntityBehaviour<?>) (Object) this).blockEntity;
    }

    @ModifyVariable(method = "addStressImpactStats", at = @At("HEAD"), argsOnly = true)
    private float create_sticky$greasedImpact(float stressAtBase) {
        return stressAtBase * Grease.stressFactor(create_sticky$machine());
    }

    @Inject(method = "addStressImpactStats", at = @At("TAIL"))
    private void create_sticky$greaseLeft(List<Component> tooltip, float stressAtBase, CallbackInfo ci) {
        KineticBlockEntity machine = create_sticky$machine();
        if (Grease.greased(machine))
            new LangBuilder(CreateSticky.ID).translate("goggles.greased", Math.round(Grease.fraction(machine) * 100))
                .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        else if (Grease.greasable(machine))
            new LangBuilder(CreateSticky.ID).translate("goggles.not_greased").style(ChatFormatting.DARK_GRAY)
                .forGoggles(tooltip, 1);
    }
}
