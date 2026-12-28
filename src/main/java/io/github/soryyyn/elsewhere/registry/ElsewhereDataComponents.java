package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ElsewhereDataComponents {
    /** The mob samples in a Sampling Syringe. */
    public static final DataComponentType<io.github.soryyyn.elsewhere.unstablematter.CloneSamples> CLONE_SAMPLES = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("clone_samples"),
        DataComponentType.<io.github.soryyyn.elsewhere.unstablematter.CloneSamples>builder()
            .persistent(io.github.soryyyn.elsewhere.unstablematter.CloneSamples.CODEC)
            .networkSynchronized(io.github.soryyyn.elsewhere.unstablematter.CloneSamples.STREAM_CODEC).build());

    /** The mob a Cloning Chamber grows, kept on its item when it is broken. */
    public static final DataComponentType<net.minecraft.world.entity.EntityType<?>> CLONED_MOB = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("cloned_mob"),
        DataComponentType.<net.minecraft.world.entity.EntityType<?>>builder()
            .persistent(net.minecraft.world.entity.EntityType.CODEC)
            .networkSynchronized(net.minecraft.world.entity.EntityType.STREAM_CODEC).build());

    private ElsewhereDataComponents() {
    }

    /** The vacuum a holder holds, kept on its item when it is mined. */
    public static final DataComponentType<Held.Stored> STORED_VACUUM = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("stored_vacuum"),
        DataComponentType.<Held.Stored>builder().persistent(Held.Stored.CODEC).networkSynchronized(Held.Stored.STREAM_CODEC).build());
    /** How items from before 0.27 kept it: a Void Lung, any other holder, and how much came from sources of which strength. Only read. */
    public static final DataComponentType<Float> LUNG_PRESSURE = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("lung_pressure"),
        DataComponentType.<Float>builder().persistent(com.mojang.serialization.Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT).build());
    public static final DataComponentType<Float> STORED_PRESSURE = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("stored_pressure"),
        DataComponentType.<Float>builder().persistent(com.mojang.serialization.Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT).build());
    public static final DataComponentType<List<Held.Part>> PRESSURE_FROM = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("pressure_from"),
        DataComponentType.<List<Held.Part>>builder().persistent(Held.Part.CODEC.listOf())
            .networkSynchronized(Held.Part.STREAM_CODEC.apply(ByteBufCodecs.list())).build());
    /** How strained a mined Void Lung is. */
    public static final DataComponentType<Float> LUNG_STRAIN = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("lung_strain"),
        DataComponentType.<Float>builder().persistent(com.mojang.serialization.Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT).build());
    /** On a mined Void Lung that still holds what it got at the bottom of the void. */
    public static final DataComponentType<Boolean> LUNG_FROM_BOTTOM = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("lung_from_bottom"),
        DataComponentType.<Boolean>builder().persistent(com.mojang.serialization.Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    public static void register() {
    }
}
