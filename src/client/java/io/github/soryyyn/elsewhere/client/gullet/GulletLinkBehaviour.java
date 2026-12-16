package io.github.soryyyn.elsewhere.client.gullet;

import com.zurrtum.create.client.content.redstone.link.LinkBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.client.mixin.LinkBehaviourAccessor;

/** Create's frequency slots, on the front of a Gloam Gullet. */
public class GulletLinkBehaviour extends LinkBehaviour {
    public GulletLinkBehaviour(SmartBlockEntity gullet) {
        super(gullet);
        LinkBehaviourAccessor slots = (LinkBehaviourAccessor) this;
        slots.create_elsewhere$setFirstSlot(GloamGulletSlot.frequency(true));
        slots.create_elsewhere$setSecondSlot(GloamGulletSlot.frequency(false));
    }
}
