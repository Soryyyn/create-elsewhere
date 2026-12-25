package io.github.soryyyn.elsewhere.client.depths.pressure.bottle;

import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.Gusts;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumCouplerBlockEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The arm of a Vacuum Coupler: it drops onto the valve of a bottle, and lets go with a gust. */
public class CouplerArm extends AnimationBehaviour<VacuumCouplerBlockEntity> {
    private static final int JETS = 3;
    private float down, before;

    public CouplerArm(VacuumCouplerBlockEntity coupler) {
        super(coupler);
    }

    /** From 0, up in the block, to 1, on the bottle. */
    float down(float partialTick) {
        float at = Mth.lerp(partialTick, before, down);
        return blockEntity.grips() ? at * at : Mth.smoothstep(at);
    }

    @Override
    public void tickAnimation() {
        before = down;
        Level level = getLevel();
        if (level == null)
            return;
        if (!blockEntity.grips() && down == 1)
            Gusts.ring(level, Vec3.atBottomCenterOf(getPos()).add(0, -CouplerRenderer.TRAVELS / 16, 0), 0.15, JETS, 0.15);
        down = Mth.clamp(down + (blockEntity.grips() ? 1F : -1F) / VacuumCouplerBlockEntity.FALLS, 0, 1);
    }
}
