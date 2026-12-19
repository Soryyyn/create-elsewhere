package io.github.soryyyn.elsewhere.mixin;

import io.github.soryyyn.elsewhere.end.EndGround;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gateways into the End biomes lead to the ground. Vanilla looks for End stone under the sky, of which none is left there, and
 * then takes the highest block around, which can be the tip of a spire or a piece of a ruin that hangs in the air.
 */
@Mixin(TheEndGatewayBlockEntity.class)
public abstract class EndGatewayGroundMixin {
    /** From the middle of a chunk, without leaving it. */
    private static final int create_elsewhere$IN_CHUNK = 7;
    /** A gateway stands 10 blocks over the ground. An exit further up was built by a player. */
    private static final int create_elsewhere$HIGHEST = 16;

    @Inject(method = "findValidSpawnInChunk", at = @At("HEAD"), cancellable = true)
    private static void create_elsewhere$onTurf(LevelChunk chunk, CallbackInfoReturnable<BlockPos> cir) {
        if (!(chunk.getLevel() instanceof ServerLevel level))
            return;
        BlockPos ground = EndGround.near(level, chunk.getPos().getMiddleBlockPosition(64), create_elsewhere$IN_CHUNK);
        if (ground != null)
            cir.setReturnValue(ground);
    }

    @Inject(method = "findTallestBlock", at = @At("HEAD"), cancellable = true)
    private static void create_elsewhere$notOnTop(BlockGetter getter, BlockPos around, int dist, boolean allowBedrock,
        CallbackInfoReturnable<BlockPos> cir) {
        if (!(getter instanceof ServerLevel level))
            return;
        boolean placesExit = allowBedrock;
        BlockPos ground = EndGround.near(level, around, dist);
        if (ground != null && (placesExit || around.getY() - ground.getY() <= create_elsewhere$HIGHEST))
            cir.setReturnValue(ground);
    }
}
