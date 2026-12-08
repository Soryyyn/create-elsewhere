package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.link.LinkedHive;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StickyDataComponents {
    /** The bee in a Bottled Bee. */
    public static final DataComponentType<BeeVariant> BEE_VARIANT = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("bee_variant"),
        DataComponentType.<BeeVariant>builder().persistent(BeeVariant.CODEC)
            .networkSynchronized(BeeVariant.STREAM_CODEC).build());

    /** The hives a Hive Link is linked to. */
    public static final DataComponentType<List<LinkedHive>> LINKED_HIVES = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("linked_hives"),
        DataComponentType.<List<LinkedHive>>builder().persistent(LinkedHive.CODEC.listOf())
            .networkSynchronized(LinkedHive.STREAM_CODEC.apply(ByteBufCodecs.list())).build());

    /** Coats left in a Honey Grease tube. */
    public static final DataComponentType<Integer> GREASE_USES = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("grease_uses"),
        DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0, 64))
            .networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** Coats of honey left on a pair of boots (Sticky Soles): one per contraption ridden. */
    public static final DataComponentType<Integer> STICKY_SOLES = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("sticky_soles"),
        DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(1, 64))
            .networkSynchronized(ByteBufCodecs.VAR_INT).build());

    private StickyDataComponents() {
    }

    public static void register() {
    }
}
