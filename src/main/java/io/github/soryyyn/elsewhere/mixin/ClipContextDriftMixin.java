package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.soryyyn.elsewhere.drift.UnstableMatterDrift;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Who is inside Unstable Matter reaches through all of it, to what is behind. */
@Mixin(ClipContext.class)
public abstract class ClipContextDriftMixin {
    @Shadow
    @Final
    private Vec3 from;
    @Shadow
    @Final
    private ClipContext.Block block;
    @Shadow
    @Final
    private CollisionContext collisionContext;

    @ModifyReturnValue(method = "getBlockShape", at = @At("RETURN"))
    private VoxelShape create_elsewhere$reachThrough(VoxelShape shape, BlockState state, BlockGetter level, BlockPos pos) {
        return block == ClipContext.Block.OUTLINE && UnstableMatterDrift.reachesThrough(state, level, from, collisionContext)
            ? Shapes.empty() : shape;
    }
}
