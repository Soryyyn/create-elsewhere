package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zurrtum.create.client.content.contraptions.pulley.AbstractPulleyRenderer;
import io.github.soryyyn.elsewhere.depths.CrystalRopeItem;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** With Flywheel off, a rope is drawn only as far from its pulley as Create's ropes reach, and one of crystal hangs deeper. */
@Mixin(AbstractPulleyRenderer.class)
public abstract class AbstractPulleyRendererRopeMixin {
    @ModifyReturnValue(method = "getViewDistance", at = @At("RETURN"))
    private int create_elsewhere$longest(int limit) {
        return CrystalRopeItem.longest(Minecraft.getInstance().level, limit);
    }
}
