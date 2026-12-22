package io.github.soryyyn.elsewhere.client.depths.pressure;

import static com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer.getDegreesWithoutBeOffset;
import static com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer.getTintColor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.content.kinetics.base.SingleKineticRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The cog of a vacuum pump, where Flywheel does not draw it. Like Create's pump, in our texture. */
public class VacuumPumpRenderer implements BlockEntityRenderer<VacuumPumpBlockEntity, SingleKineticRenderState> {
    public static final PartialModel COG = PartialModel.of(CreateElsewhere.asResource("block/vacuum_pump/cog"));

    public VacuumPumpRenderer(Context context) {
    }

    @Override
    public SingleKineticRenderState createRenderState() {
        return new SingleKineticRenderState();
    }

    @Override
    public void extractRenderState(VacuumPumpBlockEntity pump, SingleKineticRenderState state, float partialTicks, Vec3 cameraPosition,
        @Nullable CrumblingOverlay breakProgress) {
        Level level = SmartBlockEntityRenderer.extractBase(pump, state, breakProgress);
        Direction facing = pump.getBlockState().getValue(BlockStateProperties.FACING);
        state.model = CachedBuffers.partialFacing(COG, pump.getBlockState(), facing)
            .cardinalLighting(level).light(state.lightCoords).color(getTintColor(pump)).extractRenderState();
        state.axis = facing.getAxis();
        state.angle = getDegreesWithoutBeOffset(state.axis, pump, state, level);
    }

    @Override
    public void submit(SingleKineticRenderState state, PoseStack matrices, SubmitNodeCollector queue, CameraRenderState camera) {
        state.submit(matrices, queue);
    }
}
