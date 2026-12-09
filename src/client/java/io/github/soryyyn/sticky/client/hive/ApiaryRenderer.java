package io.github.soryyyn.sticky.client.hive;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.sticky.hive.ApiaryBlock;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.hive.HoneyTank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The honey in an apiary, seen through its frosted glass front and back: like the fluid in Create's tanks, a fluid
 * box from the bottom board up to the fill level, between the side walls and just inside the two panes. It is a little
 * see-through, so the frames standing in it still show. The walls and the frames are the block's model.
 */
public class ApiaryRenderer implements BlockEntityRenderer<ApiaryBlockEntity, ApiaryRenderer.State> {
    /** The inside of the hive, in blocks: side walls, bottom board, rim, and the glass panes front and back. */
    private static final float WALL = 2.01f / 16;
    private static final float FLOOR = 3 / 16f;
    private static final float LID = 3 / 16f;
    private static final float GLASS = 0.5f / 16;
    /** How much of the honey's colour covers what is behind it. */
    private static final int HONEY_ALPHA = 0x88;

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
        if (!(apiary.getLevel() instanceof ClientLevel level))
            return;
        HoneyTank tank = apiary.honey();
        FluidStack stack = tank.getFluid();
        int capacity = tank.capacityMillibuckets();
        if (stack.isEmpty() || capacity <= 0)
            return;
        float fill = Math.clamp(tank.millibuckets() / (float) capacity, 0, 1);
        float top = FLOOR + fill * (1 - FLOOR - LID);
        if (top <= FLOOR + 0.01f)
            return;
        int light = LightCoordsUtil.getLightCoords(level, apiary.getBlockPos().above());
        // the box runs along the hive's facing, between its glass panes; turned, it runs across
        boolean across = apiary.getBlockState().getValue(ApiaryBlock.FACING).getAxis() == Direction.Axis.X;
        float x0 = across ? GLASS : WALL, z0 = across ? WALL : GLASS;
        FluidRenderHelper.FluidRenderState fluid = FluidRenderHelper.extractFluidRenderState(level,
            apiary.getBlockPos(), Minecraft.getInstance().getModelManager().getFluidStateModelSet(), stack.getFluid(),
            stack.getComponentChanges(), x0, FLOOR, z0, 1 - x0, top, 1 - z0, light, false, false);
        state.fluid = new FluidRenderHelper.FluidRenderState(RenderTypes.translucentMovingBlock(),
            fluid.fluidTexture(), fluid.tint() & 0xFFFFFF | HONEY_ALPHA << 24, fluid.lightEmission(), fluid.xMin(),
            fluid.yMin(), fluid.zMin(), fluid.xMax(), fluid.yMax(), fluid.zMax(), fluid.lightCoords(), false, false);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.fluid != null)
            state.fluid.submit(poseStack, collector);
    }
}
