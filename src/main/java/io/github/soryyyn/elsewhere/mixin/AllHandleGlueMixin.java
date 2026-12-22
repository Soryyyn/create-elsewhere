package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.zurrtum.create.AllHandle;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import io.github.soryyyn.elsewhere.depths.pressure.AbyssalGlue;
import io.github.soryyyn.elsewhere.depths.pressure.AbyssalGlueItem;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Glue from a player who holds Abyssal Glue is Abyssal Glue. */
@Mixin(AllHandle.class)
public abstract class AllHandleGlueMixin {
    // the last bit of it is gone from their hand by the time the glue is there
    @Inject(method = "onSuperGlueSelection", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lcom/zurrtum/create/content/contraptions/glue/SuperGlueSelectionHelper;collectGlueFromInventory(Lnet/minecraft/world/entity/player/Player;IZ)Z"))
    private static void create_elsewhere$whichGlue(CallbackInfo ci, @Local ServerPlayer player, @Share("abyssal") LocalBooleanRef abyssal) {
        abyssal.set(player.getMainHandItem().getItem() instanceof AbyssalGlueItem);
    }

    @ModifyExpressionValue(method = "onSuperGlueSelection", at = @At(value = "NEW", target = "com/zurrtum/create/content/contraptions/glue/SuperGlueEntity"))
    private static SuperGlueEntity create_elsewhere$mark(SuperGlueEntity glue, @Share("abyssal") LocalBooleanRef abyssal) {
        if (abyssal.get())
            AbyssalGlue.mark(glue);
        return glue;
    }
}
