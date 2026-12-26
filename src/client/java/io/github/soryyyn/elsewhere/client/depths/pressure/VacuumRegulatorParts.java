package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.flywheel.lib.transform.Affine;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** A regulator's wheel, which turns once round from 0 to 10 VU, and on both gauges the needle and a black mark at what it is set to. */
final class VacuumRegulatorParts implements MovingParts<VacuumRegulatorBlockEntity> {
    private static final PartialModel WHEEL = model("wheel"), MARK = model("mark");
    /** From the block's middle to the middle of its gauges, away from the wheel, as tools/pressure_models.py has it. */
    private static final float OFF = 1.5F / 16;
    private static final float WHEEL_STEP = Mth.TWO_PI / 10;

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/vacuum_regulator/" + name));
    }

    @Override
    public void place(VacuumRegulatorBlockEntity regulator, float partialTick, Stage stage) {
        BlockState block = regulator.getBlockState();
        Direction wheel = VacuumRegulatorBlock.wheel(block);
        float set = regulator.getBehaviour(Gauge.TYPE) instanceof RegulatorGauge gauge ? gauge.set(partialTick) : regulator.set();
        MovingParts.face(stage.part(WHEEL), wheel).rotateYCentered(-set * WHEEL_STEP);
        for (Direction side : Direction.Plane.HORIZONTAL)
            if (side.getAxis() != block.getValue(VacuumRegulatorBlock.FACING).getAxis() && side.getAxis() != wheel.getAxis()) {
                on(stage.part(MARK), side, wheel, Mth.DEG_TO_RAD * (Gauge.ZERO + Gauge.STEP * set));
                on(stage.part(Gauge.LONG_NEEDLE), side, wheel, Gauge.needle(regulator, partialTick));
            }
    }

    /** Puts a hand on the gauge on that side, pointing so far clockwise from up. */
    private static void on(Affine<?> hand, Direction side, Direction wheel, float turned) {
        hand.translate(0.5F + side.getStepX() * 0.5F - wheel.getStepX() * OFF, 0.5F - wheel.getStepY() * OFF, 0.5F + side.getStepZ() * 0.5F - wheel.getStepZ() * OFF)
            .rotateY(MovingParts.north(side)).rotateZ(turned).translate(-0.5F, -0.5F, 0);
    }
}
