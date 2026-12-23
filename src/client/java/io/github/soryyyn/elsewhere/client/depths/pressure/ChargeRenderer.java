package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.ChargeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.ChargeBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import org.jspecify.annotations.Nullable;

/** The needles of a Charge, and all of it once it is set off: it trembles ever harder, then shrinks into its middle. */
public class ChargeRenderer extends GaugeRenderer<ChargeBlockEntity> {
    private static final PartialModel BODY = PartialModel.of(CreateElsewhere.asResource("block/charge/body"));
    /** The most blocks it trembles to a side, and how small it gets. */
    private static final float TREMBLES = 0.05F, SMALLEST = 0.35F;

    public ChargeRenderer() {
        super(7, 1.5F);
    }

    /** Loads the class, so the model is known before the models load. */
    static void init() {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected void addParts(ChargeBlockEntity charge, GaugeRenderer.State shown, float partialTick, @Nullable CardinalLighting lighting) {
        State state = (State) shown;
        state.trembles = state.caved = 0;
        if (!charge.getBlockState().getValue(ChargeBlock.SET_OFF))
            return;
        state.trembles = charge.trembles(partialTick);
        state.caved = charge.caved(partialTick);
        state.time = AnimationTickHolder.getRenderTime(charge.getLevel());
        state.parts.add(CachedBuffers.partial(BODY, charge.getBlockState()).cardinalLighting(lighting).light(state.lightCoords).extractRenderState());
    }

    @Override
    public void submit(GaugeRenderer.State shown, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        State state = (State) shown;
        stack.pushPose();
        float far = TREMBLES * state.trembles * state.trembles, size = Mth.lerp(state.caved, 1, SMALLEST);
        stack.translate(0.5F + far * Mth.sin(state.time * 5.3F), 0.5F + far * Mth.sin(state.time * 6.1F + 2) / 2, 0.5F + far * Mth.sin(state.time * 4.7F + 1));
        stack.scale(size, size, size);
        stack.translate(-0.5F, -0.5F, -0.5F);
        super.submit(state, stack, collector, camera);
        stack.popPose();
    }

    public static class State extends GaugeRenderer.State {
        private float trembles, caved, time;
    }
}
