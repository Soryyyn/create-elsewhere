package io.github.soryyyn.elsewhere.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.client.AllHandle;
import io.github.soryyyn.elsewhere.depths.pressure.station.UnstableStationBlock;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Create opens the screen that puts a train together only at its own station. */
@Mixin(AllHandle.class)
public class AllHandleUnstableStationMixin {
    @ModifyExpressionValue(method = "openStationScreen", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/state/BlockState;getBlock()Lnet/minecraft/world/level/block/Block;"))
    private Block create_elsewhere$assembleHereToo(Block block) {
        return block instanceof UnstableStationBlock ? AllBlocks.TRACK_STATION : block;
    }
}
