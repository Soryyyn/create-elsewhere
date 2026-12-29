package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.client.depths.pressure.station.PassageView;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A train that an Unstable Station sends or gets shakes, and is not seen until it bursts out, with everyone in it ({@link PassageView}). */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherPassageMixin {
    @ModifyReturnValue(method = "shouldRender", at = @At("RETURN"))
    private boolean create_elsewhere$unseen(boolean seen, Entity entity) {
        return seen && !PassageView.hides(entity);
    }

    @ModifyReturnValue(method = "extractEntity", at = @At("RETURN"))
    private EntityRenderState create_elsewhere$shaken(EntityRenderState state, Entity entity, float partialTick) {
        Vec3 shift = PassageView.shift(entity, partialTick);
        state.x += shift.x;
        state.y += shift.y;
        state.z += shift.z;
        return state;
    }
}
