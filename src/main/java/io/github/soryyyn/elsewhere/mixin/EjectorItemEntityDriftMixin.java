package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zurrtum.create.catnip.data.Pair;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import io.github.soryyyn.elsewhere.drift.UnstableMatterDrift;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An item a Weighted Ejector throws follows a fixed arc and becomes a moving item only where it lands. In a Block of
 * Unstable Matter it does so at once, with the speed it had on the arc.
 */
@Mixin(EjectorItemEntity.class)
public abstract class EjectorItemEntityDriftMixin {
    @Shadow
    private boolean alive;
    @Shadow
    public int progress;
    @Shadow
    @Nullable
    public Pair<Vec3, BlockPos> earlyTarget;
    @Unique
    private boolean create_elsewhere$caught;

    @Shadow
    public abstract Vec3 getLaunchedItemLocation(float time);

    @Shadow
    private void placeItemAtTarget(boolean isClient, float maxTime) {
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void create_elsewhere$flyIntoUnstableMatter(CallbackInfo ci) {
        if (alive)
            return;
        EjectorItemEntity self = (EjectorItemEntity) (Object) this;
        Vec3 next = getLaunchedItemLocation(progress + 1);
        if (!UnstableMatterDrift.isIn(self.level(), next))
            return;
        earlyTarget = Pair.of(next, BlockPos.containing(next));
        create_elsewhere$caught = true;
        placeItemAtTarget(self.level().isClientSide(), progress + 1);
        create_elsewhere$caught = false;
        ci.cancel();
    }

    /** Create gives a landing item half its speed, and a package that comes out of the item 1.5 times the item's. */
    @ModifyReturnValue(method = "getLaunchedItemMotion", at = @At("RETURN"))
    private Vec3 create_elsewhere$keepSpeed(Vec3 motion, float time) {
        if (!create_elsewhere$caught)
            return motion;
        Vec3 speed = getLaunchedItemLocation(time).subtract(getLaunchedItemLocation(time - 1));
        return PackageItem.isPackage(((EjectorItemEntity) (Object) this).getItem()) ? speed.scale(1 / 1.5) : speed;
    }
}
