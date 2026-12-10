package io.github.soryyyn.sticky.client.coil;

import com.zurrtum.create.client.catnip.outliner.Outliner;
import io.github.soryyyn.sticky.coil.CoilCouplingBlock;
import io.github.soryyyn.sticky.coil.CoilShaftCable;
import io.github.soryyyn.sticky.coil.CoilShaftItem;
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
 * While a Coil Shaft with a first end picked is held: the first end is outlined, and the cable is drawn to the shaft end
 * looked at, green where it turns at any speed, yellow where its bend limits how fast, red where it can't hang (too
 * long, in the way, not a free shaft end) or would tear as soon as it turns. A line over the hotbar says which.
 */
public final class CoilShaftPreview {
    private static final int OK = 0x95CD41;
    private static final int NOT_OK = 0xEA5C2B;
    /** It fits, but may only turn so fast before it tears. */
    private static final int LIMITED = 0xF2C14E;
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
        CoilShaftCable.Fit fit = CoilShaftCable.Fit.of(first.pos(), first.face(), hit.getBlockPos(), hit.getDirection());
        Component line;
        int color;
        if (!CoilCouplingBlock.isFreeShaftEnd(mc.level, hit.getBlockPos(), hit.getDirection())) {
            line = Component.translatable("create_sticky.coil_shaft.needs_shaft_end");
            color = NOT_OK;
        } else if (fit.tooLong()) {
            line = Component.translatable("create_sticky.coil_shaft.too_long",
                String.format(Locale.ROOT, "%.1f", fit.length()), (int) CoilShaftCable.MAX_LENGTH);
            color = NOT_OK;
        } else if (cable.blockedAt(mc.level, first.pos(), hit.getBlockPos()) != null) {
            line = Component.translatable("create_sticky.coil_shaft.blocked");
            color = NOT_OK;
        } else if (fit.tears()) {
            line = Component.translatable(fit.kinked() ? "create_sticky.coil_shaft.fit.kinked"
                : "create_sticky.coil_shaft.fit.tears", Math.round(fit.bend()));
            color = NOT_OK;
        } else {
            line = Component.translatable(fit.maxRpm() >= 256 ? "create_sticky.coil_shaft.fit.free"
                : "create_sticky.coil_shaft.fit.limited", Math.round(fit.bend()), fit.maxRpm(), fit.items());
            color = fit.maxRpm() >= 256 ? OK : LIMITED;
        }
        mc.gui.hud.setOverlayMessage(line.copy().withColor(color), false);
        Vec3 last = cable.at(0);
        for (int i = 1; i <= PIECES; i++) {
            Vec3 next = cable.at(i / (double) PIECES);
            outliner.showLine("create_sticky:coil_preview_" + i, last, next).colored(color)
                .lineWidth(1 / 16f);
            last = next;
        }
    }
}
