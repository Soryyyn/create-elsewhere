package io.github.soryyyn.sticky.hive;

import com.mojang.serialization.Codec;
import io.github.soryyyn.sticky.registry.StickyItems;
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
 * What an Apiary can be fitted with, one of each, each in its own slot: wings for the Nether and for the End, and
 * antennae to find players. Shown on the hive's model. A set of upgrades is kept as a bit mask ({@link #bit()}).
 */
public enum HiveUpgrade implements StringRepresentable {
    /** Flights into, out of or within the Nether. */
    FIRE_WINGS("fire_wings"),
    /** Flights into, out of or within the End. */
    GRAVITY_WINGS("gravity_wings"),
    /** Flights to a player (an {@code @Name} address). */
    ANTENNAE("antennae");

    public static final Codec<HiveUpgrade> CODEC = StringRepresentable.fromEnum(HiveUpgrade::values);
    public static final StreamCodec<ByteBuf, HiveUpgrade> STREAM_CODEC =
        ByteBufCodecs.idMapper(i -> values()[i], HiveUpgrade::ordinal);

    private final String name;

    HiveUpgrade(String name) {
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
            case FIRE_WINGS -> StickyItems.FIRE_RESISTANT_WINGS;
            case GRAVITY_WINGS -> StickyItems.LOW_GRAVITY_WINGS;
            case ANTENNAE -> StickyItems.HOMING_ANTENNAE;
        };
    }

    /** The block state property that shows it on the Apiary. */
    public BooleanProperty property() {
        return switch (this) {
            case FIRE_WINGS -> ApiaryBlock.FIRE_WINGS;
            case GRAVITY_WINGS -> ApiaryBlock.GRAVITY_WINGS;
            case ANTENNAE -> ApiaryBlock.ANTENNAE;
        };
    }

    public Component displayName() {
        return Component.translatable(item().getDescriptionId());
    }

    /** The upgrade {@code stack} is, if any. */
    public static @Nullable HiveUpgrade of(ItemStack stack) {
        for (HiveUpgrade upgrade : values())
            if (stack.is(upgrade.item()))
                return upgrade;
        return null;
    }

    /** The first upgrade in {@code needs} that {@code has} lacks, if any. */
    public static @Nullable HiveUpgrade missing(int needs, int has) {
        for (HiveUpgrade upgrade : values())
            if (upgrade.in(needs) && !upgrade.in(has))
                return upgrade;
        return null;
    }
}
