package io.github.soryyyn.elsewhere.client.rift;

import com.zurrtum.create.client.content.redstone.link.LinkBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.client.mixin.LinkBehaviourAccessor;

/** Create's frequency slots, on the front of a Gloam Rift. */
public class RiftLinkBehaviour extends LinkBehaviour {
    public RiftLinkBehaviour(SmartBlockEntity rift) {
        super(rift);
        LinkBehaviourAccessor slots = (LinkBehaviourAccessor) this;
        slots.create_elsewhere$setFirstSlot(GloamRiftSlot.frequency(true));
        slots.create_elsewhere$setSecondSlot(GloamRiftSlot.frequency(false));
    }
}
