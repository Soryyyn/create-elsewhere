package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.depths.CableItem;
import io.github.soryyyn.elsewhere.depths.Depth;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.item.Item;

/** What the void's ores and crystals give. */
public final class DepthsItems {
    public static final Item RAW_DRIFTSILVER = ElsewhereItems.register("raw_driftsilver", Item::new);
    public static final Item DRIFTSILVER_INGOT = ElsewhereItems.register("driftsilver_ingot", Item::new);
    public static final Item LITTORITE_SHARD = ElsewhereItems.register("littorite_shard", Item::new);
    public static final Item PELAGITE_SHARD = ElsewhereItems.register("pelagite_shard", Item::new);
    public static final Item UMBRITE_SHARD = ElsewhereItems.register("umbrite_shard", Item::new);
    public static final Item HADALITE_SHARD = ElsewhereItems.register("hadalite_shard", Item::new);

    /** What the crystals' ores give, and comets now and then. */
    public static final Item LITTORITE_DUST = ElsewhereItems.register("littorite_dust", Item::new);
    public static final Item PELAGITE_DUST = ElsewhereItems.register("pelagite_dust", Item::new);
    public static final Item UMBRITE_DUST = ElsewhereItems.register("umbrite_dust", Item::new);
    public static final Item HADALITE_DUST = ElsewhereItems.register("hadalite_dust", Item::new);

    /** Each lets a Rope Pulley in the End down to the bottom of the next layer. */
    public static final CableItem LITTORITE_CABLE = cable("littorite_cable", Depth.LIGHTLESS.top);
    public static final CableItem PELAGITE_CABLE = cable("pelagite_cable", Depth.EVENT_HORIZON.top);
    public static final CableItem UMBRITE_CABLE = cable("umbrite_cable", Depth.BOTTOM);

    public static final List<Item> DUSTS = List.of(LITTORITE_DUST, PELAGITE_DUST, UMBRITE_DUST, HADALITE_DUST);
    public static final List<Item> CABLES = List.of(LITTORITE_CABLE, PELAGITE_CABLE, UMBRITE_CABLE);

    /** In the order of the creative tab. */
    public static final List<Item> ITEMS = Stream.of(List.of(RAW_DRIFTSILVER, DRIFTSILVER_INGOT, LITTORITE_SHARD, PELAGITE_SHARD, UMBRITE_SHARD,
        HADALITE_SHARD), DUSTS, CABLES).flatMap(List::stream).toList();

    private DepthsItems() {
    }

    public static void register() {
    }

    private static CableItem cable(String name, int floor) {
        return ElsewhereItems.register(name, properties -> new CableItem(properties, floor));
    }
}
