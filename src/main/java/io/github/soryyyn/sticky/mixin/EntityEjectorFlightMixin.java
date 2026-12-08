package io.github.soryyyn.sticky.mixin;

import io.github.soryyyn.sticky.rebound.EjectorFlight;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Gives every entity its {@link EjectorFlight}: when the last ejector throw it is flying from lands. */
@Mixin(Entity.class)
public abstract class EntityEjectorFlightMixin implements EjectorFlight {
    @Unique
    private long createSticky$thrownUntil = Long.MIN_VALUE;

    @Override
    public long createSticky$thrownUntil() {
        return createSticky$thrownUntil;
    }

    @Override
    public void createSticky$setThrownUntil(long gameTime) {
        createSticky$thrownUntil = gameTime;
    }
}
