package io.github.soryyyn.sticky.client.magma;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import io.github.soryyyn.sticky.magma.MagmaBurnerBlockEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.MagmaCubeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The magma cube in a Magma Burner: vanilla's magma cube, as big as the burner is full, sitting on the cage's floor and
 * squishing like it breathes: faster and deeper the hotter it burns.
 */
public class MagmaBurnerRenderer extends SmartBlockEntityRenderer<MagmaBurnerBlockEntity, MagmaBurnerRenderer.State> {
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/entity/slime/magmacube.png");
    /** How high the cage's floor is. */
    private static final float FLOOR = 3 / 16f;
    private final MagmaCubeModel model;

    public MagmaBurnerRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        model = new MagmaCubeModel(context.bakeLayer(ModelLayers.MAGMA_CUBE));
    }

    public static class State extends SmartRenderState {
        final SlimeRenderState cube = new SlimeRenderState();
        float scale;
        boolean caged;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MagmaBurnerBlockEntity burner, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        super.extractRenderState(burner, state, partialTick, camera, crumbling);
        state.scale = burner.cubeScale(partialTick);
        HeatLevel heat = burner.getBlockState().hasProperty(BlazeBurnerBlock.HEAT_LEVEL)
            ? burner.getBlockState().getValue(BlazeBurnerBlock.HEAT_LEVEL) : HeatLevel.NONE;
        float depth, speed;
        switch (heat) {
            case SEETHING -> {
                depth = 0.55f;
                speed = 0.45f;
            }
            case KINDLED, FADING -> {
                depth = 0.35f;
                speed = 0.25f;
            }
            case SMOULDERING -> {
                depth = 0.15f;
                speed = 0.1f;
            }
            default -> {
                depth = 0.08f;
                speed = 0.06f;
            }
        }
        float time = burner.animationTicks() + partialTick;
        state.cube.squish = depth * Math.max(0, Mth.sin(time * speed));
        state.caged = state.scale > 0;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (!state.caged)
            return;
        poseStack.pushPose();
        poseStack.translate(0.5, FLOOR, 0.5);
        // the model spreads its slices apart as it squishes
        poseStack.scale(state.scale, state.scale, state.scale);
        // entity model space: upside down, its feet 1.5 blocks up
        poseStack.scale(-1, -1, 1);
        poseStack.translate(0, -1.501, 0);
        collector.submitModel(model, state.cube, poseStack, TEXTURE, LightCoordsUtil.FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
