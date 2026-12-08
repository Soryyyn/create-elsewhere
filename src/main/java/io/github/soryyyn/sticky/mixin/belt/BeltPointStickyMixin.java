package io.github.soryyyn.sticky.mixin.belt;

import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.belt.StickyUnderside;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An arm reaching for a sticky belt holds the item under it in place too, as Create holds the one on top. */
@Mixin(targets = "com.zurrtum.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes$BeltPoint")
public abstract class BeltPointStickyMixin {
    @Inject(method = "keepAlive", at = @At("TAIL"))
    private void create_sticky$holdUnder(CallbackInfo ci) {
        ArmInteractionPoint point = (ArmInteractionPoint) (Object) this;
        if (point.getLevel() == null || !(point.getLevel().getBlockEntity(point.getPos()) instanceof BeltBlockEntity belt))
            return;
        StickyUnderside underside = StickyBelt.underside(belt);
        TransportedItemStack item = underside == null ? null : underside.at(belt.index, stack -> true);
        if (item != null)
            item.lockedExternally = true;
    }
}
