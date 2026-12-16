package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.zurrtum.create.content.redstone.link.ServerLinkBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The two items a Gloam Gullet is linked by: Create's Redstone Link slots, so that a clipboard copies them between the two,
 * but never on the redstone network, so Redstone Links with the same items don't notice the Gullet.
 */
public class GulletFrequencyBehaviour extends ServerLinkBehaviour {
    private final Runnable changed;

    public GulletFrequencyBehaviour(SmartBlockEntity be, Runnable changed) {
        super(be);
        this.changed = changed;
    }

    public GulletChannel channel() {
        return new GulletChannel(frequencyFirst, frequencyLast);
    }

    /** Create's puts the block on the redstone network. */
    @Override
    public void initialize() {
    }

    @Override
    public void unload() {
    }

    @Override
    public void notifySignalChange() {
    }

    @Override
    public void setFrequency(boolean first, ItemStack stack) {
        Frequency plain = GulletChannel.plain(stack);
        if (plain.equals(first ? frequencyFirst : frequencyLast))
            return;
        if (first)
            frequencyFirst = plain;
        else
            frequencyLast = plain;
        changed.run();
    }
}
