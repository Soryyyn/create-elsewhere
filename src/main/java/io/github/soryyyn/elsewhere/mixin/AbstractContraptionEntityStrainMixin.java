package io.github.soryyyn.elsewhere.mixin;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Strain;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The void presses on contraptions ({@link Strain}). */
@Mixin(AbstractContraptionEntity.class)
public abstract class AbstractContraptionEntityStrainMixin {
    @Unique private final Strain create_elsewhere$strain = new Strain((AbstractContraptionEntity) (Object) this);

    @Inject(method = "tick", at = @At("TAIL"))
    private void create_elsewhere$press(CallbackInfo ci) {
        AbstractContraptionEntity entity = (AbstractContraptionEntity) (Object) this;
        if (!entity.isRemoved() && entity.level() instanceof ServerLevel level)
            create_elsewhere$strain.tick(level);
    }
}
