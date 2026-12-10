package io.github.soryyyn.sticky.client.charge;

import com.zurrtum.create.client.catnip.outliner.Outliner;
import io.github.soryyyn.sticky.charge.MiningChargeBlock;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Outlines what a Mining Charge will clear: where one in hand would go and which way it would face, or, looking at a
 * placed charge, its own shape (red once its fuse is lit).
 */
public final class MiningChargePreview {
    private static final String SLOT = "create_sticky:charge_preview";
    private static final int PLACING = 0xFFB347;
    private static final int PLACED = 0xFF8A3D;
    private static final int LIT = 0xE8303A;

    private MiningChargePreview() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(MiningChargePreview::tick);
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null || !(mc.hitResult instanceof BlockHitResult hit)
            || hit.getType() != HitResult.Type.BLOCK)
            return;
        BlockState looked = mc.level.getBlockState(hit.getBlockPos());
        if (looked.getBlock() instanceof MiningChargeBlock charge) {
            show(charge.shape(), hit.getBlockPos(), looked.getValue(MiningChargeBlock.FACING),
                looked.getValue(MiningChargeBlock.LIT) ? LIT : PLACED);
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = mc.player.getItemInHand(hand);
            if (held.getItem() instanceof BlockItem item && item.getBlock() instanceof MiningChargeBlock charge) {
                BlockPos at = looked.canBeReplaced() ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
                show(charge.shape(), at, Direction.orderedByNearest(mc.player)[0], PLACING);
                return;
            }
        }
    }

    private static void show(MiningChargeBlock.Shape shape, BlockPos pos, Direction facing, int colour) {
        // a hair bigger than the blocks, so the lines don't sink into the faces round them
        Outliner.getInstance().showAABB(SLOT, shape.box(pos, facing).inflate(1 / 32d)).colored(colour)
            .lineWidth(1 / 16f);
    }
}
