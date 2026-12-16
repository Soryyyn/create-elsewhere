package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GulletChannel;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ElsewhereDataComponents {
    /** The frequency of a Gloam Tether. */
    public static final DataComponentType<GulletChannel> GULLET_CHANNEL = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("gullet_channel"),
        DataComponentType.<GulletChannel>builder().persistent(GulletChannel.CODEC)
            .networkSynchronized(GulletChannel.STREAM_CODEC).build());

    /** The mob samples in a Gloam Syringe. */
    public static final DataComponentType<io.github.soryyyn.elsewhere.gloam.CloneSamples> CLONE_SAMPLES = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("clone_samples"),
        DataComponentType.<io.github.soryyyn.elsewhere.gloam.CloneSamples>builder()
            .persistent(io.github.soryyyn.elsewhere.gloam.CloneSamples.CODEC)
            .networkSynchronized(io.github.soryyyn.elsewhere.gloam.CloneSamples.STREAM_CODEC).build());

    /** The mob a Cloning Chamber grows, kept on its item when it is broken. */
    public static final DataComponentType<net.minecraft.world.entity.EntityType<?>> CLONED_MOB = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("cloned_mob"),
        DataComponentType.<net.minecraft.world.entity.EntityType<?>>builder()
            .persistent(net.minecraft.world.entity.EntityType.CODEC)
            .networkSynchronized(net.minecraft.world.entity.EntityType.STREAM_CODEC).build());

    /** The fluid in a Gel Cube. */
    public static final DataComponentType<io.github.soryyyn.elsewhere.gel.GelContents> GEL_CONTENTS = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("gel_contents"),
        DataComponentType.<io.github.soryyyn.elsewhere.gel.GelContents>builder()
            .persistent(io.github.soryyyn.elsewhere.gel.GelContents.CODEC)
            .networkSynchronized(io.github.soryyyn.elsewhere.gel.GelContents.STREAM_CODEC).build());

    private ElsewhereDataComponents() {
    }

    public static void register() {
    }
}
