package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.zurrtum.create.content.trains.station.StationMarker;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Create puts only its own station on a map. */
@Mixin(StationMarker.class)
public class StationMarkerUnstableStationMixin {
    @ModifyExpressionValue(method = "fromWorld", at = @At(value = "INVOKE", target =
        "Lnet/minecraft/world/level/BlockGetter;getBlockEntity(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntityType;)Ljava/util/Optional;"))
    private static Optional<?> create_elsewhere$markOursToo(Optional<?> station, BlockGetter level, BlockPos pos) {
        return station.isPresent() ? station : level.getBlockEntity(pos, PressureMachines.UNSTABLE_STATION_ENTITY);
    }
}
