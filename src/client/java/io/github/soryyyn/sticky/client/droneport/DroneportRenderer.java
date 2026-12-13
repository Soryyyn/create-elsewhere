package io.github.soryyyn.sticky.client.droneport;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.FluidRenderHelper;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.sticky.droneport.DroneportBlock;
import io.github.soryyyn.sticky.droneport.DroneportBlockEntity;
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
 * The wax in a Droneport, seen through its glass front and back: like the fluid in Create's tanks, a fluid box from the
 * bottom board up to the fill level (gliding when it changes, as in the tanks), between the side walls and just inside
 * the two panes. It is see-through, so the modules standing in it show. The walls, the glass and the modules are the
 * block's model.
 */
public class DroneportRenderer implements BlockEntityRenderer<DroneportBlockEntity, DroneportRenderer.State> {
    /** The inside of the port, in blocks: side walls, bottom board, rim, and the glass panes, set 1 px in. */
    private static final float WALL = 2.01f / 16;
    private static final float FLOOR = 3 / 16f;
    private static final float LID = 3 / 16f;
    private static final float GLASS = 1.05f / 16;
    /** How much of the wax's colour covers what is behind it, out of 255. */
    private static final int WAX_ALPHA = 0x80;

    public DroneportRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        FluidRenderHelper.@Nullable FluidRenderState fluid;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DroneportBlockEntity droneport, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(droneport, state, partialTick, camera, crumbling);
        state.fluid = null;
        if (!(droneport.getLevel() instanceof ClientLevel level))
            return;
        FluidStack stack = droneport.wax().getFluid();
        if (stack.isEmpty())
            return;
        float fill = droneport.shownWax(partialTick);
        float top = FLOOR + fill * (1 - FLOOR - LID);
        if (top <= FLOOR + 0.01f)
            return;
        int light = LightCoordsUtil.getLightCoords(level, droneport.getBlockPos().above());
        // the box runs along the port's facing, between its glass panes; turned, it runs across
        boolean across = droneport.getBlockState().getValue(DroneportBlock.FACING).getAxis() == Direction.Axis.X;
        float x0 = across ? GLASS : WALL, z0 = across ? WALL : GLASS;
        FluidRenderHelper.FluidRenderState fluid = FluidRenderHelper.extractFluidRenderState(level,
            droneport.getBlockPos(), Minecraft.getInstance().getModelManager().getFluidStateModelSet(), stack.getFluid(),
            stack.getComponentChanges(), x0, FLOOR, z0, 1 - x0, top, 1 - z0, light, false, false);
        state.fluid = new FluidRenderHelper.FluidRenderState(RenderTypes.translucentMovingBlock(),
            fluid.fluidTexture(), fluid.tint() & 0xFFFFFF | WAX_ALPHA << 24, fluid.lightEmission(), fluid.xMin(),
            fluid.yMin(), fluid.zMin(), fluid.xMax(), fluid.yMax(), fluid.zMax(), fluid.lightCoords(), false, false);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.fluid != null)
            state.fluid.submit(poseStack, collector);
    }
}
