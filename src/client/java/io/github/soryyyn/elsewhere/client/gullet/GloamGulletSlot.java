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
 * Where a Gloam Gullet's front shows an item it is linked by, over its plate in
 * {@code models/block/gloam_gullet/slots.json}.
 */
public class GloamGulletSlot extends ValueBoxTransform.Dual {
    private static final double UP = 6, FRONT = 16.25;


    public GloamGulletSlot(boolean first) {
        super(first);
    }

    @Override
    public Vec3 getLocalOffset(BlockState state) {
        return rotateHorizontally(state, VecHelper.voxelSpace(isFirst() ? 5.5 : 10.5, UP, FRONT));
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
