package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.zurrtum.create.api.connectivity.ConnectivityHandler;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlockEntity;
import java.util.Optional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Vacuum Tanks that hold vacuum of different strength don't join, as Create's Fluid Tanks don't with two fluids. */
@Mixin(ConnectivityHandler.class)
public class ConnectivityHandlerVacuumTankMixin {
    @ModifyExpressionValue(method = "tryToFormNewMultiOfWidth", at = @At(value = "INVOKE", target =
        "Lcom/zurrtum/create/api/connectivity/ConnectivityHandler$SearchCache;getOrCache(Lnet/minecraft/world/level/block/entity/BlockEntityType;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Ljava/util/Optional;"))
    private static Optional<?> elsewhere$joinOneStrength(Optional<?> part, @Share("strength") LocalIntRef strength) {
        if (part.isEmpty() || !(part.get() instanceof VacuumTankBlockEntity tank) || tank.held().isEmpty())
            return part;
        if (strength.get() != 0 && strength.get() != tank.held().strength())
            return Optional.empty();
        strength.set(tank.held().strength());
        return part;
    }
}
