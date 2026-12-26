package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.FootValveBlockEntity;

/** The cube of Stabilized Matter in a Foot Valve, which turns the faster the more it pulls. */
final class FootValveParts implements MovingParts<FootValveBlockEntity> {
    private static final PartialModel CORE = PartialModel.of(CreateElsewhere.asResource("block/foot_valve/core"));

    @Override
    public void place(FootValveBlockEntity valve, float partialTick, Stage stage) {
        stage.part(CORE).rotateYCenteredDegrees(valve.turn(partialTick));
    }
}
