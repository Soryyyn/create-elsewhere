package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.github.soryyyn.elsewhere.drift.Drifter;
import io.github.soryyyn.elsewhere.drift.UnstableMatterDrift;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Entities in a Block of Unstable Matter keep their speed ({@link UnstableMatterDrift}) and take no fall damage. */
@Mixin(Entity.class)
public abstract class EntityDriftMixin implements Drifter {
    @Unique
    private final UnstableMatterDrift.State create_elsewhere$drift = new UnstableMatterDrift.State();

    @Override
    public UnstableMatterDrift.State create_elsewhere$drift() {
        return create_elsewhere$drift;
    }

    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3 create_elsewhere$holdCourse(Vec3 delta, MoverType mover) {
        return UnstableMatterDrift.moving((Entity) (Object) this, mover, delta);
    }

    /** A sneaking player is pushed out, also over an edge they wouldn't walk off. */
    @WrapOperation(method = "move", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;maybeBackOffFromEdge(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/MoverType;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 create_elsewhere$overTheEdge(Entity self, Vec3 delta, MoverType mover, Operation<Vec3> original) {
        return UnstableMatterDrift.isDrifting(self) ? delta : original.call(self, delta, mover);
    }

    @WrapOperation(method = "move", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 create_elsewhere$rememberCollision(Entity self, Vec3 delta, Operation<Vec3> original,
        @Share("wanted") LocalRef<Vec3> wanted, @Share("moved") LocalRef<Vec3> moved) {
        Vec3 movement = original.call(self, delta);
        wanted.set(delta);
        moved.set(movement);
        return movement;
    }

    @Inject(method = "move", at = @At("RETURN"))
    private void create_elsewhere$bounce(MoverType mover, Vec3 delta, CallbackInfo ci,
        @Share("wanted") LocalRef<Vec3> wanted, @Share("moved") LocalRef<Vec3> moved) {
        if (wanted.get() != null)
            UnstableMatterDrift.moved((Entity) (Object) this, mover, wanted.get(), moved.get());
    }

    @WrapOperation(method = {"move", "doCheckFallDamage"}, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;checkFallDamage(DZLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V"))
    private void create_elsewhere$breakFall(Entity self, double down, boolean onGround, BlockState on, BlockPos pos,
        Operation<Void> original) {
        if (UnstableMatterDrift.breaksFall(self, down))
            self.resetFallDistance();
        else
            original.call(self, down, onGround, on, pos);
    }

    @Inject(method = "applyGravity", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$weightless(CallbackInfo ci) {
        if (UnstableMatterDrift.isDrifting((Entity) (Object) this))
            ci.cancel();
    }
}
