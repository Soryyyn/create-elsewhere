package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.ruins.RuinsGround;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gateways into the Ruins lead to the ground. Vanilla takes the highest block around, which can be a piece of a ruin that
 * hangs in the air.
 */
@Mixin(TheEndGatewayBlockEntity.class)
public abstract class EndGatewayRuinsMixin {
    /** A gateway stands 10 blocks over the ground. An exit further up was built by a player. */
    private static final int create_elsewhere$HIGHEST = 16;

    @Inject(method = "findTallestBlock", at = @At("HEAD"), cancellable = true)
    private static void create_elsewhere$notOnRuins(BlockGetter getter, BlockPos around, int dist, boolean allowBedrock,
        CallbackInfoReturnable<BlockPos> cir) {
        if (!(getter instanceof ServerLevel level))
            return;
        boolean placesExit = allowBedrock;
        BlockPos ground = RuinsGround.near(level, around, placesExit ? 0 : 1, dist);
        if (ground != null && (placesExit || around.getY() - ground.getY() <= create_elsewhere$HIGHEST))
            cir.setReturnValue(ground);
    }
}
