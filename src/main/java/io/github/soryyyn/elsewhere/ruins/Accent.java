package io.github.soryyyn.elsewhere.ruins;

import net.minecraft.util.StringRepresentable;

/** The colour of the light in a big ruin's stone, and of the lines in the ground that lead to it. */
public enum Accent implements StringRepresentable {
    CYAN("cyan", 0x46E2F5),
    RED("red", 0xFF4A6A),
    VIOLET("violet", 0xA06BFF),
    LIME("lime", 0x9BE04A);

    private final String name;
    public final int colour;

    Accent(String name, int colour) {
        this.name = name;
        this.colour = colour;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
