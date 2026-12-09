package io.github.soryyyn.sticky.mixin;

import net.minecraft.world.entity.animal.golem.CopperGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether a copper golem is waxed (it then never ages): its next weathering tick is -2. */
@Mixin(CopperGolem.class)
public interface CopperGolemAccessor {
    @Accessor("nextWeatheringTick")
    long createSticky$nextWeatheringTick();
}
