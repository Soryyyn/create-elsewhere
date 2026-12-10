package io.github.soryyyn.sticky.client.coil;

import com.zurrtum.create.client.catnip.outliner.Outliner;
import io.github.soryyyn.sticky.coil.CoilCouplingBlock;
import io.github.soryyyn.sticky.coil.CoilShaftCable;
import io.github.soryyyn.sticky.coil.CoilShaftItem;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * While a Coil Shaft with a first end picked is held: the first end is outlined, and the cable is drawn to the shaft end
 * looked at, green where it can hang, red where it can't (too far, in the way, not a free shaft end).
 */
public final class CoilShaftPreview {
    private static final int OK = 0x95CD41;
    private static final int NOT_OK = 0xEA5C2B;
    private static final int PIECES = 16;

    private CoilShaftPreview() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(CoilShaftPreview::tick);
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null)
            return;
        ItemStack stack = mc.player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!stack.is(StickyItems.COIL_SHAFT))
            stack = mc.player.getItemInHand(InteractionHand.OFF_HAND);
        if (!stack.is(StickyItems.COIL_SHAFT))
            return;
        CoilShaftItem.End first = CoilShaftItem.firstEnd(stack);
        if (first == null)
            return;
        Outliner outliner = Outliner.getInstance();
        Vec3 face = Vec3.atCenterOf(first.pos()).add(Vec3.atLowerCornerOf(first.face().getUnitVec3i()).scale(0.5));
        outliner.showAABB("create_sticky:coil_first", new AABB(face, face).inflate(0.2)).colored(OK).lineWidth(1 / 16f);
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
            || hit.getBlockPos().equals(first.pos()))
            return;
        CoilShaftCable cable = CoilShaftCable.between(first.pos(), first.face(), hit.getBlockPos(), hit.getDirection());
        boolean ok = CoilCouplingBlock.isFreeShaftEnd(mc.level, hit.getBlockPos(), hit.getDirection())
            && cable.inReach() && cable.blockedAt(mc.level, first.pos(), hit.getBlockPos()) == null;
        Vec3 last = cable.at(0);
        for (int i = 1; i <= PIECES; i++) {
            Vec3 next = cable.at(i / (double) PIECES);
            outliner.showLine("create_sticky:coil_preview_" + i, last, next).colored(ok ? OK : NOT_OK)
                .lineWidth(1 / 16f);
            last = next;
        }
    }
}
