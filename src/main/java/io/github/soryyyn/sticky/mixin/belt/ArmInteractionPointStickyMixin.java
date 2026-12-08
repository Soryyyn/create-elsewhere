package io.github.soryyyn.sticky.mixin.belt;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.belt.StickyUnderside;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** A Mechanical Arm on a sticky belt also takes the items stuck under it, when there's none on top. */
@Mixin(ArmInteractionPoint.class)
public abstract class ArmInteractionPointStickyMixin {
    @Shadow
    protected Level level;
    @Shadow
    protected BlockPos pos;

    @Unique
    @Nullable
    private StickyUnderside create_sticky$underside() {
        if (!((Object) this instanceof AllArmInteractionPointTypes.BeltPoint) || level == null)
            return null;
        return StickyBelt.underside(level.getBlockEntity(pos));
    }

    @Unique
    private int create_sticky$segment() {
        return level.getBlockEntity(pos) instanceof BeltBlockEntity belt ? belt.index : -1;
    }

    /** Create's extract ignores the slot on this version: what's under the belt comes after what's on top. */
    @ModifyReturnValue(method = "extract(Lcom/zurrtum/create/content/kinetics/mechanicalArm/ArmBlockEntity;IIZ)Lnet/minecraft/world/item/ItemStack;",
        at = @At("RETURN"))
    private ItemStack create_sticky$takeFromUnder(ItemStack taken, ArmBlockEntity arm, int slot, int amount, boolean simulate) {
        if (!taken.isEmpty() || amount <= 0)
            return taken;
        StickyUnderside underside = create_sticky$underside();
        if (underside == null)
            return taken;
        TransportedItemStack item = underside.at(create_sticky$segment(), stack -> true);
        if (item == null)
            return taken;
        return simulate ? item.stack.copyWithCount(Math.min(amount, item.stack.getCount())) : underside.take(item, amount);
    }
}
