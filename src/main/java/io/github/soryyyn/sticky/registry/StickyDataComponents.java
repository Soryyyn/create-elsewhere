package io.github.soryyyn.sticky.registry;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.buzzer.LinkedPort;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class StickyDataComponents {
    /** The ports a Buzzer is linked to. */
    public static final DataComponentType<List<LinkedPort>> LINKED_PORTS = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("linked_ports"),
        DataComponentType.<List<LinkedPort>>builder().persistent(LinkedPort.CODEC.listOf())
            .networkSynchronized(LinkedPort.STREAM_CODEC.apply(ByteBufCodecs.list())).build());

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

    /** The Linked Controller buttons recorded on a Wax Cylinder. */
    public static final DataComponentType<io.github.soryyyn.sticky.wax.WaxRecording> WAX_RECORDING = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("wax_recording"),
        DataComponentType.<io.github.soryyyn.sticky.wax.WaxRecording>builder()
            .persistent(io.github.soryyyn.sticky.wax.WaxRecording.CODEC)
            .networkSynchronized(io.github.soryyyn.sticky.wax.WaxRecording.STREAM_CODEC).build());

    /** The fluid in a Gel Cube. */
    public static final DataComponentType<io.github.soryyyn.sticky.gel.GelContents> GEL_CONTENTS = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateSticky.asResource("gel_contents"),
        DataComponentType.<io.github.soryyyn.sticky.gel.GelContents>builder()
            .persistent(io.github.soryyyn.sticky.gel.GelContents.CODEC)
            .networkSynchronized(io.github.soryyyn.sticky.gel.GelContents.STREAM_CODEC).build());

    private StickyDataComponents() {
    }

    public static void register() {
    }
}
