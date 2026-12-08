package io.github.soryyyn.sticky.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.client.catnip.render.SpriteShiftEntry;
import com.zurrtum.create.client.content.kinetics.belt.BeltVisual;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltPart;
import com.zurrtum.create.content.kinetics.belt.BeltSlope;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.client.belt.StickyBeltLook;
import net.minecraft.world.item.DyeColor;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A Sticky Belt drawn by Flywheel: the honey or slime models and scroll. */
@Mixin(BeltVisual.class)
public abstract class BeltVisualStickyMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer;getBeltPartial(Lcom/zurrtum/create/content/kinetics/belt/BeltSlope;Lcom/zurrtum/create/content/kinetics/belt/BeltPart;Z)Lcom/zurrtum/create/client/flywheel/lib/model/baked/PartialModel;"))
    private PartialModel create_sticky$stickyModel(BeltSlope slope, BeltPart part, boolean casing, Operation<PartialModel> original,
                                                   @Local(argsOnly = true) BeltBlockEntity belt) {
        return StickyBeltLook.partial(original.call(slope, part, casing), StickyBelt.coat(belt));
    }

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer;getSpriteShiftEntry(Lnet/minecraft/world/item/DyeColor;Z)Lcom/zurrtum/create/client/catnip/render/SpriteShiftEntry;"))
    private SpriteShiftEntry create_sticky$stickyScroll(@Nullable DyeColor color, boolean diagonal, Operation<SpriteShiftEntry> original,
                                                        @Local(argsOnly = true) BeltBlockEntity belt) {
        SpriteShiftEntry shift = StickyBeltLook.spriteShift(StickyBelt.coat(belt), diagonal);
        return shift != null ? shift : original.call(color, diagonal);
    }

    @WrapOperation(method = "update", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/client/content/kinetics/belt/BeltRenderer;getSpriteShiftEntry(Lnet/minecraft/world/item/DyeColor;Z)Lcom/zurrtum/create/client/catnip/render/SpriteShiftEntry;"))
    private SpriteShiftEntry create_sticky$stickyScrollUpdate(@Nullable DyeColor color, boolean diagonal,
                                                              Operation<SpriteShiftEntry> original) {
        BeltBlockEntity belt = (BeltBlockEntity) ((AbstractBlockEntityVisualAccessor) this).create_sticky$blockEntity();
        SpriteShiftEntry shift = StickyBeltLook.spriteShift(StickyBelt.coat(belt), diagonal);
        return shift != null ? shift : original.call(color, diagonal);
    }
}
