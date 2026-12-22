package io.github.soryyyn.elsewhere.depths.pressure.machine;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * The dusts a Crystallization Chamber grows into whole crystals, one for each layer. They are looked up by id when used, so a
 * crystal whose items are not there leaves no gap in the code: its dust is simply not taken.
 */
public enum Seed {
    LITTORITE(0xC4AEE6, 1), PELAGITE(0x6FB8FF, 3), UMBRITE(0xF3AF7B, 6), HADALITE(0x81F7B0, 10);

    public final int colour;
    /** How hard the chamber must pull for it to grow, in atm: what a lung brings from the deepest place the crystal grows. */
    public final int atm;
    private final String name = name().toLowerCase(Locale.ROOT);

    Seed(int colour, int atm) {
        this.colour = colour;
        this.atm = atm;
    }

    public String id() {
        return name;
    }

    public Optional<Item> dust() {
        return BuiltInRegistries.ITEM.getOptional(CreateElsewhere.asResource(name + "_dust"));
    }

    public Optional<Item> shard() {
        return BuiltInRegistries.ITEM.getOptional(CreateElsewhere.asResource(name + "_shard"));
    }

    /** What grows in the chamber while it grows: the crystal's cluster, if it has one. */
    public Optional<Block> cluster() {
        return BuiltInRegistries.BLOCK.getOptional(CreateElsewhere.asResource(name + "_cluster"));
    }

    /** The crystal this is the dust of, if it has a shard to grow into. */
    public static @Nullable Seed of(ItemStack stack) {
        if (stack.isEmpty())
            return null;
        for (Seed seed : values())
            if (seed.dust().filter(item -> stack.is(item)).isPresent() && seed.shard().isPresent())
                return seed;
        return null;
    }

    public static @Nullable Seed byId(String id) {
        for (Seed seed : values())
            if (seed.name.equals(id))
                return seed;
        return null;
    }
}
