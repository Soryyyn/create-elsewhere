package io.github.soryyyn.elsewhere.mixin;

import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ExperienceOrb.class)
public interface ExperienceOrbAccessor {
    /** How many orbs of the same value this one stands for. */
    @Accessor("count")
    int create_elsewhere$getCount();
}
