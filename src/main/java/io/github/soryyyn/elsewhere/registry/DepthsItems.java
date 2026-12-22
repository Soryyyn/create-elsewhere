package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.depths.CrystalRopeItem;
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
    public static final CrystalRopeItem LITTORITE_ROPE = rope("littorite_rope", Depth.LIGHTLESS.top);
    public static final CrystalRopeItem PELAGITE_ROPE = rope("pelagite_rope", Depth.EVENT_HORIZON.top);
    public static final CrystalRopeItem UMBRITE_ROPE = rope("umbrite_rope", Depth.BOTTOM);

    public static final List<Item> DUSTS = List.of(LITTORITE_DUST, PELAGITE_DUST, UMBRITE_DUST, HADALITE_DUST);
    public static final List<Item> ROPES = List.of(LITTORITE_ROPE, PELAGITE_ROPE, UMBRITE_ROPE);

    /** In the order of the creative tab. */
    public static final List<Item> ITEMS = Stream.of(List.of(RAW_DRIFTSILVER, DRIFTSILVER_INGOT, LITTORITE_SHARD, PELAGITE_SHARD, UMBRITE_SHARD,
        HADALITE_SHARD), DUSTS, ROPES).flatMap(List::stream).toList();

    private DepthsItems() {
    }

    public static void register() {
    }

    private static CrystalRopeItem rope(String name, int floor) {
        return ElsewhereItems.register(name, properties -> new CrystalRopeItem(properties, floor));
    }
}
