package io.github.soryyyn.sticky.client.slimeline;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.content.kinetics.base.SingleKineticRenderState;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The half shaft at the front of a Squeezer or Ooze Engine, turning with its network (as Create's motor draws it). */
public class AccumulatorPartRenderer<T extends KineticBlockEntity> implements BlockEntityRenderer<T, SingleKineticRenderState> {
    public AccumulatorPartRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public SingleKineticRenderState createRenderState() {
        return new SingleKineticRenderState();
    }

    @Override
    public void extractRenderState(T be, SingleKineticRenderState state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(be, state, crumbling);
        BlockState blockState = be.getBlockState();
        Direction facing = blockState.getValue(BlockStateProperties.FACING);
        state.model = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, blockState, facing)
            .cardinalLighting(level).light(state.lightCoords).color(KineticBlockEntityRenderer.getTintColor(be))
            .extractRenderState();
        state.axis = facing.getAxis();
        state.angle = KineticBlockEntityRenderer.getDegreesWithoutBeOffset(state.axis, be, state, level);
    }

    @Override
    public void submit(SingleKineticRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
        CameraRenderState camera) {
        state.submit(poseStack, collector);
    }
}
