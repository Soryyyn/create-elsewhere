package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zurrtum.create.client.catnip.render.CachedBuffers;
import com.zurrtum.create.client.catnip.render.SuperByteBuffer;
import com.zurrtum.create.client.catnip.render.SuperByteBufferRenderState;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A regulator's wheel, which turns once round from 0 to -10 atm, and on both gauges the needle and a black mark at what it is set to. */
public class VacuumRegulatorRenderer implements BlockEntityRenderer<VacuumRegulatorBlockEntity, GaugeRenderer.State> {
    private static final PartialModel WHEEL = model("wheel"), MARK = model("mark");
    /** From the block's middle to the middle of its gauges, away from the wheel, as tools/pressure_models.py has it. */
    private static final float OFF = 1.5F / 16;
    private static final float WHEEL_STEP = Mth.TWO_PI / 10;

    /** Loads the class, so its parts are known before the models load. */
    static void init() {
    }

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/vacuum_regulator/" + name));
    }

    @Override
    public GaugeRenderer.State createRenderState() {
        return new GaugeRenderer.State();
    }

    @Override
    public void extractRenderState(VacuumRegulatorBlockEntity regulator, GaugeRenderer.State state, float partialTick, Vec3 camera,
        @Nullable CrumblingOverlay crumbling) {
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(SmartBlockEntityRenderer.extractBase(regulator, state, crumbling));
        state.parts.clear();
        BlockState block = regulator.getBlockState();
        Direction wheel = VacuumRegulatorBlock.wheel(block);
        float set = regulator.getBehaviour(Gauge.TYPE) instanceof RegulatorGauge gauge ? gauge.set(partialTick) : regulator.set();
        SuperByteBuffer turned = CachedBuffers.partial(WHEEL, block).translate(0.5F, 0.5F, 0.5F);
        if (wheel != Direction.UP)
            turned.rotateY(north(wheel)).rotateX(-Mth.HALF_PI);
        state.parts.add(turned.rotateY(-set * WHEEL_STEP).translate(-0.5F, -0.5F, -0.5F).cardinalLighting(lighting).light(state.lightCoords)
            .extractRenderState());
        for (Direction side : Direction.Plane.HORIZONTAL)
            if (side.getAxis() != block.getValue(VacuumRegulatorBlock.FACING).getAxis() && side.getAxis() != wheel.getAxis()) {
                state.parts.add(on(MARK, block, side, wheel, Mth.DEG_TO_RAD * (Gauge.ZERO + Gauge.STEP * set)).cardinalLighting(lighting)
                    .light(state.lightCoords).extractRenderState());
                state.parts.add(on(Gauge.LONG_NEEDLE, block, side, wheel, Gauge.needle(regulator, partialTick)).cardinalLighting(lighting)
                    .light(state.lightCoords).extractRenderState());
            }
    }

    /** How far round from the north that side is. */
    private static float north(Direction side) {
        return Mth.DEG_TO_RAD * (180 - side.toYRot());
    }

    /** A hand on the gauge on that side, pointing so far clockwise from up. */
    private static SuperByteBuffer on(PartialModel hand, BlockState block, Direction side, Direction wheel, float turned) {
        return CachedBuffers.partial(hand, block)
            .translate(0.5F + side.getStepX() * 0.5F - wheel.getStepX() * OFF, 0.5F - wheel.getStepY() * OFF, 0.5F + side.getStepZ() * 0.5F - wheel.getStepZ() * OFF)
            .rotateY(north(side)).rotateZ(turned).translate(-0.5F, -0.5F, 0);
    }

    @Override
    public void submit(GaugeRenderer.State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (SuperByteBufferRenderState part : state.parts)
            part.submit(RenderTypes.cutoutMovingBlock(), stack, collector);
    }
}
