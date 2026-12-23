package io.github.soryyyn.elsewhere.depths.pressure;

import net.minecraft.world.item.Item;

/** Goes onto a vacuum line ({@link VacuumLineBlock}). */
public class CollarItem extends Item {
    public final Collar collar;

    public CollarItem(Properties properties, Collar collar) {
        super(properties);
        this.collar = collar;
    }
}
