package io.github.soryyyn.sticky.mixin.belt;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A Sticky Belt as a block: a vertical one keeps its items and lends them to funnels and the like, breaking it gives a
 * Sticky Belt back (and pick block picks one), and only a Sticky Belt extends it (only a belt connector a plain one).
 */
@Mixin(BeltBlock.class)
public abstract class BeltBlockStickyMixin {
    @WrapOperation(method = "getInventory(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lcom/zurrtum/create/content/kinetics/belt/BeltBlockEntity;Lnet/minecraft/core/Direction;)Lnet/minecraft/world/Container;",
        at = @At(value = "INVOKE", target = "Lcom/zurrtum/create/content/kinetics/belt/BeltBlock;canTransportObjects(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean create_sticky$verticalInventory(BlockState state, Operation<Boolean> original,
                                                    @Local(argsOnly = true) BeltBlockEntity belt) {
        return original.call(state) || StickyBelt.isStickyVertical(belt);
    }

    @WrapOperation(method = "initBelt", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/content/kinetics/belt/BeltBlock;canTransportObjects(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private static boolean create_sticky$keepVerticalItems(BlockState state, Operation<Boolean> original,
                                                           @Local BeltBlockEntity belt) {
        return original.call(state) || StickyBelt.isStickyVertical(belt);
    }

    @ModifyReturnValue(method = "getDrops", at = @At("RETURN"))
    private List<ItemStack> create_sticky$dropStickyBelt(List<ItemStack> drops, BlockState state, LootParams.Builder builder) {
        if (StickyBelt.isSticky(builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY)))
            drops.replaceAll(stack -> stack.is(AllItems.BELT_CONNECTOR)
                ? new ItemStack(StickyItems.STICKY_BELT, stack.getCount()) : stack);
        return drops;
    }

    @ModifyReturnValue(method = "getCloneItemStack", at = @At("RETURN"))
    private ItemStack create_sticky$pickStickyBelt(ItemStack stack, LevelReader level, BlockPos pos,
                                                   BlockState state, boolean includeData) {
        return StickyBelt.isSticky(level.getBlockEntity(pos)) ? new ItemStack(StickyItems.STICKY_BELT) : stack;
    }

    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private boolean create_sticky$extendWithMatchingBelt(ItemStack held, Object item, Operation<Boolean> original,
                                                         @Local(argsOnly = true) Level level,
                                                         @Local(argsOnly = true) BlockPos pos) {
        if (item != AllItems.BELT_CONNECTOR)
            return original.call(held, item);
        return StickyBelt.isSticky(level, pos) ? held.is(StickyItems.STICKY_BELT) : original.call(held, item);
    }
}
