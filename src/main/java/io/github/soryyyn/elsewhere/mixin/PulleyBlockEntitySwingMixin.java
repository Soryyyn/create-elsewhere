package io.github.soryyyn.elsewhere.mixin;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import com.zurrtum.create.content.contraptions.piston.LinearActuatorBlockEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyContraption;
import io.github.soryyyn.elsewhere.depths.Swing;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What hangs on a Rope Pulley swings under the End ({@link Swing}). Create moves it straight down, so it hangs straight while Create does. */
@Mixin(PulleyBlockEntity.class)
public abstract class PulleyBlockEntitySwingMixin extends LinearActuatorBlockEntity {
    @Unique private Vec3 create_elsewhere$off = Vec3.ZERO;

    private PulleyBlockEntitySwingMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void create_elsewhere$hangStraight(CallbackInfo ci) {
        if (create_elsewhere$off != Vec3.ZERO && movedContraption != null && movedContraption.getContraption() instanceof PulleyContraption contraption)
            movedContraption.setPos(contraption.anchor.getX(), movedContraption.getY(), contraption.anchor.getZ());
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void create_elsewhere$swing(CallbackInfo ci) {
        Vec3 before = create_elsewhere$off;
        create_elsewhere$off = Vec3.ZERO;
        AbstractContraptionEntity hangs = movedContraption;
        if (hangs == null || !hangs.isAlive() || (Object) this instanceof ElevatorPulleyBlockEntity)
            return;
        Vec3 off = Swing.of(level, offset, hangs.position());
        if (off == Vec3.ZERO && before == Vec3.ZERO)
            return;
        create_elsewhere$off = off;
        hangs.setPos(hangs.getX() + off.x, hangs.getY(), hangs.getZ() + off.z);
        // who stands on it is carried along by its motion
        hangs.setContraptionMotion(new Vec3(off.x - before.x, hangs.getDeltaMovement().y, off.z - before.z));
    }
}
