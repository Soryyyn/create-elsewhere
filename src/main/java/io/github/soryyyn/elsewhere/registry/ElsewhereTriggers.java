package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.advancement.ElsewhereTrigger;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** What the advancements of the tab wait for that vanilla's triggers can't see. */
public final class ElsewhereTriggers {
    /** A Destabilizer made Unstable Matter, for players within 16 blocks. */
    public static final ElsewhereTrigger DESTABILIZED = register("destabilized");
    /** A package came out of the Voidport it was sent to, for players within 16 blocks. */
    public static final ElsewhereTrigger PACKAGE_ARRIVED = register("package_arrived");

    private ElsewhereTriggers() {
    }

    private static ElsewhereTrigger register(String name) {
        ElsewhereTrigger trigger = new ElsewhereTrigger(CreateElsewhere.asResource(name));
        return Registry.register(BuiltInRegistries.TRIGGER_TYPES, trigger.id(), trigger);
    }

    public static void register() {
    }
}
