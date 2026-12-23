package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.zurrtum.create.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import io.github.soryyyn.elsewhere.depths.CrystalRopeItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An Elevator Pulley finds its cabin, and serves floors, as deep as its crystal rope reaches ({@link CrystalRopeItem}). */
@Mixin(ElevatorPulleyBlockEntity.class)
public abstract class ElevatorPulleyBlockEntityRopeMixin {
    @ModifyExpressionValue(method = "assemble", at = @At(value = "INVOKE", target = "Ljava/lang/Integer;intValue()I"))
    private int create_elsewhere$reach(int limit) {
        ElevatorPulleyBlockEntity pulley = (ElevatorPulleyBlockEntity) (Object) this;
        return CrystalRopeItem.reach(pulley.getLevel(), pulley.getBlockPos(), ((CrystalRopeItem.Holder) pulley).create_elsewhere$rope(), limit);
    }
}
