package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.advancement.ElsewhereTrigger;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** What the advancements of the tab wait for that vanilla's triggers can't see. */
public final class ElsewhereTriggers {
    /** A Crystallization Chamber grew its shards, for players within 16 blocks. */
    public static final ElsewhereTrigger SHARD_GROWN = register("shard_grown");
    /** A player in the End below y -64, where the void kills, stands in a Void Dome's bubble. */
    public static final ElsewhereTrigger IN_BUBBLE = register("in_bubble");
    /** A full Void Lung from the bottom was set down or placed at y 0 or higher in the End, for players within 32 blocks. */
    public static final ElsewhereTrigger LUNG_BROUGHT_UP = register("lung_brought_up");
    /** A Destabilizer made Unstable Matter, for players within 16 blocks. */
    public static final ElsewhereTrigger DESTABILIZED = register("destabilized");
    /** A package came out of the Voidport it was sent to, for players within 16 blocks. */
    public static final ElsewhereTrigger PACKAGE_ARRIVED = register("package_arrived");
    /** A contraption with Abyssal Glue in it is at the bottom of the void, for players on it or within 32 blocks. */
    public static final ElsewhereTrigger GLUE_AT_BOTTOM = register("glue_at_bottom");

    private ElsewhereTriggers() {
    }

    private static ElsewhereTrigger register(String name) {
        ElsewhereTrigger trigger = new ElsewhereTrigger(CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.TRIGGER_TYPES, trigger.id(), trigger);
    }

    public static void register() {
    }
}
