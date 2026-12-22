package io.github.soryyyn.elsewhere.depths;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.Locale;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/** The three parts of the void under the End, from the islands down. Each is a biome. */
public enum Depth {
    SHALLOWS(0), LIGHTLESS(-128), EVENT_HORIZON(-320);

    /** Where the void ends. */
    public static final int BOTTOM = -512;

    public final int top;
    public final ResourceKey<Biome> biome =
        ResourceKey.create(Registries.BIOME, CreateElsewhere.asResource("the_" + name().toLowerCase(Locale.ROOT)));

    Depth(int top) {
        this.top = top;
    }

    public static Depth at(double y) {
        return y < EVENT_HORIZON.top ? EVENT_HORIZON : y < LIGHTLESS.top ? LIGHTLESS : SHALLOWS;
    }
}
