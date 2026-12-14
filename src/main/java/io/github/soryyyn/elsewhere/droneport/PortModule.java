package io.github.soryyyn.elsewhere.droneport;

import com.mojang.serialization.Codec;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jspecify.annotations.Nullable;

/**
 * The modules a Droneport can be fitted with, one of each, each in its own module slot: the Blaze Module for the
 * Nether, the Chorus Module for the End and the Compass Module to find players. Shown on the port's model. A set of
 * them is kept as a bit mask ({@link #bit()}).
 */
public enum PortModule implements StringRepresentable {
    /** Flights into, out of or within the Nether. */
    BLAZE_MODULE("blaze_module"),
    /** Flights into, out of or within the End. */
    CHORUS_MODULE("chorus_module"),
    /** Flights to a player (an {@code @Name} address). */
    COMPASS_MODULE("compass_module");

    public static final Codec<PortModule> CODEC = StringRepresentable.fromEnum(PortModule::values);
    public static final StreamCodec<ByteBuf, PortModule> STREAM_CODEC =
        ByteBufCodecs.idMapper(i -> values()[i], PortModule::ordinal);

    private final String name;

    PortModule(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public int bit() {
        return 1 << ordinal();
    }

    public boolean in(int mask) {
        return (mask & bit()) != 0;
    }

    public Item item() {
        return switch (this) {
            case BLAZE_MODULE -> ElsewhereItems.BLAZE_MODULE;
            case CHORUS_MODULE -> ElsewhereItems.CHORUS_MODULE;
            case COMPASS_MODULE -> ElsewhereItems.COMPASS_MODULE;
        };
    }

    /** The block state property that shows it on the Droneport. */
    public BooleanProperty property() {
        return switch (this) {
            case BLAZE_MODULE -> DroneportBlock.BLAZE_MODULE;
            case CHORUS_MODULE -> DroneportBlock.CHORUS_MODULE;
            case COMPASS_MODULE -> DroneportBlock.COMPASS_MODULE;
        };
    }

    public Component displayName() {
        return Component.translatable(item().getDescriptionId());
    }

    /** The module {@code stack} is, if any. */
    public static @Nullable PortModule of(ItemStack stack) {
        for (PortModule module : values())
            if (stack.is(module.item()))
                return module;
        return null;
    }

    /** The first module in {@code needs} that {@code has} lacks, if any. */
    public static @Nullable PortModule missing(int needs, int has) {
        for (PortModule module : values())
            if (module.in(needs) && !module.in(has))
                return module;
        return null;
    }
}
