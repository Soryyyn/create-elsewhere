package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.end.UmbraGrassBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Bone meal on End stone next to Umbra Grass turns it to grass, as on netherrack next to nylium. End stone is a plain
 * block, so this is done where bone meal is used: by hand, by dispensers and by villagers.
 */
@Mixin(BoneMealItem.class)
public abstract class BoneMealUmbraGrassMixin {
    @Inject(method = "growCrop", at = @At("HEAD"), cancellable = true)
    private static void create_elsewhere$spreadUmbraGrass(ItemStack stack, Level level, BlockPos pos,
        CallbackInfoReturnable<Boolean> cir) {
        if (!UmbraGrassBlock.canSpreadTo(level, pos))
            return;
        if (level instanceof ServerLevel server) {
            UmbraGrassBlock.spread(server, pos);
            stack.shrink(1);
        }
        cir.setReturnValue(true);
    }
}
