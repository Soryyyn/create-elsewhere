package io.github.soryyyn.elsewhere.siphon;

import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Create's filter slot on the sides of a Gloam Siphon. The filter itself is kept by the {@link GloamSiphonBlockEntity},
 * which also saves, syncs and copies it.
 */
public class SiphonFilterBehaviour extends ServerFilteringBehaviour {
    private final GloamSiphonBlockEntity siphon;

    SiphonFilterBehaviour(GloamSiphonBlockEntity siphon) {
        super(siphon);
        this.siphon = siphon;
        forFluids();
    }

    @Override
    public ItemStack getFilter() {
        return siphon.filter();
    }

    @Override
    public boolean setFilter(ItemStack stack) {
        return siphon.setFilter(stack);
    }

    /** Without Gloam a click with a bucket is meant to open the Siphon. */
    @Override
    public boolean isActive() {
        return siphon.hasGloam();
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
