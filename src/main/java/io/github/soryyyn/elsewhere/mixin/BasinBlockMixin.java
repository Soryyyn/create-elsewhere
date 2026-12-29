package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zurrtum.create.content.processing.basin.BasinBlock;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A Basin can't be placed right under a Destabilizer, as under Create's own machines that work over one. */
@Mixin(BasinBlock.class)
public class BasinBlockMixin {
    @ModifyReturnValue(method = "canSurvive", at = @At("RETURN"))
    private boolean elsewhere$leaveRoomForTheHood(boolean survives, BlockState state, LevelReader level, BlockPos pos) {
        return survives && !level.getBlockState(pos.above()).is(PressureMachines.DESTABILIZER);
    }
}
