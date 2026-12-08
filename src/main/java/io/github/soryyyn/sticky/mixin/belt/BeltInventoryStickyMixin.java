package io.github.soryyyn.sticky.mixin.belt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.transport.BeltInventory;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import io.github.soryyyn.sticky.belt.StickyBelt;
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
 * The ends of a vertical Sticky Belt. Going up, an item goes over the top, as round the pulley, onto the block beside
 * the top on the far side: into it if it takes items (a belt, depot, chute), else it lands on it. Going down, it goes
 * into the block below, or drops out of the bottom.
 */
@Mixin(BeltInventory.class)
public abstract class BeltInventoryStickyMixin {
    @Shadow
    @Final
    BeltBlockEntity belt;

    @Unique
    private boolean create_sticky$goingUp() {
        return StickyBelt.isStickyVertical(belt) && belt.getMovementFacing() == Direction.UP;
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

    /** Going over the top needs room above the top and above the block beside it. */
    @WrapOperation(method = "resolveEnding", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/foundation/utility/BlockHelper;hasBlockSolidSide(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"))
    private boolean create_sticky$overBlocked(BlockState state, BlockGetter level, BlockPos pos, Direction side,
        Operation<Boolean> original) {
        if (!create_sticky$goingUp())
            return original.call(state, level, pos, side);
        BlockPos over = StickyBelt.top(belt).above();
        BlockPos landing = StickyBelt.overTarget(belt).above();
        return !level.getBlockState(over).getCollisionShape(level, over).isEmpty()
            || !level.getBlockState(landing).getCollisionShape(level, landing).isEmpty();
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
        ItemEntity entity;
        if (moving == Direction.UP && at.y > top.getY() + 0.5) {
            // over the top in an arc, landing about a block over: on the block beside it, or past it if that is air
            Direction over = StickyBelt.overSide(belt.getBlockState());
            entity = new ItemEntity(level, top.getX() + 0.5, top.getY() + 1.05, top.getZ() + 0.5, stack.stack);
            entity.setDeltaMovement(over.getStepX() * 0.1, 0.22, over.getStepZ() * 0.1);
        } else if (moving == Direction.DOWN) {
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
