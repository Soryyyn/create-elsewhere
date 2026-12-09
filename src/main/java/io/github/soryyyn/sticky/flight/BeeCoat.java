package io.github.soryyyn.sticky.flight;

import java.util.Locale;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * The colours a Mechanical Bee wears in a world: brass at home, red hot in the Nether, purpur in the End. A bee
 * flying to another world changes coat going through the portal, half on each side.
 */
public enum BeeCoat {
    BRASS, NETHER, END;

    private static final BeeCoat[] ALL = values();

    /** The coat a bee wears in {@code dimension}: brass in every world but the Nether and the End. */
    public static BeeCoat of(ResourceKey<Level> dimension) {
        if (dimension == Level.NETHER)
            return NETHER;
        if (dimension == Level.END)
            return END;
        return BRASS;
    }

    static BeeCoat byIndex(int index) {
        return ALL[Math.min(index, ALL.length - 1)];
    }

    /** Its name in texture paths: brass, nether, end. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
