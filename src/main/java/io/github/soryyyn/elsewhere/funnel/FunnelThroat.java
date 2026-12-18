package io.github.soryyyn.elsewhere.funnel;

import com.zurrtum.create.catnip.math.BlockFace;
import com.zurrtum.create.content.logistics.funnel.AbstractFunnelBlock;
import com.zurrtum.create.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import com.zurrtum.create.foundation.item.ItemHelper.ExtractionCountMode;
import java.util.function.Predicate;
import net.minecraft.world.item.ItemStack;

/**
 * Where Create's funnels have the chest behind them, a Gloam Funnel has its throat: what belts and depots put in goes to
 * {@link GloamFunnelBlockEntity#swallow}. Nothing comes out this way.
 */
class FunnelThroat extends InvManipulationBehaviour {
    private final GloamFunnelBlockEntity funnel;

    FunnelThroat(GloamFunnelBlockEntity funnel) {
        super(funnel, (level, pos, state) -> new BlockFace(pos, AbstractFunnelBlock.getFunnelFacing(state).getOpposite()));
        this.funnel = funnel;
    }

    @Override
    public ItemStack insert(ItemStack stack) {
        boolean simulate = simulateNext;
        simulateNext = false;
        return funnel.swallow(stack, simulate);
    }

    @Override
    public ItemStack extract(ExtractionCountMode mode, int amount, Predicate<ItemStack> filter) {
        simulateNext = false;
        return ItemStack.EMPTY;
    }

    /** What is behind it is not its business. */
    @Override
    public void findNewCapability() {
    }
}
