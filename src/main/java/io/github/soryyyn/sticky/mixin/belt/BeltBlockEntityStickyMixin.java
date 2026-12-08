package io.github.soryyyn.sticky.mixin.belt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import io.github.soryyyn.sticky.belt.BeltCoat;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.belt.StickyUnderside;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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
 * The coat of a Sticky Belt, kept on each segment, and the items stuck under it, kept on the controller. A sticky belt
 * standing straight up carries items: they move up or down it (Create's belts only carry items flat or at 45 degrees).
 * An item coming into a sticky belt against the way its top runs (at the end the top runs off), or onto the back of an
 * upright one, sticks underneath and rides back. A sticky belt can't be dyed; water washes its coat off.
 */
@Mixin(BeltBlockEntity.class)
public abstract class BeltBlockEntityStickyMixin implements StickyBelt {
    @Unique
    private static final String COAT_KEY = "create_sticky:coat";
    /** What 0.14 saved: honey was the only coat. */
    @Unique
    private static final String OLD_STICKY_KEY = "create_sticky:sticky";
    @Unique
    private static final String UNDERSIDE_KEY = "create_sticky:underside";
    @Unique
    private BeltCoat create_sticky$coat = BeltCoat.NONE;
    @Unique
    @Nullable
    private StickyUnderside create_sticky$underside;

    @Override
    public BeltCoat create_sticky$coat() {
        return create_sticky$coat;
    }

    @Override
    public void create_sticky$setCoat(BeltCoat coat) {
        create_sticky$coat = coat;
    }

    @Override
    public StickyUnderside create_sticky$underside() {
        if (create_sticky$underside == null)
            create_sticky$underside = new StickyUnderside(create_sticky$self());
        return create_sticky$underside;
    }

    @Unique
    private BeltBlockEntity create_sticky$self() {
        return (BeltBlockEntity) (Object) this;
    }

    @Inject(method = "write", at = @At("HEAD"))
    private void create_sticky$writeCoat(ValueOutput output, boolean clientPacket, CallbackInfo ci) {
        if (create_sticky$coat != BeltCoat.NONE)
            output.store(COAT_KEY, BeltCoat.CODEC, create_sticky$coat);
        if (create_sticky$underside != null && create_sticky$self().isController())
            create_sticky$underside.write(output.child(UNDERSIDE_KEY));
    }

    @Inject(method = "read", at = @At("HEAD"))
    private void create_sticky$readCoat(ValueInput input, boolean clientPacket, CallbackInfo ci) {
        BeltCoat before = create_sticky$coat;
        create_sticky$coat = input.read(COAT_KEY, BeltCoat.CODEC)
            .orElse(input.getBooleanOr(OLD_STICKY_KEY, false) ? BeltCoat.HONEY : BeltCoat.NONE);
        create_sticky$underside().read(input.childOrEmpty(UNDERSIDE_KEY));
        BeltBlockEntity self = create_sticky$self();
        if (before != create_sticky$coat && self.getLevel() != null && self.getLevel().isClientSide())
            StickyBelt.clientChanged(self);
    }

    /** No dye on a coat; water (Create's way to wash a dye off) washes the coat off, and what's underneath drops. */
    @Inject(method = "applyColor", at = @At("HEAD"), cancellable = true)
    private void create_sticky$noDye(@Nullable DyeColor color, CallbackInfoReturnable<Boolean> cir) {
        if (create_sticky$coat == BeltCoat.NONE)
            return;
        if (color != null) {
            cir.setReturnValue(false);
            return;
        }
        BeltBlockEntity self = create_sticky$self();
        Level level = self.getLevel();
        if (level != null && !level.isClientSide()) {
            BlockPos pos = self.getBlockPos();
            StickyBelt.setChain(level, pos, BeltCoat.NONE);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6f, 1.2f);
        }
        cir.setReturnValue(true);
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

    /**
     * Whether an item coming in moving {@code side} sticks underneath: against the top's flow at the end the top runs
     * off, or onto the back of an upright belt (or into its end the top doesn't run towards).
     */
    @Unique
    private boolean create_sticky$goesUnder(Direction side) {
        BeltBlockEntity self = create_sticky$self();
        if (!StickyBelt.isSticky(self) || self.getSpeed() == 0)
            return false;
        BeltBlockEntity controller = self.getControllerBE();
        if (controller == null || controller.beltLength == 0)
            return false;
        Direction topTravel = self.getMovementFacing();
        if (StickyBelt.isStickyVertical(self)) {
            if (side.getAxis().isHorizontal())
                return side.getOpposite() == StickyBelt.laneFace(self.getBlockState(), true);
            return side != topTravel;
        }
        if (side != topTravel.getOpposite())
            return false;
        int exit = self.getDirectionAwareBeltMovementSpeed() > 0 ? controller.beltLength - 1 : 0;
        return self.index == exit;
    }

    @Inject(method = "canInsertFrom", at = @At("HEAD"), cancellable = true)
    private void create_sticky$stickyInsert(Direction side, CallbackInfoReturnable<Boolean> cir) {
        BeltBlockEntity self = create_sticky$self();
        if (create_sticky$goesUnder(side))
            cir.setReturnValue(true);
        else if (StickyBelt.isStickyVertical(self))
            cir.setReturnValue(self.getSpeed() != 0 && self.getMovementFacing() != side.getOpposite());
    }

    @Inject(method = "isOccupied", at = @At("HEAD"), cancellable = true)
    private void create_sticky$underOccupied(Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (!create_sticky$goesUnder(side))
            return;
        StickyUnderside underside = StickyBelt.underside(create_sticky$self());
        cir.setReturnValue(underside == null || !underside.hasRoom(create_sticky$self().index + 0.5f));
    }

    @Inject(method = "tryInsertingFromSide", at = @At("HEAD"), cancellable = true)
    private void create_sticky$insertUnder(TransportedItemStack transported, Direction side, boolean simulate,
                                           CallbackInfoReturnable<ItemStack> cir) {
        if (!create_sticky$goesUnder(side))
            return;
        BeltBlockEntity self = create_sticky$self();
        StickyUnderside underside = StickyBelt.underside(self);
        float position = self.index + 0.5f;
        if (underside == null || !underside.hasRoom(position)) {
            cir.setReturnValue(transported.stack);
            return;
        }
        if (!simulate) {
            TransportedItemStack stuck = transported.copy();
            stuck.beltPosition = position;
            stuck.sideOffset = 0;
            stuck.insertedAt = self.index;
            stuck.insertedFrom = side;
            stuck.locked = false;
            stuck.lockedExternally = false;
            underside.add(stuck);
        }
        cir.setReturnValue(ItemStack.EMPTY);
    }

    @WrapOperation(method = "tryInsertingFromSide", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/BeltBlock;canTransportObjects(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean create_sticky$verticalTakesItems(BlockState state, Operation<Boolean> original) {
        return original.call(state) || StickyBelt.isStickyVertical(create_sticky$self());
    }
}
