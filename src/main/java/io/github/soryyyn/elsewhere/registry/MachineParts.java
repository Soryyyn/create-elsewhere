package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.content.processing.sequenced.SequencedAssemblyItem;
import java.util.List;
import net.minecraft.world.item.Item;

/** What the machines are made of and nothing else, each made with one of Create's machines (tools/machine_parts.py). */
public final class MachineParts {
    public static final Item BELLOWS = ElsewhereItems.register("bellows", Item::new);
    public static final Item SEALED_PISTON = ElsewhereItems.register("sealed_piston", Item::new);
    public static final Item COPPER_COIL = ElsewhereItems.register("copper_coil", Item::new);
    public static final Item VACUUM_GAUGE = ElsewhereItems.register("vacuum_gauge", Item::new);
    public static final Item IRON_SHUTTER = ElsewhereItems.register("iron_shutter", Item::new);
    public static final Item DRIFTSILVER_SHEET = ElsewhereItems.register("driftsilver_sheet", Item::new);
    public static final Item DRIFTSILVER_RING = ElsewhereItems.register("driftsilver_ring", Item::new);
    public static final Item POLISHED_HADALITE = ElsewhereItems.register("polished_hadalite", Item::new);
    public static final Item MATTER_CELL = ElsewhereItems.register("matter_cell", Item::new);

    /** On their way through a sequenced assembly; Create keeps its own out of its creative tab too. */
    public static final SequencedAssemblyItem INCOMPLETE_BELLOWS = ElsewhereItems.register("incomplete_bellows", SequencedAssemblyItem::new);
    public static final SequencedAssemblyItem INCOMPLETE_MATTER_CELL = ElsewhereItems.register("incomplete_matter_cell", SequencedAssemblyItem::new);

    /** In the order of the creative tab: what the vacuum machines need, and what comes of the void's metal and crystal. */
    public static final List<Item> OF_VACUUM = List.of(BELLOWS, SEALED_PISTON, COPPER_COIL, VACUUM_GAUGE, IRON_SHUTTER),
        OF_THE_VOID = List.of(DRIFTSILVER_SHEET, DRIFTSILVER_RING, POLISHED_HADALITE);

    private MachineParts() {
    }

    public static void register() {
    }
}
