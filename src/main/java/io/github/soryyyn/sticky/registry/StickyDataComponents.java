package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.buzzer.LinkedHive;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StickyDataComponents {
    /** The hives a Buzzer is linked to. */
    public static final DataComponentType<List<LinkedHive>> LINKED_HIVES = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("linked_hives"),
        DataComponentType.<List<LinkedHive>>builder().persistent(LinkedHive.CODEC.listOf())
            .networkSynchronized(LinkedHive.STREAM_CODEC.apply(ByteBufCodecs.list())).build());

    /** Coats left in a Grease Syringe. */
    public static final DataComponentType<Integer> GREASE_USES = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("grease_uses"),
        DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0, 64))
            .networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** The mob samples in an Ooze Syringe. */
    public static final DataComponentType<io.github.soryyyn.sticky.ooze.CloneSamples> CLONE_SAMPLES = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("clone_samples"),
        DataComponentType.<io.github.soryyyn.sticky.ooze.CloneSamples>builder()
            .persistent(io.github.soryyyn.sticky.ooze.CloneSamples.CODEC)
            .networkSynchronized(io.github.soryyyn.sticky.ooze.CloneSamples.STREAM_CODEC).build());

    /** The mob a Cloning Chamber grows, kept on its item when it is broken. */
    public static final DataComponentType<net.minecraft.world.entity.EntityType<?>> CLONED_MOB = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("cloned_mob"),
        DataComponentType.<net.minecraft.world.entity.EntityType<?>>builder()
            .persistent(net.minecraft.world.entity.EntityType.CODEC)
            .networkSynchronized(net.minecraft.world.entity.EntityType.STREAM_CODEC).build());

    /** Sprays left in a Quick Ox, and how many it held when filled. */
    public static final DataComponentType<io.github.soryyyn.sticky.copper.QuickOxUses> QUICK_OX_USES = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("quick_ox_uses"),
        DataComponentType.<io.github.soryyyn.sticky.copper.QuickOxUses>builder()
            .persistent(io.github.soryyyn.sticky.copper.QuickOxUses.CODEC)
            .networkSynchronized(io.github.soryyyn.sticky.copper.QuickOxUses.STREAM_CODEC).build());

    /** The Linked Controller buttons recorded on a Wax Cylinder. */
    public static final DataComponentType<io.github.soryyyn.sticky.wax.WaxRecording> WAX_RECORDING = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("wax_recording"),
        DataComponentType.<io.github.soryyyn.sticky.wax.WaxRecording>builder()
            .persistent(io.github.soryyyn.sticky.wax.WaxRecording.CODEC)
            .networkSynchronized(io.github.soryyyn.sticky.wax.WaxRecording.STREAM_CODEC).build());

    private StickyDataComponents() {
    }

    public static void register() {
    }
}
