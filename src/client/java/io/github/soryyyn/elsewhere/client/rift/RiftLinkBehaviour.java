package io.github.soryyyn.elsewhere.client.rift;

import com.zurrtum.create.client.content.redstone.link.LinkBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.client.mixin.LinkBehaviourAccessor;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Create's frequency slots, on the front of a Gloam Rift. */
public class RiftLinkBehaviour extends LinkBehaviour {
    public RiftLinkBehaviour(SmartBlockEntity rift) {
        super(rift);
        LinkBehaviourAccessor slots = (LinkBehaviourAccessor) this;
        slots.create_elsewhere$setFirstSlot(GloamRiftSlot.frequency(true));
        slots.create_elsewhere$setSecondSlot(GloamRiftSlot.frequency(false));
    }

    /** A Rift Anchor takes the frequency over instead of going into a slot. */
    @Override
    public boolean testHit(Boolean first, Vec3 hit) {
        Player player = Minecraft.getInstance().player;
        return (player == null || !player.isHolding(ElsewhereItems.RIFT_ANCHOR)) && super.testHit(first, hit);
    }
}
