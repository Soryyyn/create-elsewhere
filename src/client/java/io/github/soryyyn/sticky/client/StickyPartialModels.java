package io.github.soryyyn.sticky.client;

import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.sticky.CreateSticky;

/** Models drawn moving by block entity renderers; made before the models load, so they are baked with the rest. */
public final class StickyPartialModels {
    /** The Ooze Well's pump chamber: copper posts, glass and lid, stroking up and down. */
    public static final PartialModel OOZE_WELL_CHAMBER = PartialModel.of(CreateSticky.asResource("block/ooze_well/chamber"));
    /** The Bendy Shaft's cuff on the end of a shaft, turning with it. */
    public static final PartialModel BENDY_COUPLING_CUFF = PartialModel.of(CreateSticky.asResource("block/bendy_coupling/cuff"));

    private StickyPartialModels() {
    }

    public static void init() {
    }
}
