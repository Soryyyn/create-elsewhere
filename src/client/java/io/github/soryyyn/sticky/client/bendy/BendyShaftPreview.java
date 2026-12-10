package io.github.soryyyn.sticky.client.bendy;

import com.zurrtum.create.client.catnip.outliner.Outliner;
import io.github.soryyyn.sticky.bendy.BendyCouplingBlock;
import io.github.soryyyn.sticky.bendy.BendyShaftCable;
import io.github.soryyyn.sticky.bendy.BendyShaftItem;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * While a Bendy Shaft with a first end picked is held: the first end is outlined, and the cable is drawn to the shaft end
 * looked at, green where it turns at any speed, yellow where its bend limits how fast, red where it can't hang (too
 * long, in the way, not a free shaft end) or would tear as soon as it turns. A line over the hotbar says which.
 */
public final class BendyShaftPreview {
    private static final int OK = 0x95CD41;
    private static final int NOT_OK = 0xEA5C2B;
    /** It fits, but may only turn so fast before it tears. */
    private static final int LIMITED = 0xF2C14E;
    private static final int PIECES = 16;

    private BendyShaftPreview() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(BendyShaftPreview::tick);
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null)
            return;
        ItemStack stack = mc.player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!stack.is(StickyItems.BENDY_SHAFT))
            stack = mc.player.getItemInHand(InteractionHand.OFF_HAND);
        if (!stack.is(StickyItems.BENDY_SHAFT))
            return;
        BendyShaftItem.End first = BendyShaftItem.firstEnd(stack);
        if (first == null)
            return;
        Outliner outliner = Outliner.getInstance();
        Vec3 face = Vec3.atCenterOf(first.pos()).add(Vec3.atLowerCornerOf(first.face().getUnitVec3i()).scale(0.5));
        outliner.showAABB("create_sticky:bendy_first", new AABB(face, face).inflate(0.2)).colored(OK).lineWidth(1 / 16f);
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
            || hit.getBlockPos().equals(first.pos()))
            return;
        BendyShaftCable cable = BendyShaftCable.between(first.pos(), first.face(), hit.getBlockPos(), hit.getDirection());
        BendyShaftCable.Fit fit = BendyShaftCable.Fit.of(first.pos(), first.face(), hit.getBlockPos(), hit.getDirection());
        Component line;
        int color;
        if (!BendyCouplingBlock.isFreeShaftEnd(mc.level, hit.getBlockPos(), hit.getDirection())) {
            line = Component.translatable("create_sticky.bendy_shaft.needs_shaft_end");
            color = NOT_OK;
        } else if (fit.tooLong()) {
            line = Component.translatable("create_sticky.bendy_shaft.too_long",
                String.format(Locale.ROOT, "%.1f", fit.length()), (int) BendyShaftCable.MAX_LENGTH);
            color = NOT_OK;
        } else if (cable.blockedAt(mc.level, first.pos(), hit.getBlockPos()) != null) {
            line = Component.translatable("create_sticky.bendy_shaft.blocked");
            color = NOT_OK;
        } else {
            String key = fit.tears() ? "fit.tears" : fit.maxRpm() >= 256 ? "fit.free" : "fit.limited";
            line = Component.translatable("create_sticky.bendy_shaft." + key, Math.round(fit.bend()), fit.lengthText(),
                fit.maxRpm(), fit.items());
            color = fit.tears() ? NOT_OK : fit.maxRpm() >= 256 ? OK : LIMITED;
        }
        mc.gui.hud.setOverlayMessage(line.copy().withColor(color), false);
        Vec3 last = cable.at(0);
        for (int i = 1; i <= PIECES; i++) {
            Vec3 next = cable.at(i / (double) PIECES);
            outliner.showLine("create_sticky:bendy_preview_" + i, last, next).colored(color)
                .lineWidth(1 / 16f);
            last = next;
        }
    }
}
