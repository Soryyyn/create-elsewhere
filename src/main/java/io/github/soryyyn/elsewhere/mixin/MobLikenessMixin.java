package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.lost.Likeness;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobLikenessMixin {
    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$useOnItsKind(Player player, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir) {
        Mob mob = (Mob) (Object) this;
        if (Likeness.is(mob))
            cir.setReturnValue(mob.level().isClientSide() ? InteractionResult.SUCCESS : Likeness.use(mob, player, hand, location));
    }
}
