package io.github.soryyyn.elsewhere.tether;

import org.jspecify.annotations.Nullable;

/** A package address that names a player: {@code @PlayerName}. */
public final class PlayerAddress {
    private static final String PREFIX = "@";

    private PlayerAddress() {
    }

    /** The player's name, or null when {@code address} names none. */
    public static @Nullable String name(@Nullable String address) {
        if (address == null || !address.trim().startsWith(PREFIX))
            return null;
        String name = address.trim().substring(PREFIX.length()).trim();
        return name.isEmpty() ? null : name;
    }

    public static String of(String name) {
        return PREFIX + name;
    }
}
