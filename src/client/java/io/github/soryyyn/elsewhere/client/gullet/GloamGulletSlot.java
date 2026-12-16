package io.github.soryyyn.elsewhere.client.gullet;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.catnip.math.AngleHelper;
import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.ValueBoxTransform;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlock;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A slot on a Gloam Gullet's front, over its plate in {@code models/block/gloam_gullet/slots.json}: from the left the two
 * frequency slots, then the mode.
 */
public class GloamGulletSlot extends ValueBoxTransform.Dual {
    private static final double UP = 6, FRONT = 16.25;
    private final double across;

    private GloamGulletSlot(boolean first, double across) {
        super(first);
        this.across = across;
    }

    public static GloamGulletSlot frequency(boolean first) {
        return new GloamGulletSlot(first, first ? 3.25 : 8);
    }

    public static GloamGulletSlot mode() {
        return new GloamGulletSlot(false, 12.75);
    }

    @Override
    public Vec3 getLocalOffset(BlockState state) {
        return rotateHorizontally(state, VecHelper.voxelSpace(across, UP, FRONT));
    }

    @Override
    public void rotate(BlockState state, PoseStack ms) {
        ms.rotate(Axis.YP, (AngleHelper.horizontalAngle(state.getValue(GloamGulletBlock.FACING)) + 180) * Mth.DEG_TO_RAD);
    }

    @Override
    public float getScale() {
        return 0.4975f;
    }
}
