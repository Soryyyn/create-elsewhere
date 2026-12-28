package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumGaugeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumGaugeBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** The needle on each dial of a vacuum gauge. It turns in the dial's corner from nearly flat to nearly upright, as on Create's gauges. */
final class VacuumGaugeParts implements MovingParts<VacuumGaugeBlockEntity> {
    private static final PartialModel NEEDLE = PartialModel.of(CreateElsewhere.asResource("block/vacuum_gauge/needle"));
    /** Where it turns, from the bottom and from the right of the dial, and how it points at 0 and at 10, as tools/pressure_models.py has it. */
    private static final float PIVOT = 5.75F / 16, RESTS = 10, FULL = 80;

    @Override
    public void place(VacuumGaugeBlockEntity gauge, float partialTick, Stage stage) {
        BlockState block = gauge.getBlockState();
        float up = Mth.DEG_TO_RAD * (Mth.lerp(Gauge.turned(gauge, partialTick), RESTS, FULL) + Gauge.trembles(gauge));
        for (Direction side : Direction.Plane.HORIZONTAL)
            if (VacuumGaugeBlock.hasDial(block, side))
                stage.part(NEEDLE).rotateYCentered(MovingParts.north(side) - MovingParts.north(Direction.EAST))
                    .translate(0, PIVOT, PIVOT).rotateX(-up).translate(0, -PIVOT, -PIVOT);
    }
}
