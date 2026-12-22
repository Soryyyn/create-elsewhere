package io.github.soryyyn.elsewhere.client.depths;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyContraption;
import io.github.soryyyn.elsewhere.depths.Swing;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** How a swinging contraption and its ropes are drawn ({@link Swing}). */
public final class SwingView {
    /** How far a rope leans for each block it goes down. */
    public interface Leaning {
        Vec3 create_elsewhere$lean();

        void create_elsewhere$lean(Vec3 lean);
    }

    private SwingView() {
    }

    /** How far what hangs on this pulley is off to the side. */
    public static Vec3 off(BlockEntity pulley, float partialTicks) {
        return pulley instanceof PulleyBlockEntity rope ? off(rope.getAttachedContraption(), partialTicks) : Vec3.ZERO;
    }

    private static Vec3 off(AbstractContraptionEntity hangs, float partialTicks) {
        if (hangs == null || !(hangs.getContraption() instanceof PulleyContraption contraption))
            return Vec3.ZERO;
        return new Vec3(Mth.lerp(partialTicks, hangs.xOld, hangs.getX()) - contraption.anchor.getX(), 0,
            Mth.lerp(partialTicks, hangs.zOld, hangs.getZ()) - contraption.anchor.getZ());
    }

    /** Tips it about the spot where the rope holds it. */
    public static void tip(AbstractContraptionEntity hangs, PoseStack.Pose pose, float partialTicks) {
        Vec3 off = off(hangs, partialTicks);
        if (off.lengthSqr() < 1.0E-6)
            return;
        pose.translate(0.5F, 1, 0.5F);
        pose.rotateDegrees(Axis.ZP, Swing.tip(off.x));
        pose.rotateDegrees(Axis.XP, -Swing.tip(off.z));
        pose.translate(-0.5F, -1, -0.5F);
    }
}
