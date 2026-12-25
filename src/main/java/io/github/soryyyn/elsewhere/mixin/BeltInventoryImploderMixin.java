package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.transport.BeltInventory;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import io.github.soryyyn.elsewhere.depths.pressure.imploder.ImploderBelt;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** What rides on a belt stops at and in an Imploder, as it does at Create's own tunnels, and a package goes through it in the middle. */
@Mixin(BeltInventory.class)
public abstract class BeltInventoryImploderMixin {
    @Shadow @Final BeltBlockEntity belt;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/content/kinetics/belt/transport/BeltTunnelInteractionHandler;flapTunnelsAndCheckIfStuck(Lcom/zurrtum/create/content/kinetics/belt/transport/BeltInventory;Lcom/zurrtum/create/content/kinetics/belt/transport/TransportedItemStack;F)Z"))
    private boolean create_elsewhere$stopAtImploder(BeltInventory inventory, TransportedItemStack item, float there, Operation<Boolean> original) {
        return ImploderBelt.stops(belt, item, there) || original.call(inventory, item, there);
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/content/kinetics/belt/transport/TransportedItemStack;getTargetSideOffset()F"))
    private float create_elsewhere$fitIntoImploder(TransportedItemStack item, Operation<Float> original) {
        return ImploderBelt.straightens(belt, item) ? 0 : original.call(item);
    }

    @ModifyReturnValue(method = "canInsertAtFromSide", at = @At("RETURN"))
    private boolean create_elsewhere$notThroughImploder(boolean can, int segment, Direction side) {
        return can && ImploderBelt.lets(belt, segment, side);
    }
}
