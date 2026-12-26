package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.client.depths.pressure.AtmosphericEngineRig.Part;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The moving parts of an Atmospheric Engine, where Flywheel does not draw them. */
public class AtmosphericEngineRenderer implements BlockEntityRenderer<AtmosphericEngineBlockEntity, AtmosphericEngineRenderer.State> {
    public AtmosphericEngineRenderer(Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AtmosphericEngineBlockEntity engine, State state, float partialTicks, Vec3 cameraPosition,
        @Nullable CrumblingOverlay breakProgress) {
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(SmartBlockEntityRenderer.extractBase(engine, state, breakProgress));
        BlockState block = engine.getBlockState();
        state.facing = block.getValue(BlockStateProperties.FACING);
        state.angle = AtmosphericEngineRig.angle(engine);
        state.pressed = AtmosphericEngineRig.pressed(engine);
        int tint = KineticBlockEntityRenderer.getTintColor(engine);
        state.parts.clear();
        if (engine.strength() > 0)
            AtmosphericEngineRig.STREAKS.shows();
        for (Part part : AtmosphericEngineRig.PARTS)
            if (!part.running() || engine.strength() > 0)
                state.parts.add(new Drawn(part, CachedBuffers.partial(part.model(), block).cardinalLighting(lighting)
                    .light(state.lightCoords).color(part.turns() ? tint : -1).extractRenderState()));
    }

    @Override
    public void submit(State state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera) {
        for (Drawn drawn : state.parts) {
            matrices.pushPose();
            drawn.part.place(matrices, state.facing, state.angle, state.pressed);
            drawn.model.submit(matrices, queue);
            matrices.popPose();
        }
    }

    private record Drawn(Part part, SuperByteBufferRenderState model) {
    }

    public static class State extends BlockEntityRenderState {
        private final List<Drawn> parts = new ArrayList<>();
        private Direction facing = Direction.NORTH;
        private float angle, pressed;
    }
}
