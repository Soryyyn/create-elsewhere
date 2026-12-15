package io.github.soryyyn.elsewhere.client.abyssal;

import com.zurrtum.create.client.catnip.render.SpriteShiftEntry;
import com.zurrtum.create.client.catnip.render.SpriteShifter;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.elsewhere.CreateElsewhere;

/** The Abyssal Pulley's moving parts: its coil and its armoured hose, like the Hose Pulley's. */
public final class AbyssalPulleyModels {
    public static final PartialModel COIL = part("coil");
    public static final PartialModel HOSE = part("hose");
    public static final PartialModel HOSE_HALF = part("hose_half");
    public static final PartialModel NOZZLE = part("nozzle");
    public static final PartialModel NOZZLE_HALF = part("nozzle_half");
    public static final SpriteShiftEntry COIL_SHIFT = SpriteShifter.get(
        CreateElsewhere.asResource("block/abyssal_pulley_coil"),
        CreateElsewhere.asResource("block/abyssal_pulley_coil_scroll"));

    private AbyssalPulleyModels() {
    }

    /** Loads the class, so the parts are known before the models load. */
    public static void init() {
    }

    private static PartialModel part(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/abyssal_pulley/" + name));
    }
}
