package io.github.soryyyn.sticky.client.magma;

import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Where a Magma Burner's settings sit, on each of its four sides: the filter up high, the mode below it. */
public final class MagmaBurnerSlots {
    private MagmaBurnerSlots() {
    }

    /** The filter slot, like a funnel's: only what matches goes in. */
    public static ValueBoxTransform filter() {
        return new Side(11);
    }

    /** Heat or disperse, scrolled with a wrench like a brass tunnel's mode. */
    public static ValueBoxTransform mode() {
        return new Side(4.5f);
    }

    private static final class Side extends ValueBoxTransform.Sided {
        private final float height;

        Side(float height) {
            this.height = height;
        }

        @Override
        protected Vec3 getSouthLocation() {
            return VecHelper.voxelSpace(8, height, 15.5f);
        }

        @Override
        protected boolean isSideActive(BlockState state, Direction direction) {
            return direction.getAxis().isHorizontal();
        }
    }
}
