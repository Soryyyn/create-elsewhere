package io.github.soryyyn.elsewhere.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zurrtum.create.content.contraptions.piston.LinearActuatorBlockEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import io.github.soryyyn.elsewhere.depths.CableItem;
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

/** A Rope Pulley keeps a cable, which decides how deep its rope goes in the End ({@link CableItem}). */
@Mixin(PulleyBlockEntity.class)
public abstract class PulleyBlockEntityCableMixin extends LinearActuatorBlockEntity implements CableItem.Holder {
    @Unique private ItemStack create_elsewhere$cable = ItemStack.EMPTY;

    private PulleyBlockEntityCableMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public ItemStack create_elsewhere$cable() {
        return create_elsewhere$cable;
    }

    @Override
    public void create_elsewhere$cable(ItemStack cable) {
        create_elsewhere$cable = cable;
    }

    @ModifyReturnValue(method = "getExtensionRange", at = @At("RETURN"))
    private int create_elsewhere$reach(int reach) {
        return CableItem.reach(level, worldPosition, create_elsewhere$cable, reach);
    }

    @ModifyExpressionValue(method = "assemble", at = @At(value = "INVOKE", target = "Ljava/lang/Integer;intValue()I"))
    private int create_elsewhere$longest(int limit) {
        return CableItem.longest(level, limit);
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void create_elsewhere$writeCable(ValueOutput view, boolean clientPacket, CallbackInfo ci) {
        if (!create_elsewhere$cable.isEmpty())
            view.store("Cable", ItemStack.CODEC, create_elsewhere$cable);
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void create_elsewhere$readCable(ValueInput view, boolean clientPacket, CallbackInfo ci) {
        create_elsewhere$cable = view.read("Cable", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide() && !create_elsewhere$cable.isEmpty()) {
            Block.popResource(level, pos, create_elsewhere$cable);
            create_elsewhere$cable = ItemStack.EMPTY;
        }
    }
}
