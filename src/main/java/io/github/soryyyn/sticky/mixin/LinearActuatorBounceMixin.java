package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import com.zurrtum.create.content.contraptions.piston.LinearActuatorBlockEntity;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.bumper.Bouncing;
import io.github.soryyyn.sticky.bumper.SlimeBumpers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mechanical Pistons and Rope Pulleys bounce off Slime Bumpers: running into a bumper's pad drives the contraption
 * back instead of stopping it, and coming back it turns again at the end of its run. Turning the shaft another way, or
 * the contraption stopping, ends the bouncing. Elevators never bounce.
 */
@Mixin(LinearActuatorBlockEntity.class)
public abstract class LinearActuatorBounceMixin extends KineticBlockEntity implements Bouncing {
    @Unique
    private static final String BOUNCE_KEY = "create_sticky:bounce";
    @Unique
    private int create_sticky$bounce;
    /** Set when the collision this tick was with a bumper's pad. */
    @Unique
    private boolean create_sticky$hitBumper;

    @Shadow
    public boolean running;
    @Shadow
    public @Nullable AbstractContraptionEntity movedContraption;
    @Shadow
    protected boolean forceMove;
    @Shadow
    public float offset;

    @Shadow
    protected abstract int getExtensionRange();

    private LinearActuatorBounceMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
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

    @Inject(method = "tick", at = @At("HEAD"))
    private void create_sticky$stopBouncing(CallbackInfo ci) {
        if (!running)
            create_sticky$bounce = NONE;
    }

    @Inject(method = "onSpeedChanged", at = @At("HEAD"))
    private void create_sticky$stopBouncingOnNewSpeed(float previousSpeed, CallbackInfo ci) {
        create_sticky$bounce = NONE;
    }

    /** Bounced back, it goes the other way: the speed before Create's clamping and syncing. */
    @ModifyArg(method = "getMovementSpeed", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/util/Mth;clamp(FFF)F", ordinal = 0), index = 0)
    private float create_sticky$goBack(float speed) {
        return create_sticky$bounce == BACK ? -speed : speed;
    }

    @Inject(method = "moveAndCollideContraption", at = @At("RETURN"))
    private void create_sticky$findBumper(CallbackInfoReturnable<Boolean> cir) {
        create_sticky$hitBumper = cir.getReturnValueZ() && level != null && !level.isClientSide()
            && movedContraption != null && !((Object) this instanceof ElevatorPulleyBlockEntity)
            && create_sticky$bounceOff(SlimeBumpers.ahead(movedContraption));
    }

    @Unique
    private boolean create_sticky$bounceOff(@Nullable BlockPos bumper) {
        if (bumper == null)
            return false;
        SlimeBumpers.bounce(level, bumper);
        return true;
    }

    /**
     * Ran into a bumper: back it goes, instead of stopping there. Coming back to the end of its run it may run into
     * its own machine (a pulley's contraption into the pulley): it turns there too.
     */
    @Inject(method = "collided", at = @At("HEAD"), cancellable = true)
    private void create_sticky$bounce(CallbackInfo ci) {
        boolean home = create_sticky$bounce == BACK && getSpeed() != 0 && (offset <= 0 || offset >= getExtensionRange());
        if (!create_sticky$hitBumper && !home)
            return;
        create_sticky$bounce = create_sticky$hitBumper ? Bouncing.off(create_sticky$bounce) : ONWARD;
        create_sticky$hitBumper = false;
        forceMove = true;
        sendData();
        ci.cancel();
    }

    /** Back at the end of its run after bouncing: off it goes again, instead of stopping there. */
    @Inject(method = "tick", at = @At(value = "INVOKE", target =
        "Lcom/zurrtum/create/content/contraptions/piston/LinearActuatorBlockEntity;tryDisassemble()V", ordinal = 1),
        cancellable = true)
    private void create_sticky$turnAtEnd(CallbackInfo ci) {
        if (create_sticky$bounce != BACK || getSpeed() == 0 || movedContraption == null)
            return;
        create_sticky$bounce = ONWARD;
        forceMove = true;
        sendData();
        ci.cancel();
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
