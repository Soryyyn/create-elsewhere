package io.github.soryyyn.elsewhere.client.gullet;

import com.zurrtum.create.client.content.redstone.link.LinkBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.client.mixin.LinkBehaviourAccessor;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Create's frequency slots, on the front of a Gloam Gullet. */
public class GulletLinkBehaviour extends LinkBehaviour {
    public GulletLinkBehaviour(SmartBlockEntity gullet) {
        super(gullet);
        LinkBehaviourAccessor slots = (LinkBehaviourAccessor) this;
        slots.create_elsewhere$setFirstSlot(GloamGulletSlot.frequency(true));
        slots.create_elsewhere$setSecondSlot(GloamGulletSlot.frequency(false));
    }

    /** A Gloam Tether takes the frequency over instead of going into a slot. */
    @Override
    public boolean testHit(Boolean first, Vec3 hit) {
        Player player = Minecraft.getInstance().player;
        return (player == null || !player.isHolding(ElsewhereItems.GLOAM_TETHER)) && super.testHit(first, hit);
    }
}
