package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.content.contraptions.ControlledContraptionEntity;
import com.zurrtum.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.zurrtum.create.content.kinetics.base.GeneratingKineticBlockEntity;
import io.github.soryyyn.sticky.bumper.Bouncing;
import io.github.soryyyn.sticky.bumper.SlimeBumpers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mechanical Bearings bounce off Slime Bumpers: when a block of the contraption swings into a bumper's pad the bearing
 * swings it back, like a windshield wiper between two bumpers facing each other. Turning the shaft another way, or the
 * contraption stopping, ends the bouncing.
 */
@Mixin(MechanicalBearingBlockEntity.class)
public abstract class MechanicalBearingBounceMixin extends GeneratingKineticBlockEntity implements Bouncing {
    @Unique
    private static final String BOUNCE_KEY = "create_sticky:bounce";
    @Unique
    private int create_sticky$bounce;

    @Shadow
    protected @Nullable ControlledContraptionEntity movedContraption;
    @Shadow
    protected float angle;
    @Shadow
    protected boolean running;
    @Shadow
    private float prevAngle;

    private MechanicalBearingBounceMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int create_sticky$bounce() {
        return create_sticky$bounce;
    }

    @Override
    public void create_sticky$setBounce(int bounce) {
        create_sticky$bounce = bounce;
    }

    @Inject(method = "onSpeedChanged", at = @At("HEAD"))
    private void create_sticky$stopBouncingOnNewSpeed(float previousSpeed, CallbackInfo ci) {
        create_sticky$bounce = NONE;
    }

    @Inject(method = "getAngularSpeed", at = @At("RETURN"), cancellable = true)
    private void create_sticky$goBack(CallbackInfoReturnable<Float> cir) {
        if (create_sticky$bounce == BACK)
            cir.setReturnValue(-cir.getReturnValueF());
    }

    /** Swung into a bumper this tick: it stays where it was and swings back from there. */
    @Inject(method = "tick", at = @At(value = "INVOKE", target =
        "Lcom/zurrtum/create/content/contraptions/bearing/MechanicalBearingBlockEntity;applyRotation()V"))
    private void create_sticky$bounce(CallbackInfo ci) {
        if (!running) {
            create_sticky$bounce = NONE;
            return;
        }
        if (level == null || level.isClientSide() || movedContraption == null || angle == prevAngle)
            return;
        BlockPos bumper = SlimeBumpers.swept(movedContraption,
            getBlockState().getValue(BlockStateProperties.FACING).getAxis(), prevAngle, angle);
        if (bumper == null)
            return;
        angle = prevAngle;
        create_sticky$bounce = Bouncing.off(create_sticky$bounce);
        SlimeBumpers.bounce(level, bumper);
        sendData();
    }

    @Inject(method = "write", at = @At("HEAD"))
    private void create_sticky$writeBounce(ValueOutput output, boolean clientPacket, CallbackInfo ci) {
        if (create_sticky$bounce != NONE)
            output.putInt(BOUNCE_KEY, create_sticky$bounce);
    }

    @Inject(method = "read", at = @At("HEAD"))
    private void create_sticky$readBounce(ValueInput input, boolean clientPacket, CallbackInfo ci) {
        create_sticky$bounce = input.getIntOr(BOUNCE_KEY, NONE);
    }
}
