package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.flywheel.lib.transform.Affine;
import com.zurrtum.create.client.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * What moves on a machine, the rest is in its block model. Flywheel draws it in the world ({@link MovingPartsVisual}), and
 * {@link MovingPartsRenderer} where there is no Flywheel: in Ponder, and on graphics it does not support.
 */
public interface MovingParts<T extends BlockEntity> {
    /** Puts every part that shows now where it stands. With Flywheel this runs off the render thread. */
    void place(T machine, float partialTick, Stage stage);

    /** Whether parts reach out of the block, so that they can be in view while it is not. */
    default boolean leaveBlock() {
        return false;
    }

    static <T extends BlockEntity> void register(BlockEntityType<T> type, MovingParts<? super T> parts) {
        BlockEntityRendererRegistry.register(type, context -> new MovingPartsRenderer<>(parts));
        SimpleBlockEntityVisualizer.builder(type).factory((context, machine, partialTick) -> new MovingPartsVisual<>(context, machine, partialTick, parts))
            .skipVanillaRender(machine -> true).apply();
    }

    /** Turns a part that is modelled looking up to look that way. */
    static Affine<?> face(Affine<?> part, Direction facing) {
        if (facing == Direction.DOWN)
            return part.rotateXCentered(Mth.PI);
        return facing == Direction.UP ? part : part.rotateYCentered(north(facing)).rotateXCentered(-Mth.HALF_PI);
    }

    /** Whose light a part gets that hangs in the block at {@code there}: the machine's if that is solid, since there is none in it. */
    static BlockPos lit(BlockGetter level, BlockPos machine, BlockPos there) {
        return level.getBlockState(there).isSolidRender() ? machine : there;
    }

    /** How far round from the north that side is. */
    static float north(Direction side) {
        return Mth.DEG_TO_RAD * (180 - side.toYRot());
    }

    interface Stage {
        /** The next part, still as it is modelled, in the light of the block that far from the machine. */
        Affine<?> part(PartialModel model, int x, int y, int z);

        default Affine<?> part(PartialModel model) {
            return part(model, 0, 0, 0);
        }

        default Affine<?> part(PartialModel model, Direction lit) {
            return part(model, lit.getStepX(), lit.getStepY(), lit.getStepZ());
        }
    }
}
