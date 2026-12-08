package io.github.soryyyn.sticky.client.belt;

import com.zurrtum.create.client.content.kinetics.belt.BeltRenderer;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/** Added to Create's belt render state: how a sticky belt's items are drawn. */
public interface StickyBeltRenderState {
    /** The way an upright sticky belt runs from its start, or null when Create draws the items on top. */
    @Nullable
    Direction create_sticky$forward();

    /** The face of an upright belt its top items ride. */
    Direction create_sticky$face();

    void create_sticky$setVertical(@Nullable Direction forward, Direction face);

    /** The items stuck under a sticky belt, or null. */
    BeltRenderer.BeltItemState @Nullable [] create_sticky$under();

    void create_sticky$setUnder(BeltRenderer.BeltItemState @Nullable [] under);
}
