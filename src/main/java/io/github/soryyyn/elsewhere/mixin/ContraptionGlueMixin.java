package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.zurrtum.create.content.contraptions.Contraption;
import com.zurrtum.create.content.contraptions.StructureTransform;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import com.zurrtum.create.foundation.codec.CreateCodecs;
import io.github.soryyyn.elsewhere.depths.pressure.AbyssalGlue;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A contraption keeps Create's glue only as boxes. This one also knows which of its blocks were in Abyssal Glue, and puts that back. */
@Mixin(Contraption.class)
public abstract class ContraptionGlueMixin implements AbyssalGlue.Holder {
    @Shadow protected Map<BlockPos, StructureBlockInfo> blocks;
    @Shadow public BlockPos anchor;
    @Shadow private Set<SuperGlueEntity> glueToRemove;
    @Unique private final Set<BlockPos> create_elsewhere$held = new HashSet<>();

    @Override
    public Set<BlockPos> create_elsewhere$held() {
        return create_elsewhere$held;
    }

    @Inject(method = "removeBlocksFromWorld", at = @At("HEAD"))
    private void create_elsewhere$remember(Level level, BlockPos offset, CallbackInfo ci) {
        create_elsewhere$held.clear();
        BlockPos corner = offset.offset(anchor);
        AABB all = null;
        for (BlockPos pos : blocks.keySet()) {
            AABB box = new AABB(pos.offset(corner));
            all = all == null ? box : all.minmax(box);
        }
        if (all == null)
            return;
        for (SuperGlueEntity glue : level.getEntitiesOfClass(SuperGlueEntity.class, all, AbyssalGlue::is)) {
            for (BlockPos pos : AbyssalGlue.blocks(glue.getBoundingBox()))
                if (blocks.containsKey(pos.subtract(corner))) {
                    create_elsewhere$held.add(pos.subtract(corner));
                    glueToRemove.add(glue);
                }
        }
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void create_elsewhere$read(Level level, ValueInput view, boolean spawnData, CallbackInfo ci) {
        create_elsewhere$held.clear();
        view.read("create_elsewhere:held", CreateCodecs.BLOCK_POS_LIST_CODEC).ifPresent(create_elsewhere$held::addAll);
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void create_elsewhere$write(ValueOutput view, boolean spawnPacket, CallbackInfo ci) {
        if (!spawnPacket && !create_elsewhere$held.isEmpty())
            view.store("create_elsewhere:held", CreateCodecs.BLOCK_POS_LIST_CODEC, List.copyOf(create_elsewhere$held));
    }

    @ModifyExpressionValue(method = "addBlocksToWorld", at = @At(value = "NEW", target = "com/zurrtum/create/content/contraptions/glue/SuperGlueEntity"))
    private SuperGlueEntity create_elsewhere$mark(SuperGlueEntity glue, @Local(argsOnly = true) StructureTransform transform) {
        boolean abyssal = false;
        for (BlockPos pos : blocks.keySet()) {
            if (!glue.getBoundingBox().contains(Vec3.atCenterOf(transform.apply(pos))))
                continue;
            abyssal = create_elsewhere$held.contains(pos);
            if (!abyssal)
                break;
        }
        if (abyssal)
            AbyssalGlue.mark(glue);
        return glue;
    }
}
