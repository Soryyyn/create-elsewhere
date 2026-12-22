package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper.FluidRenderState;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.Seed;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The water and the crystal in a Crystallization Chamber pillar, drawn whole by its bottom layer: the crystal grows up through
 * the glass as the cycle goes, and stands full grown until its shards are taken out.
 */
public class CrystallizationChamberRenderer implements BlockEntityRenderer<CrystallizationChamberBlockEntity, CrystallizationChamberRenderer.State> {
    /** Thin enough to see the crystal through. */
    private static final int WATER_ALPHA = 0x66000000;
    /** How thick the iron at the pillar's bottom and top is, and how far the glass is from the block's sides. */
    private static final float CAP = 3 / 16F, INSET = 2 / 16F;
    private static final float COLUMN = 5 / 16F, CLUSTER = 12 / 16F;

    public CrystallizationChamberRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        private @Nullable FluidRenderState water;
        private @Nullable SuperByteBufferRenderState column;
        private @Nullable SuperByteBufferRenderState cluster;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CrystallizationChamberBlockEntity chamber, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(chamber, state, crumbling);
        state.water = null;
        state.column = null;
        state.cluster = null;
        if (!chamber.isController())
            return;
        int height = chamber.height();
        float inside = height - 2 * CAP;
        int capacity = chamber.water().getMaxAmountPerStack();
        float fill = capacity <= 0 ? 0 : Math.min(1, chamber.water().getFluid().getAmount() / (float) capacity);
        if (fill > 0.002F) {
            BlockAndTintGetter tint = level instanceof BlockAndTintGetter getter ? getter : null;
            FluidRenderState water = FluidRenderHelper.extractFluidRenderState(tint, state.blockPos,
                Minecraft.getInstance().getModelManager().getFluidStateModelSet(), Fluids.WATER, DataComponentPatch.EMPTY,
                INSET, CAP, INSET, 1 - INSET, CAP + inside * fill, 1 - INSET, state.lightCoords, true, false);
            state.water = water == null ? null : new FluidRenderState(water.layer(), water.fluidTexture(), (water.tint() & 0xFFFFFF) | WATER_ALPHA,
                water.lightEmission(), water.xMin(), water.yMin(), water.zMin(), water.xMax(), water.yMax(), water.zMax(),
                water.lightCoords(), water.renderBottom(), water.invertGasses());
        }
        Seed seed = chamber.shown();
        if (seed == null)
            return;
        float grown = chamber.growing() != null ? chamber.progress() : 1;
        int layers = chamber.growing() != null ? Math.min(chamber.layers(), height) : height;
        float length = (layers - 2 * CAP) * grown;
        if (length <= 0.01F)
            return;
        float tip = Math.min(length, CLUSTER);
        float shaft = length - tip / 2;
        int colour = 0xFF000000 | seed.colour;
        Block block = BuiltInRegistries.BLOCK.getOptional(CreateElsewhere.asResource(seed.id() + "_block")).orElse(null);
        BlockState body = block != null ? block.defaultBlockState() : Blocks.AMETHYST_BLOCK.defaultBlockState();
        if (shaft > 0)
            state.column = CachedBuffers.block(body).translate(0.5F - COLUMN / 2, CAP, 0.5F - COLUMN / 2).scale(COLUMN, shaft, COLUMN)
                .color(block != null ? 0xFFFFFFFF : colour).light(LightCoordsUtil.FULL_BRIGHT).extractRenderState();
        Block cluster = seed.cluster().orElse(null);
        BlockState crown = cluster != null ? cluster.defaultBlockState() : Blocks.AMETHYST_CLUSTER.defaultBlockState();
        state.cluster = CachedBuffers.block(crown).translate(0.5F - CLUSTER / 2, CAP + length - tip, 0.5F - CLUSTER / 2)
            .scale(CLUSTER, tip, CLUSTER).color(cluster != null ? 0xFFFFFFFF : colour).light(LightCoordsUtil.FULL_BRIGHT).extractRenderState();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.column != null)
            state.column.submit(RenderTypes.solidMovingBlock(), poseStack, collector);
        if (state.cluster != null)
            state.cluster.submit(RenderTypes.cutoutMovingBlock(), poseStack, collector);
        if (state.water != null)
            state.water.submit(poseStack, collector);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
