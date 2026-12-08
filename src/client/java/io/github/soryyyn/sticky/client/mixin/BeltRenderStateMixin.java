package io.github.soryyyn.sticky.client.mixin;

import com.zurrtum.create.client.content.kinetics.belt.BeltRenderer;
import io.github.soryyyn.sticky.client.belt.StickyBeltRenderState;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BeltRenderer.BeltRenderState.class)
public abstract class BeltRenderStateMixin implements StickyBeltRenderState {
    @Unique
    @Nullable
    private Direction create_sticky$forward;
    @Unique
    private Direction create_sticky$face = Direction.NORTH;
    @Unique
    private BeltRenderer.BeltItemState @Nullable [] create_sticky$under;

    @Override
    public @Nullable Direction create_sticky$forward() {
        return create_sticky$forward;
    }

    @Override
    public Direction create_sticky$face() {
        return create_sticky$face;
    }

    @Override
    public void create_sticky$setVertical(@Nullable Direction forward, Direction face) {
        create_sticky$forward = forward;
        create_sticky$face = face;
    }

    @Override
    public BeltRenderer.BeltItemState @Nullable [] create_sticky$under() {
        return create_sticky$under;
    }

    @Override
    public void create_sticky$setUnder(BeltRenderer.BeltItemState @Nullable [] under) {
        create_sticky$under = under;
    }
}
