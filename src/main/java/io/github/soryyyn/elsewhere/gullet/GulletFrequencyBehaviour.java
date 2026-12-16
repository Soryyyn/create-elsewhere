package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.zurrtum.create.content.redstone.link.ServerLinkBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The two frequency slots of a Gloam Gullet: Create's Redstone Link slots (set by hand, by packet and by clipboard the
 * same way), but never on the redstone network, so Redstone Links with the same items don't notice the Gullet.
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
        ItemStack one = stack.copyWithCount(1);
        if (ItemStack.isSameItemSameComponents(one, (first ? frequencyFirst : frequencyLast).getStack()))
            return;
        if (first)
            frequencyFirst = Frequency.of(one);
        else
            frequencyLast = Frequency.of(one);
        changed.run();
    }
}
