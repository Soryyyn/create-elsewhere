package io.github.soryyyn.elsewhere.client.funnel;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.content.logistics.funnel.FunnelFilterSlotPositioning;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import io.github.soryyyn.elsewhere.funnel.GloamFunnelBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import net.minecraft.world.item.ItemStack;

/** The filter of a Gloam Funnel, where Create's funnels have theirs. */
public final class FunnelFilterSlot {
    private FunnelFilterSlot() {
    }

    public static void register() {
        BlockEntityBehaviour.addClient(ElsewhereBlockEntityTypes.GLOAM_FUNNEL, FunnelFilterSlot::behaviour);
    }

    private static FilteringBehaviour<?> behaviour(GloamFunnelBlockEntity funnel) {
        return new FilteringBehaviour<>(funnel, new FunnelFilterSlotPositioning()) {
            /** Both do something to the funnel, also when they hit the slot. */
            @Override
            public boolean bypassesInput(ItemStack held) {
                return held.is(AllItems.WRENCH) || held.is(ElsewhereItems.GLOAM_FUNNEL);
            }
        };
    }
}
