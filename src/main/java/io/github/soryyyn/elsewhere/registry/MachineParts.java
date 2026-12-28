package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.content.processing.sequenced.SequencedAssemblyItem;
import java.util.List;
import net.minecraft.world.item.Item;

/** Items that only go into the machines and into each other, made with Create's machines (tools/machine_parts.py). */
public final class MachineParts {
    public static final Item AIRTIGHT_SEAL = ElsewhereItems.register("airtight_seal", Item::new);
    public static final Item ONE_WAY_VALVE = ElsewhereItems.register("one_way_valve", Item::new);
    public static final Item LEATHER_PRESSURE_INDICATOR = ElsewhereItems.register("leather_pressure_indicator", Item::new);
    public static final Item DRIFTSILVER_SHEET = ElsewhereItems.register("driftsilver_sheet", Item::new);
    public static final Item MATTER_CELL = ElsewhereItems.register("matter_cell", Item::new);

    /** On their way through a sequenced assembly; Create keeps its own out of its creative tab too. */
    public static final SequencedAssemblyItem INCOMPLETE_AIRTIGHT_SEAL = halfFinished("incomplete_airtight_seal");
    public static final SequencedAssemblyItem INCOMPLETE_ONE_WAY_VALVE = halfFinished("incomplete_one_way_valve");
    public static final SequencedAssemblyItem INCOMPLETE_LEATHER_PRESSURE_INDICATOR = halfFinished("incomplete_leather_pressure_indicator");
    public static final SequencedAssemblyItem INCOMPLETE_MATTER_CELL = halfFinished("incomplete_matter_cell");

    /** In the order of the creative tab. */
    public static final List<Item> OF_VACUUM = List.of(AIRTIGHT_SEAL, ONE_WAY_VALVE, LEATHER_PRESSURE_INDICATOR);

    private MachineParts() {
    }

    public static void register() {
    }

    private static SequencedAssemblyItem halfFinished(String name) {
        return ElsewhereItems.register(name, properties -> new SequencedAssemblyItem(properties.stacksTo(1)));
    }
}
