package io.github.soryyyn.sticky.mixin;

import io.github.soryyyn.sticky.registry.StickyBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pistons treat a Royal Jelly Block like a honey block: it pulls what touches it, but doesn't stick to slime. */
@Mixin(PistonStructureResolver.class)
public abstract class PistonStructureResolverMixin {
    @Inject(method = "isSticky", at = @At("HEAD"), cancellable = true)
    private static void create_sticky$jellyIsSticky(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (state.is(StickyBlocks.ROYAL_JELLY_BLOCK))
            cir.setReturnValue(true);
    }

    @Inject(method = "canStickToEachOther", at = @At("HEAD"), cancellable = true)
    private static void create_sticky$jellyNotOnSlime(BlockState state, BlockState other,
        CallbackInfoReturnable<Boolean> cir) {
        if (state.is(StickyBlocks.ROYAL_JELLY_BLOCK) && other.is(Blocks.SLIME_BLOCK)
            || state.is(Blocks.SLIME_BLOCK) && other.is(StickyBlocks.ROYAL_JELLY_BLOCK))
            cir.setReturnValue(false);
    }
}
