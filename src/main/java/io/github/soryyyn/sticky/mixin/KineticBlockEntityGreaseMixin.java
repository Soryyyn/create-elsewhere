package io.github.soryyyn.sticky.mixin;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.grease.Grease;
import io.github.soryyyn.sticky.grease.GreasedMachine;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every Create machine can hold honey grease: kept with the block, sent to the client, worn by turning. Hooked at the
 * head: Create's read and tick return early on some paths (tick always on the client).
 */
@Mixin(KineticBlockEntity.class)
public abstract class KineticBlockEntityGreaseMixin implements GreasedMachine {
    @Unique
    private static final String GREASE_KEY = "create_sticky:grease";
    @Unique
    private float create_sticky$grease;

    @Override
    public float create_sticky$grease() {
        return create_sticky$grease;
    }

    @Override
    public void create_sticky$setGrease(float turns) {
        create_sticky$grease = turns;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void create_sticky$wearGrease(CallbackInfo ci) {
        Grease.tick((KineticBlockEntity) (Object) this);
    }

    @Inject(method = "write", at = @At("HEAD"))
    private void create_sticky$writeGrease(ValueOutput output, boolean clientPacket, CallbackInfo ci) {
        if (create_sticky$grease > 0)
            output.putFloat(GREASE_KEY, create_sticky$grease);
    }

    @Inject(method = "read", at = @At("HEAD"))
    private void create_sticky$readGrease(ValueInput input, boolean clientPacket, CallbackInfo ci) {
        create_sticky$grease = input.getFloatOr(GREASE_KEY, 0);
    }
}
