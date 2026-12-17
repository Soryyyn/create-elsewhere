package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Create's filter slot on the rim of a Gloam Siphon's funnel, as on a Funnel. The filter itself is kept by the
 * {@link GloamSiphonBlockEntity}, which also saves, syncs and copies it.
 */
public class SiphonFilterBehaviour extends ServerFilteringBehaviour {
    private final GloamSiphonEntryBlockEntity entry;

    SiphonFilterBehaviour(GloamSiphonEntryBlockEntity entry) {
        super(entry);
        this.entry = entry;
        forFluids();
    }

    @Override
    public ItemStack getFilter() {
        GloamSiphonBlockEntity siphon = entry.siphon();
        return siphon == null ? ItemStack.EMPTY : siphon.filter();
    }

    @Override
    public boolean setFilter(ItemStack stack) {
        GloamSiphonBlockEntity siphon = entry.siphon();
        return siphon != null && siphon.setFilter(stack);
    }

    /** Without Gloam a click with a bucket is meant to open the Siphon. */
    @Override
    public boolean isActive() {
        GloamSiphonBlockEntity siphon = entry.siphon();
        return siphon != null && siphon.hasGloam();
    }

    @Override
    public void write(ValueOutput view, boolean clientPacket) {
    }

    @Override
    public void read(ValueInput view, boolean clientPacket) {
    }

    @Override
    public boolean writeToClipboard(ValueOutput view, Direction side) {
        return false;
    }

    @Override
    public boolean readFromClipboard(ValueInput view, Player player, Direction side, boolean simulate) {
        return false;
    }
}
