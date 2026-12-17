package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GulletChannel;
import io.github.soryyyn.elsewhere.siphon.SiphonSettings;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ElsewhereDataComponents {
    /** A Gloam Tether's links, as they are on its page: some may be empty. */
    public static final DataComponentType<List<GulletChannel>> TETHER_LINKS = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("tether_links"),
        DataComponentType.<List<GulletChannel>>builder().persistent(GulletChannel.CODEC.listOf())
            .networkSynchronized(GulletChannel.STREAM_CODEC.apply(ByteBufCodecs.list())).build());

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

    /** What another Gloam Siphon is set to, for the next one that is placed. */
    public static final DataComponentType<SiphonSettings> SIPHON_SETTINGS = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, CreateElsewhere.asResource("siphon_settings"),
        DataComponentType.<SiphonSettings>builder().persistent(SiphonSettings.CODEC)
            .networkSynchronized(SiphonSettings.STREAM_CODEC).build());

    private ElsewhereDataComponents() {
    }

    public static void register() {
    }
}
