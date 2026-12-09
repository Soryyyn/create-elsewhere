package io.github.soryyyn.sticky.client;

import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.sticky.CreateSticky;

/** Models drawn moving by block entity renderers; made before the models load, so they are baked with the rest. */
public final class StickyPartialModels {
    /** The Ooze Well's rocking beam, with its head and counterweight. */
    public static final PartialModel OOZE_WELL_BEAM = PartialModel.of(CreateSticky.asResource("block/ooze_well/beam"));

    private StickyPartialModels() {
    }

    public static void init() {
    }
}
