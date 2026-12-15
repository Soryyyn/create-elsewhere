package io.github.soryyyn.elsewhere.client.rift;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.catnip.math.AngleHelper;
import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.ValueBoxTransform;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlock;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A slot on a Gloam Rift's front, over its plate in {@code models/block/gloam_rift/slots.json}: from the left the two
 * frequency slots, then the mode.
 */
public class GloamRiftSlot extends ValueBoxTransform.Dual {
    private static final double UP = 6, FRONT = 16.25;
    private final double across;

    private GloamRiftSlot(boolean first, double across) {
        super(first);
        this.across = across;
    }

    public static GloamRiftSlot frequency(boolean first) {
        return new GloamRiftSlot(first, first ? 3.25 : 8);
    }

    public static GloamRiftSlot mode() {
        return new GloamRiftSlot(false, 12.75);
    }

    @Override
    public Vec3 getLocalOffset(BlockState state) {
        return rotateHorizontally(state, VecHelper.voxelSpace(across, UP, FRONT));
    }

    @Override
    public void rotate(BlockState state, PoseStack ms) {
        ms.rotate(Axis.YP, (AngleHelper.horizontalAngle(state.getValue(GloamRiftBlock.FACING)) + 180) * Mth.DEG_TO_RAD);
    }

    @Override
    public float getScale() {
        return 0.4975f;
    }
}
