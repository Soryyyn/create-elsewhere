package io.github.soryyyn.elsewhere.client.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The level of a Ponder scene's particles: Create keeps every client level that is made, so the scene's own particles use that one too. */
@Mixin(ParticleEngine.class)
public interface ParticleEngineAccessor {
    @Accessor("level")
    ClientLevel createElsewhere$level();
}
