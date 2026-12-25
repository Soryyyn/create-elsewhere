package io.github.soryyyn.elsewhere.client.depths.pressure.bottle;

import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.depths.pressure.GaugeRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumCouplerBlockEntity;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The arm of a Vacuum Coupler, as far down as it is. */
public class CouplerRenderer extends GaugeRenderer<VacuumCouplerBlockEntity> {
    private static final PartialModel ARM = PartialModel.of(CreateElsewhere.asResource("block/vacuum_coupler/arm"));
    /** Pixels from under the block down to the valve of a bottle on a belt, where it is half as big. */
    static final float TRAVELS = 11;

    /** Loads the class, so the arm is known before the models load. */
    public static void init() {
    }

    @Override
    public void extractRenderState(VacuumCouplerBlockEntity coupler, State state, float partialTick, Vec3 camera,
        @Nullable CrumblingOverlay crumbling) {
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(SmartBlockEntityRenderer.extractBase(coupler, state, crumbling));
        state.parts.clear();
        float down = coupler.getBehaviour(AnimationBehaviour.TYPE) instanceof CouplerArm arm ? arm.down(partialTick) : 0;
        int light = SmartBlockEntityRenderer.getLightCoords(coupler.getLevel(), state.blockPos.below());
        state.parts.add(CachedBuffers.partial(ARM, coupler.getBlockState()).translate(0, -down * TRAVELS / 16, 0)
            .cardinalLighting(lighting).light(light).extractRenderState());
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
