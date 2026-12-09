package io.github.soryyyn.sticky.heat;

import net.minecraft.util.StringRepresentable;

/** What a Heat Pipe has on one side, drawn as Create's fluid pipe draws it. */
public enum HeatPipeSide implements StringRepresentable {
    /** Closed. */
    NONE("none"),
    /** Joined to another pipe. */
    PIPE("pipe"),
    /** Open with a rim: into a Magma Burner, or an open end. */
    RIM("rim"),
    /** Its top under a basin or boiler it heats, with a rim. */
    TARGET("target");

    private final String name;

    HeatPipeSide(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
