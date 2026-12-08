package io.github.soryyyn.sticky.mixin.belt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import io.github.soryyyn.sticky.belt.StickyBelt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The honey coat of a Sticky Belt, kept on each segment. A sticky belt standing straight up carries items: they move up
 * or down it (Create's belts only carry items flat or at 45 degrees), and it takes them in from any side but the one
 * they'd come against the flow from. A sticky belt can't be dyed.
 */
@Mixin(BeltBlockEntity.class)
public abstract class BeltBlockEntityStickyMixin implements StickyBelt {
    @Unique
    private static final String STICKY_KEY = "create_sticky:sticky";
    @Unique
    private boolean create_sticky$sticky;

    @Override
    public boolean create_sticky$sticky() {
        return create_sticky$sticky;
    }

    @Override
    public void create_sticky$setSticky(boolean sticky) {
        create_sticky$sticky = sticky;
    }

    @Unique
    private BeltBlockEntity create_sticky$self() {
        return (BeltBlockEntity) (Object) this;
    }

    @Inject(method = "write", at = @At("HEAD"))
    private void create_sticky$writeSticky(ValueOutput output, boolean clientPacket, CallbackInfo ci) {
        if (create_sticky$sticky)
            output.putBoolean(STICKY_KEY, true);
    }

    @Inject(method = "read", at = @At("HEAD"))
    private void create_sticky$readSticky(ValueInput input, boolean clientPacket, CallbackInfo ci) {
        boolean before = create_sticky$sticky;
        create_sticky$sticky = input.getBooleanOr(STICKY_KEY, false);
        BeltBlockEntity self = create_sticky$self();
        if (before != create_sticky$sticky && self.getLevel() != null && self.getLevel().isClientSide())
            StickyBelt.clientChanged(self);
    }

    @Inject(method = "applyColor", at = @At("HEAD"), cancellable = true)
    private void create_sticky$noDye(@Nullable DyeColor color, CallbackInfoReturnable<Boolean> cir) {
        if (create_sticky$sticky)
            cir.setReturnValue(false);
    }

    @Inject(method = "getMovementFacing", at = @At("HEAD"), cancellable = true)
    private void create_sticky$verticalFacing(CallbackInfoReturnable<Direction> cir) {
        BeltBlockEntity self = create_sticky$self();
        if (!StickyBelt.isStickyVertical(self))
            return;
        Direction forward = StickyBelt.forward(self.getBlockState());
        cir.setReturnValue(self.getDirectionAwareBeltMovementSpeed() > 0 ? forward : forward.getOpposite());
    }

    @Inject(method = "getMovementDirection(ZZ)Lnet/minecraft/core/Vec3i;", at = @At("HEAD"), cancellable = true)
    private void create_sticky$verticalDirection(boolean firstHalf, boolean ignoreHalves, CallbackInfoReturnable<Vec3i> cir) {
        BeltBlockEntity self = create_sticky$self();
        if (StickyBelt.isStickyVertical(self))
            cir.setReturnValue(self.getSpeed() == 0 ? BlockPos.ZERO : self.getMovementFacing().getUnitVec3i());
    }

    @Inject(method = "canInsertFrom", at = @At("HEAD"), cancellable = true)
    private void create_sticky$verticalInsert(Direction side, CallbackInfoReturnable<Boolean> cir) {
        BeltBlockEntity self = create_sticky$self();
        if (StickyBelt.isStickyVertical(self))
            cir.setReturnValue(self.getSpeed() != 0 && self.getMovementFacing() != side.getOpposite());
    }

    @WrapOperation(method = "tryInsertingFromSide", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/BeltBlock;canTransportObjects(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean create_sticky$verticalTakesItems(BlockState state, Operation<Boolean> original) {
        return original.call(state) || StickyBelt.isStickyVertical(create_sticky$self());
    }
}
