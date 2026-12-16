package io.github.soryyyn.elsewhere.client.mixin;

import com.zurrtum.create.client.content.redstone.link.LinkBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.ValueBoxTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Create's frequency slots always sit where the Redstone Link has them; a Gloam Gullet has them on its front. */
@Mixin(value = LinkBehaviour.class, remap = false)
public interface LinkBehaviourAccessor {
    @Accessor("firstSlot")
    void create_elsewhere$setFirstSlot(ValueBoxTransform slot);

    @Accessor("secondSlot")
    void create_elsewhere$setSecondSlot(ValueBoxTransform slot);
}
