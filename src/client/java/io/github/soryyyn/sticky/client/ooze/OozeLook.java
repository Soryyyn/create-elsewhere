package io.github.soryyyn.sticky.client.ooze;

import io.github.soryyyn.sticky.ooze.Cloning;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;

/** Which mobs are drawn as ooze: the copies, and mobs a Ponder scene shows as copies (client only, never saved). */
public final class OozeLook {
    private static final Set<Entity> FORCED = Collections.newSetFromMap(new WeakHashMap<>());

    private OozeLook() {
    }

    public static boolean ooze(Entity entity) {
        return Cloning.isCopy(entity) || FORCED.contains(entity);
    }

    /** Draws {@code entity} as an ooze copy; for Ponder scenes, whose mobs carry no synced data. */
    public static <T extends Entity> T force(T entity) {
        FORCED.add(entity);
        return entity;
    }
}
