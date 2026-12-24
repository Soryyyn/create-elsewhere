package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.foundation.blockEntity.renderer.SmartBlockEntityRenderer;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The gauges of a Vacuum Tank, drawn by its controller: one on each side, in the middle of its lowest blocks, like the
 * gauges of Create's boiler. A lone block's dials are in its block model, so it only needs their needles.
 */
public class VacuumTankRenderer extends GaugeRenderer<VacuumTankBlockEntity> {
    public VacuumTankRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void extractRenderState(VacuumTankBlockEntity tank, State state, float partialTick, Vec3 camera,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        Level level = SmartBlockEntityRenderer.extractBase(tank, state, crumbling);
        state.parts.clear();
        BlockState block = tank.getBlockState();
        if (!tank.isController())
            return;
        boolean lone = tank.blocks() <= 1;
        int width = tank.getWidth(), across = (width - 1) / 2;
        float turned = Gauge.needle(tank, partialTick);
        CardinalLighting lighting = SmartBlockEntityRenderer.getCardinalLighting(level);
        BlockPos[] fronts = {state.blockPos.offset(across, 0, -1), state.blockPos.offset(-1, 0, across),
            state.blockPos.offset(across, 0, width), state.blockPos.offset(width, 0, across)};
        for (int quarter = 0; quarter < 4; quarter++) {
            int light = SmartBlockEntityRenderer.getLightCoords(level, fronts[quarter]);
            if (!lone)
                state.parts.add(Gauge.on(Gauge.DIAL, block, quarter, width / 2F, 0).cardinalLighting(lighting).light(light).extractRenderState());
            state.parts.add(Gauge.point(Gauge.on(lone ? Gauge.NEEDLE : Gauge.LONG_NEEDLE, block, quarter, width / 2F, 0), turned)
                .cardinalLighting(lighting).light(light).extractRenderState());
        }
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }
}
