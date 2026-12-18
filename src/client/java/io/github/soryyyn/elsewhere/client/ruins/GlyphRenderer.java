package io.github.soryyyn.elsewhere.client.ruins;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The glyphs of Glyph Fallstone: hardly to be seen from afar, bright when the player is next to them. */
public class GlyphRenderer implements BlockEntityRenderer<BlockEntity, GlyphRenderer.State> {
    private static final RenderType GLYPHS = RenderTypes.eyes(CreateElsewhere.asResource("textures/block/glyphs.png"));
    private static final float BRIGHT_WITHIN = 3, DIM_BEYOND = 13, DIM = 0.1f;
    /** How many glyphs a row of the texture has, and how many rows. */
    private static final int ROW = 4;

    public GlyphRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        final boolean[] seen = new boolean[6];
        int colour;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockEntity stone, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(stone, state, partialTick, camera, crumbling);
        Level level = stone.getLevel();
        BlockPos pos = stone.getBlockPos();
        for (Direction side : Direction.values())
            state.seen[side.ordinal()] = level == null || !level.getBlockState(pos.relative(side)).isSolidRender();
        float far = (float) camera.distanceTo(Vec3.atCenterOf(pos));
        float near = 1 - Mth.clamp((far - BRIGHT_WITHIN) / (DIM_BEYOND - BRIGHT_WITHIN), 0, 1);
        float time = level == null ? 0 : level.getGameTime() % 24000 + partialTick;
        float breath = 0.9f + 0.1f * Mth.sin(time * 0.08f + (pos.hashCode() & 63));
        state.colour = ARGB.opaque(ARGB.scaleRGB(FlickerColours.tips(pos), Mth.lerp(near * near, DIM, breath)));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        collector.submitCustomGeometry(poseStack, GLYPHS, (pose, buffer) -> {
            for (Direction side : Direction.values()) {
                if (!state.seen[side.ordinal()])
                    continue;
                int glyph = Mth.murmurHash3Mixer(state.blockPos.hashCode() * 31 + side.ordinal()) & ROW * ROW - 1;
                float u = (float) (glyph % ROW) / ROW, v = (float) (glyph / ROW) / ROW;
                VoidglassRenderer.side(pose, buffer, side, 0.004f, state.colour, u, v + 1f / ROW, u + 1f / ROW, v,
                    LightCoordsUtil.FULL_BRIGHT);
            }
        });
    }
}
