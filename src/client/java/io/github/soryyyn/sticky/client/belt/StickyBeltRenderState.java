package io.github.soryyyn.sticky.client.belt;

import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/** Added to Create's belt render state: set for a vertical sticky belt, whose items we draw ourselves. */
public interface StickyBeltRenderState {
    /** The way the belt runs from its start, or null when Create draws the items. */
    @Nullable
    Direction create_sticky$forward();

    Direction create_sticky$face();

    void create_sticky$setVertical(@Nullable Direction forward, Direction face);
}
