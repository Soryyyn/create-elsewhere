package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.flywheel.lib.transform.Affine;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Void Lung's bellows, sucked in the further the harder it pulls, and the needle of its gauge. Modelled with the output up
 * and the dial below (tools/pressure_models.py), and turned the way its blockstate turns the plates.
 */
final class VoidLungParts implements MovingParts<VoidLungBlockEntity> {
    private static final PartialModel BELLOWS = model("bellows"), TORN = model("bellows_cracked");
    /** How much narrower the bellows are at the bottom of the void. */
    private static final float SUCKED_IN = 0.28F;

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/void_lung/" + name));
    }

    @Override
    public void place(VoidLungBlockEntity lung, float partialTick, Stage stage) {
        BlockState block = lung.getBlockState();
        Direction facing = block.getValue(VoidLungBlock.FACING);
        float width = 1 - SUCKED_IN * Gauge.pull(lung, partialTick);
        MovingParts.face(stage.part(block.getValue(VoidLungBlock.STRAINED) ? TORN : BELLOWS), facing).translate(0.5F, 0, 0.5F).scale(width, 1, width)
            .translate(-0.5F, 0, -0.5F);
        // From the north side, where needles are modelled, to the dial below, its zero turned so that it stands upright on a lung that lies.
        Affine<?> needle = MovingParts.face(stage.part(Gauge.LONG_NEEDLE), facing).rotateXCentered(-Mth.HALF_PI).rotateZCentered(Mth.PI);
        Gauge.point(needle, Gauge.needle(lung, partialTick));
    }
}
