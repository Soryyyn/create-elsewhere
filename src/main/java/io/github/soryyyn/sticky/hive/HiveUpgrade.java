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
 * The hive frames an Apiary can be fitted with, one of each, each in its own frame slot: the Blaze Frame for the
 * Nether, the Chorus Frame for the End and the Compass Frame to find players. Shown on the hive's model. A set of
 * them is kept as a bit mask ({@link #bit()}).
 */
public enum HiveUpgrade implements StringRepresentable {
    /** Flights into, out of or within the Nether. */
    BLAZE_FRAME("blaze_frame"),
    /** Flights into, out of or within the End. */
    CHORUS_FRAME("chorus_frame"),
    /** Flights to a player (an {@code @Name} address). */
    COMPASS_FRAME("compass_frame");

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
            case BLAZE_FRAME -> StickyItems.BLAZE_FRAME;
            case CHORUS_FRAME -> StickyItems.CHORUS_FRAME;
            case COMPASS_FRAME -> StickyItems.COMPASS_FRAME;
        };
    }

    /** The block state property that shows it on the Apiary. */
    public BooleanProperty property() {
        return switch (this) {
            case BLAZE_FRAME -> ApiaryBlock.BLAZE_FRAME;
            case CHORUS_FRAME -> ApiaryBlock.CHORUS_FRAME;
            case COMPASS_FRAME -> ApiaryBlock.COMPASS_FRAME;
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
