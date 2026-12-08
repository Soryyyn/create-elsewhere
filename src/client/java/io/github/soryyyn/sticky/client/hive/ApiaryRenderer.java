package io.github.soryyyn.sticky.client.hive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.hive.HoneyTank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The honey (or Royal Jelly) inside an apiary, like the fluid in Create's tanks: a fluid box from the bottom board up to
 * the fill level, seen through the glass lid and the boxes' windows. Drawn by the controller for the whole apiary.
 */
public class ApiaryRenderer implements BlockEntityRenderer<ApiaryBlockEntity, ApiaryRenderer.State> {
    /** The walls, bottom board and lid the honey sits inside of, in blocks. */
    private static final float WALL = 2 / 16f;
    private static final float FLOOR = 2 / 16f;
    private static final float LID = 3 / 16f;

    public ApiaryRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        FluidRenderHelper.@Nullable FluidRenderState fluid;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ApiaryBlockEntity apiary, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(apiary, state, partialTick, camera, crumbling);
        state.fluid = null;
        if (!(apiary.getLevel() instanceof ClientLevel level) || !apiary.isController())
            return;
        HoneyTank tank = apiary.honey();
        FluidStack stack = tank.getFluid();
        int capacity = tank.capacityMillibuckets();
        if (stack.isEmpty() || capacity <= 0)
            return;
        float fill = Math.clamp(tank.millibuckets() / (float) capacity, 0, 1);
        int width = apiary.getWidth();
        float top = FLOOR + fill * (apiary.getHeight() - FLOOR - LID);
        if (top <= FLOOR + 0.01f)
            return;
        state.fluid = FluidRenderHelper.extractFluidRenderState(level, apiary.getBlockPos(),
            Minecraft.getInstance().getModelManager().getFluidStateModelSet(), stack.getFluid(),
            stack.getComponentChanges(), WALL, FLOOR, WALL, width - WALL, top, width - WALL,
            LightCoordsUtil.getLightCoords(level, apiary.getBlockPos().above(apiary.getHeight())), false, false);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.fluid != null)
            state.fluid.submit(poseStack, collector);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
