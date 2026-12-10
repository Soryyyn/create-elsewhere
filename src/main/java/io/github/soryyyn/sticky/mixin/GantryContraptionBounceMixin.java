package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.content.contraptions.gantry.GantryContraptionEntity;
import com.zurrtum.create.content.kinetics.gantry.GantryShaftBlock;
import com.zurrtum.create.content.kinetics.gantry.GantryShaftBlockEntity;
import io.github.soryyyn.sticky.bumper.Bouncing;
import io.github.soryyyn.sticky.bumper.SlimeBumpers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gantry contraptions bounce off Slime Bumpers: running into a bumper's pad sends the carriage back along its shaft,
 * and coming back it turns again at the shaft's end. The contraption stopping ends the bouncing.
 */
@Mixin(GantryContraptionEntity.class)
public abstract class GantryContraptionBounceMixin implements Bouncing {
    @Unique
    private static final String BOUNCE_KEY = "create_sticky:bounce";
    @Unique
    private int create_sticky$bounce;

    @Override
    public int create_sticky$bounce() {
        return create_sticky$bounce;
    }

    @Override
    public void create_sticky$setBounce(int bounce) {
        create_sticky$bounce = bounce;
    }

    /** Bounced back, the pinion drives it the other way. */
    @ModifyVariable(method = "checkPinionShaft", at = @At(value = "STORE", ordinal = 0), ordinal = 0)
    private float create_sticky$goBack(float speed) {
        return create_sticky$bounce == BACK ? -speed : speed;
    }

    /**
     * Whether it goes on past the shaft piece under it. Going back, that is decided for the way it goes; at the end
     * of the shaft it turns round instead of stopping.
     */
    @Redirect(method = "checkPinionShaft", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/gantry/GantryShaftBlockEntity;canAssembleOn()Z"))
    private boolean create_sticky$turnAtEnd(GantryShaftBlockEntity shaft) {
        if (create_sticky$bounce != BACK)
            return shaft.canAssembleOn();
        BlockState state = shaft.getBlockState();
        if (!(state.getBlock() instanceof GantryShaftBlock) || state.getValue(GantryShaftBlock.POWERED))
            return false;
        float back = -shaft.getPinionMovementSpeed();
        boolean goesOn = switch (state.getValue(GantryShaftBlock.PART)) {
            case END -> back < 0;
            case MIDDLE -> back != 0;
            case START -> back > 0;
            default -> false;
        };
        if (!goesOn)
            create_sticky$bounce = ONWARD;
        return true;
    }

    /** Ran into a bumper: back it goes, instead of stopping there. */
    @Inject(method = "tickContraption", at = @At(value = "INVOKE", target =
        "Lcom/zurrtum/create/content/contraptions/ContraptionCollider;collideBlocks(Lcom/zurrtum/create/content/contraptions/AbstractContraptionEntity;)Z"),
        cancellable = true)
    private void create_sticky$bounce(CallbackInfo ci) {
        GantryContraptionEntity self = (GantryContraptionEntity) (Object) this;
        if (self.level().isClientSide() || !self.isAlive())
            return;
        BlockPos bumper = SlimeBumpers.ahead(self);
        if (bumper == null)
            return;
        create_sticky$bounce = Bouncing.off(create_sticky$bounce);
        SlimeBumpers.bounce(self.level(), bumper);
        ci.cancel();
    }

    @Inject(method = "writeAdditional", at = @At("TAIL"))
    private void create_sticky$writeBounce(ValueOutput output, boolean spawnPacket, CallbackInfo ci) {
        if (create_sticky$bounce != NONE)
            output.putInt(BOUNCE_KEY, create_sticky$bounce);
    }

    @Inject(method = "readAdditional", at = @At("TAIL"))
    private void create_sticky$readBounce(ValueInput input, boolean spawnPacket, CallbackInfo ci) {
        create_sticky$bounce = input.getIntOr(BOUNCE_KEY, NONE);
    }
}
