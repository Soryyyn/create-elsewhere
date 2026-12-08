package io.github.soryyyn.sticky.mixin;

import net.minecraft.world.entity.animal.bee.Bee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Bee.class)
public interface BeeAccessor {
    @Invoker("getCropsGrownSincePollination")
    int sticky$cropsGrown();

    @Invoker("incrementNumCropsGrownSincePollination")
    void sticky$grewCrop();
}
