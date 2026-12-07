package io.github.soryyyn.sticky.compat.carryon;

import io.github.soryyyn.sticky.hive.MechanicalHiveBlock;
import java.util.Arrays;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tschipp.carryon.Constants;

/**
 * Carry On's default blacklist has {@code create*:*}, which takes in this mod. A Mechanical Hive can be carried (see
 * {@link CarryOnPickupMixin} for which ones), so it is let through, unless the player's own Carry On config names it
 * ({@code create_sticky:mechanical_hive} or {@code create_sticky:*}) or only allows whitelisted blocks.
 */
@Pseudo
@Mixin(targets = "tschipp.carryon.common.config.ListHandler")
public abstract class CarryOnListHandlerMixin {
    @Inject(method = "isPermitted(Lnet/minecraft/world/level/block/Block;)Z", at = @At("HEAD"), cancellable = true,
        require = 0)
    private static void createSticky$carryHives(Block block, CallbackInfoReturnable<Boolean> cir) {
        if (!(block instanceof MechanicalHiveBlock) || Constants.COMMON_CONFIG.settings.useWhitelistBlocks)
            return;
        boolean named = Arrays.stream(Constants.COMMON_CONFIG.blacklist.forbiddenTiles)
            .anyMatch(entry -> entry.equals("create_sticky:mechanical_hive") || entry.equals("create_sticky:*"));
        if (!named)
            cir.setReturnValue(true);
    }
}
