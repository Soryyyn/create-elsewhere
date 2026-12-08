package io.github.soryyyn.sticky.mixin.belt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.transport.BeltInventory;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.belt.StickyUnderside;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The ends of a Sticky Belt's top. Where Create would drop an item off the end (nothing there), it wraps round the
 * pulley and sticks underneath instead, riding back ({@link StickyUnderside}). Going up an upright one, an item goes
 * over the top, as round the pulley, onto the block beside the top on the far side: into it if it takes items (a belt,
 * depot, chute), else it lands on it; with nothing beside the top it wraps down the back. The underside moves along
 * with the top.
 */
@Mixin(BeltInventory.class)
public abstract class BeltInventoryStickyMixin {
    @Shadow
    @Final
    BeltBlockEntity belt;

    @Shadow
    boolean beltMovementPositive;

    @Unique
    private boolean create_sticky$goingUp() {
        return StickyBelt.isStickyVertical(belt) && belt.getMovementFacing() == Direction.UP;
    }

    @Unique
    private boolean create_sticky$solid(BlockGetter level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    /** Room underneath at the end the top runs off. */
    @Unique
    private boolean create_sticky$roomUnder() {
        StickyUnderside underside = StickyBelt.underside(belt);
        return underside != null && underside.hasRoom(beltMovementPositive ? belt.beltLength : 0);
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void create_sticky$tickUnderside(CallbackInfo ci) {
        if (StickyBelt.isSticky(belt) && belt.isController())
            ((StickyBelt) belt).create_sticky$underside().tick();
    }

    /** The block an item goes into at the end: beside the top instead of above it. */
    @WrapOperation(method = {"tick", "resolveEnding"}, at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/BeltHelper;getPositionForOffset(Lcom/zurrtum/create/content/kinetics/belt/BeltBlockEntity;I)Lnet/minecraft/core/BlockPos;"))
    private BlockPos create_sticky$besideTheTop(BeltBlockEntity controller, int offset, Operation<BlockPos> original) {
        BlockPos pos = original.call(controller, offset);
        if (StickyBelt.isStickyVertical(controller) && pos.getY() > StickyBelt.top(controller).getY())
            return StickyBelt.overTarget(controller);
        return pos;
    }

    /** It comes into that block from the side, moving away from the belt. */
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/BeltBlockEntity;getMovementFacing()Lnet/minecraft/core/Direction;"))
    private Direction create_sticky$overTheTop(BeltBlockEntity self, Operation<Direction> original) {
        Direction facing = original.call(self);
        return facing == Direction.UP && StickyBelt.isStickyVertical(self) ? StickyBelt.overSide(self.getBlockState()) : facing;
    }

    /**
     * Whether the end holds items back. Going over the top onto a block needs room above the top and above that
     * block; wrapping underneath (nothing at the end) needs room there.
     */
    @WrapOperation(method = "resolveEnding", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/foundation/utility/BlockHelper;hasBlockSolidSide(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"))
    private boolean create_sticky$endBlocked(BlockState state, BlockGetter level, BlockPos pos, Direction side,
        Operation<Boolean> original) {
        if (!StickyBelt.isSticky(belt))
            return original.call(state, level, pos, side);
        if (create_sticky$goingUp() && create_sticky$solid(level, pos))
            return create_sticky$solid(level, StickyBelt.top(belt).above()) || create_sticky$solid(level, pos.above());
        if (!create_sticky$goingUp() && original.call(state, level, pos, side))
            return true;
        return !create_sticky$roomUnder();
    }

    /** Off the end with nothing there: round the pulley and underneath. */
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/transport/BeltInventory;eject(Lcom/zurrtum/create/content/kinetics/belt/transport/TransportedItemStack;)V"))
    private void create_sticky$wrapUnder(BeltInventory self, TransportedItemStack stack, Operation<Void> original) {
        StickyUnderside underside = StickyBelt.underside(belt);
        if (underside == null) {
            original.call(self, stack);
            return;
        }
        if (create_sticky$goingUp()) {
            BlockPos target = StickyBelt.overTarget(belt);
            if (create_sticky$solid(belt.getLevel(), target)) {
                original.call(self, stack);
                return;
            }
        }
        stack.beltPosition = beltMovementPositive ? belt.beltLength : 0;
        stack.locked = false;
        stack.lockedExternally = false;
        underside.add(stack);
    }

    /** The belt broke: what's underneath falls off too. */
    @Inject(method = "ejectAll", at = @At("TAIL"))
    private void create_sticky$dropUnderside(CallbackInfo ci) {
        if (belt instanceof StickyBelt sticky && belt.isController())
            sticky.create_sticky$underside().dropAll();
    }

    @Inject(method = "eject", at = @At("HEAD"), cancellable = true)
    private void create_sticky$ejectVertical(TransportedItemStack stack, CallbackInfo ci) {
        if (!StickyBelt.isStickyVertical(belt))
            return;
        ci.cancel();
        Level level = belt.getLevel();
        Direction moving = belt.getMovementFacing();
        Vec3 at = BeltHelper.getVectorForOffset(belt, stack.beltPosition);
        BlockPos top = StickyBelt.top(belt);
        if (moving == Direction.UP && at.y > top.getY() + 0.5) {
            // over the top in an arc, landing about a block over: on the block beside it
            StickyUnderside.throwOverTop(level, top, StickyBelt.overSide(belt.getBlockState()), stack.stack);
            return;
        }
        ItemEntity entity;
        if (moving == Direction.DOWN) {
            float speed = Math.max(Math.abs(belt.getBeltMovementSpeed()), 1 / 8.0f);
            entity = new ItemEntity(level, at.x, at.y - 0.3, at.z, stack.stack);
            entity.setDeltaMovement(0, -speed, 0);
        } else {
            // not at an end (the belt broke): drop where it is
            entity = new ItemEntity(level, at.x, at.y, at.z, stack.stack);
            entity.setDeltaMovement(Vec3.ZERO);
        }
        entity.setDefaultPickUpDelay();
        entity.syncVelocity = true;
        level.addFreshEntity(entity);
    }
}
