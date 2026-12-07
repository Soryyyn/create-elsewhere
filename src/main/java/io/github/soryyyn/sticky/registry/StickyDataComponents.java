package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BeeVariant;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StickyDataComponents {
    /** The bee in a Bottled Bee. */
    public static final DataComponentType<BeeVariant> BEE_VARIANT = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("bee_variant"),
        DataComponentType.<BeeVariant>builder().persistent(BeeVariant.CODEC)
            .networkSynchronized(BeeVariant.STREAM_CODEC).build());

    private StickyDataComponents() {
    }

    public static void register() {
    }
}
