package io.github.soryyyn.elsewhere.client.funnel;

import com.zurrtum.create.client.catnip.outliner.Outliner;
import com.zurrtum.create.content.equipment.goggles.GogglesItem;
import io.github.soryyyn.elsewhere.funnel.GloamFunnelBlockEntity;
import io.github.soryyyn.elsewhere.funnel.GloamFunnelItem;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The line between two Gloam Funnels: from the one the item in hand remembers to where the next would go, red if that is
 * too far, and with goggles on from the one that is looked at to its partner.
 */
public final class FunnelLinkLine {
    /** What the line is called in Create's {@link Outliner}. */
    public static final Object SLOT = "gloam_funnel_link";
    private static final int LINKS = 0x6A48C4, TOO_FAR = 0xFF5D6C;

    private FunnelLinkLine() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(FunnelLinkLine::tick);
    }

    private static void tick(Minecraft minecraft) {
        Player player = minecraft.player;
        if (player == null || !(minecraft.hitResult instanceof BlockHitResult hit)
            || hit.getType() != HitResult.Type.BLOCK)
            return;
        GloamFunnelBlockEntity targeted =
            player.level().getBlockEntity(hit.getBlockPos()) instanceof GloamFunnelBlockEntity funnel ? funnel : null;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            GlobalPos link = stack.get(ElsewhereDataComponents.FUNNEL_LINK);
            if (link == null)
                continue;
            BlockPos to = targeted != null ? hit.getBlockPos()
                : new BlockPlaceContext(player, hand, stack, hit).getClickedPos();
            if (link.dimension() == player.level().dimension() && !link.pos().equals(to))
                show(link.pos(), to, GloamFunnelItem.inReach(link, player.level(), to) ? LINKS : TOO_FAR);
            return;
        }
        if (targeted != null && targeted.partnerPos() != null && GogglesItem.isWearingGoggles(player))
            show(hit.getBlockPos(), targeted.partnerPos(), LINKS);
    }

    private static void show(BlockPos from, BlockPos to, int colour) {
        Outliner.getInstance().showLine(SLOT, Vec3.atCenterOf(from), Vec3.atCenterOf(to)).colored(colour)
            .lineWidth(1 / 16f);
    }
}
