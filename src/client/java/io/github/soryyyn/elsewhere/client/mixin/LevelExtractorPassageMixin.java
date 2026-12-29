package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.client.depths.pressure.station.PassageView;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A train that an Unstable Station sends or gets is not seen before it is there and once it is gone, nor is anyone in it ({@link PassageView}). Here
 * and not in the dispatcher, because vanilla draws the wagon a player sits in whatever the dispatcher says.
 */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorPassageMixin {
    @ModifyReturnValue(method = "isEntityVisible", at = @At("RETURN"))
    private boolean create_elsewhere$unseen(boolean seen, Entity entity) {
        return seen && !PassageView.hides(entity);
    }
}
