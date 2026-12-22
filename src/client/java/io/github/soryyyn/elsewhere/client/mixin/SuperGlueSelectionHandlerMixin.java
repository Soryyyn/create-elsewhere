package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.client.catnip.outliner.Outline;
import com.zurrtum.create.client.content.contraptions.glue.SuperGlueSelectionHandler;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import io.github.soryyyn.elsewhere.depths.pressure.AbyssalGlue;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Abyssal Glue shows in violet, so that one sees what would hold down there. */
@Mixin(SuperGlueSelectionHandler.class)
public abstract class SuperGlueSelectionHandlerMixin {
    @Shadow @Final private static int HIGHLIGHT;
    @Unique private static final int VIOLET = 0x6A48C4, BRIGHT = 0xB48CFF;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lcom/zurrtum/create/client/catnip/outliner/Outline$OutlineParams;colored(I)Lcom/zurrtum/create/client/catnip/outliner/Outline$OutlineParams;"))
    private Outline.OutlineParams create_elsewhere$violet(Outline.OutlineParams outline, int colour, Operation<Outline.OutlineParams> original, @Local SuperGlueEntity glue) {
        return original.call(outline, !AbyssalGlue.is(glue) ? colour : colour == HIGHLIGHT ? BRIGHT : VIOLET);
    }
}
