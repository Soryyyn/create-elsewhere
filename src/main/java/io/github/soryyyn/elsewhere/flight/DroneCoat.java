package io.github.soryyyn.elsewhere.flight;

import java.util.Locale;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * The colours a Gloam Drone wears in a world: brass at home, red hot in the Nether, purpur in the End. A drone
 * flying to another world changes coat going through the portal, half on each side.
 */
public enum DroneCoat {
    BRASS, NETHER, END;

    private static final DroneCoat[] ALL = values();

    /** The coat a drone wears in {@code dimension}: brass in every world but the Nether and the End. */
    public static DroneCoat of(ResourceKey<Level> dimension) {
        if (dimension == Level.NETHER)
            return NETHER;
        if (dimension == Level.END)
            return END;
        return BRASS;
    }

    static DroneCoat byIndex(int index) {
        return ALL[Math.min(index, ALL.length - 1)];
    }

    /** Its name in texture paths: brass, nether, end. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
