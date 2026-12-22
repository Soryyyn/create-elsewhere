package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The End keeps the fog and the sky it was made with. A mod may swap them in every level for its own (Atmospherics does, with
 * the daylight of the plains in every biome it does not know), and then the void and the weathers lose theirs.
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelEndAirMixin {
    @Shadow
    @Final
    private EnvironmentAttributeSystem environmentAttributes;
    @Unique
    private EnvironmentAttributeSystem create_elsewhere$ofTheEnd;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void create_elsewhere$remember(CallbackInfo ci) {
        if (((ClientLevel) (Object) this).dimension() == Level.END)
            create_elsewhere$ofTheEnd = environmentAttributes;
    }

    @ModifyReturnValue(method = "environmentAttributes", at = @At("RETURN"))
    private EnvironmentAttributeSystem create_elsewhere$keep(EnvironmentAttributeSystem now) {
        return create_elsewhere$ofTheEnd == null ? now : create_elsewhere$ofTheEnd;
    }
}
