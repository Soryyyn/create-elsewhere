package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VoidTapBlockEntity;
import net.minecraft.util.Mth;

/** The floor of a Void Tap: a flap that drops open on its hinge while it draws. */
final class VoidTapParts implements MovingParts<VoidTapBlockEntity> {
    private static final PartialModel FLAP = PartialModel.of(CreateElsewhere.asResource("block/void_tap/flap"));
    /** How far the hinge is from the north side, as tools/pressure_models.py has it. */
    private static final float HINGE = 2F / 16;

    @Override
    public void place(VoidTapBlockEntity tap, float partialTick, Stage stage) {
        stage.part(FLAP).translate(0, 0, HINGE).rotateX(tap.open(partialTick) * Mth.HALF_PI).translate(0, 0, -HINGE);
    }

    @Override
    public boolean leaveBlock() {
        return true;
    }
}
