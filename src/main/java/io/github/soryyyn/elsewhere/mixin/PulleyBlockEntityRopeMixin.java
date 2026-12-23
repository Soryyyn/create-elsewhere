package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zurrtum.create.content.contraptions.piston.LinearActuatorBlockEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import io.github.soryyyn.elsewhere.depths.CrystalRopeItem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A Rope Pulley keeps a crystal rope, which decides how deep its rope goes in the End ({@link CrystalRopeItem}). */
@Mixin(PulleyBlockEntity.class)
public abstract class PulleyBlockEntityRopeMixin extends LinearActuatorBlockEntity implements CrystalRopeItem.Holder {
    @Unique private ItemStack create_elsewhere$rope = ItemStack.EMPTY;

    private PulleyBlockEntityRopeMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public ItemStack create_elsewhere$rope() {
        return create_elsewhere$rope;
    }

    @Override
    public void create_elsewhere$rope(ItemStack rope) {
        create_elsewhere$rope = rope;
    }

    @ModifyReturnValue(method = "getExtensionRange", at = @At("RETURN"))
    private int create_elsewhere$reach(int reach) {
        return CrystalRopeItem.reach(level, worldPosition, create_elsewhere$rope, reach);
    }

    @ModifyExpressionValue(method = "assemble", at = @At(value = "INVOKE", target = "Ljava/lang/Integer;intValue()I"))
    private int create_elsewhere$longest(int limit) {
        return CrystalRopeItem.longest(level, limit);
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void create_elsewhere$writeRope(ValueOutput view, boolean clientPacket, CallbackInfo ci) {
        if (!create_elsewhere$rope.isEmpty())
            view.store("CrystalRope", ItemStack.CODEC, create_elsewhere$rope);
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void create_elsewhere$readRope(ValueInput view, boolean clientPacket, CallbackInfo ci) {
        create_elsewhere$rope = view.read("CrystalRope", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide() && !create_elsewhere$rope.isEmpty()) {
            Block.popResource(level, pos, create_elsewhere$rope);
            create_elsewhere$rope = ItemStack.EMPTY;
        }
    }
}
