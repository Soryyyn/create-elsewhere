package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zurrtum.create.client.content.contraptions.pulley.AbstractPulleyRenderer;
import io.github.soryyyn.elsewhere.depths.CableItem;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** With Flywheel off, a rope is drawn only as far from its pulley as Create's ropes reach, and with a cable it hangs deeper. */
@Mixin(AbstractPulleyRenderer.class)
public abstract class AbstractPulleyRendererCableMixin {
    @ModifyReturnValue(method = "getViewDistance", at = @At("RETURN"))
    private int create_elsewhere$longest(int limit) {
        return CableItem.longest(Minecraft.getInstance().level, limit);
    }
}
