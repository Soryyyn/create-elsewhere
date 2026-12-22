package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.soryyyn.elsewhere.depths.weather.Weathers;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** In a Black Frost it slides over every block as over ice. */
@Mixin(AbstractBoat.class)
public abstract class AbstractBoatFrostMixin {
    @ModifyExpressionValue(method = "getGroundFriction", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getFriction()F"))
    private float create_elsewhere$slips(float friction) {
        return Weathers.friction(((Entity) (Object) this).level(), friction);
    }
}
