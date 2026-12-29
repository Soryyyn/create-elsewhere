package io.github.soryyyn.elsewhere.depths.pressure.station;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What a train at an Unstable Station waits for before it can go. */
public enum Wait implements StringRepresentable {
    NONE, VACUUM, MATTER,
    /** No other Unstable Station has that name. */
    NAME,
    /** The track there is too short for the train, or another train is on it. */
    ROOM;

    public static final Codec<Wait> CODEC = StringRepresentable.fromEnum(Wait::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
