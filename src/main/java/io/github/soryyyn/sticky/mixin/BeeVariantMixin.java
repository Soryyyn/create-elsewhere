package io.github.soryyyn.sticky.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.sticky.bee.BeeFlowers;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.Bees;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Babies take one parent's variant; Nether and End bees grow their own plants; Sculk bees make no sound at all. */
@Mixin(Bee.class)
public abstract class BeeVariantMixin extends Animal {
    protected BeeVariantMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @ModifyReturnValue(method = "getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/animal/bee/Bee;",
        at = @At("RETURN"))
    private Bee sticky$parentVariant(Bee baby, ServerLevel level, AgeableMob partner) {
        if (baby != null) {
            Bee parent = partner instanceof Bee other && level.getRandom().nextBoolean() ? other : (Bee) (Object) this;
            Bees.setVariant(baby, Bees.variant(parent));
        }
        return baby;
    }

    /** Sculk bees are silent: no buzzing, and nothing they do sets off sculk sensors or shriekers. */
    @Override
    public boolean isSilent() {
        return Bees.variant((Bee) (Object) this) == BeeVariant.SCULK || super.isSilent();
    }

    @Override
    public boolean dampensVibrations() {
        return Bees.variant((Bee) (Object) this) == BeeVariant.SCULK || super.dampensVibrations();
    }

    @Inject(method = "registerGoals", at = @At("TAIL"))
    private void sticky$growGoal(CallbackInfo ci) {
        goalSelector.addGoal(7, new BeeFlowers.GrowGoal((Bee) (Object) this));
    }
}
