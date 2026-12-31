package io.github.soryyyn.elsewhere.client.mixin;

import com.zurrtum.create.client.ponder.api.level.PonderLevel;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A Ponder scene's own particles: its level only makes new ones by their type. */
@Mixin(PonderLevel.class)
public interface PonderLevelAccessor {
    @Accessor("particleEngine")
    ParticleEngine createElsewhere$particleEngine();
}
