package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.VoidTapBlockEntity;
import net.minecraft.util.Mth;

/** The floor of a Void Tap, a flap that drops open on its hinge while it draws, and the leather round it, which is sucked in. */
final class VoidTapParts implements MovingParts<VoidTapBlockEntity> {
    private static final PartialModel FLAP = model("flap"), LEATHER = model("leather");
    /** How far the hinge is from the north side, as tools/pressure_models.py has it. */
    private static final float HINGE = 2F / 16;
    /** How much narrower the leather is when it draws the most. */
    private static final float SUCKED_IN = 0.28F;

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/void_tap/" + name));
    }

    @Override
    public void place(VoidTapBlockEntity tap, float partialTick, Stage stage) {
        float open = tap.open(partialTick), width = 1 - SUCKED_IN * open;
        stage.part(FLAP).translate(0, 0, HINGE).rotateX(open * Mth.HALF_PI).translate(0, 0, -HINGE);
        stage.part(LEATHER).translate(0.5F, 0, 0.5F).scale(width, 1, width).translate(-0.5F, 0, -0.5F);
    }

    @Override
    public boolean leaveBlock() {
        return true;
    }
}
