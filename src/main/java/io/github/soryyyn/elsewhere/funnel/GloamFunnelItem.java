package io.github.soryyyn.elsewhere.funnel;

import com.zurrtum.create.content.logistics.funnel.FunnelItem;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * A click on a Gloam Funnel without a partner remembers it here, and the next one that is placed or clicked is its
 * partner. It glints while it remembers one; a sneaking click in the air forgets it.
 */
public class GloamFunnelItem extends FunnelItem {
    public GloamFunnelItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Whether two Gloam Funnels at these places can be linked. */
    public static boolean inReach(GlobalPos first, Level level, BlockPos second) {
        return first.dimension() == level.dimension()
            && first.pos().distSqr(second) <= ElsewhereConfig.FUNNEL_REACH * ElsewhereConfig.FUNNEL_REACH;
    }

    /** Create places a funnel without asking the block that is clicked, so the click on another one ends up here. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof GloamFunnelBlockEntity clicked))
            return super.useOn(context);
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        ItemStack stack = context.getItemInHand();
        if (clicked.isLinked()) {
            tell(context.getPlayer(), "linked", ChatFormatting.RED);
            return InteractionResult.FAIL;
        }
        GlobalPos link = stack.get(ElsewhereDataComponents.FUNNEL_LINK);
        GloamFunnelBlockEntity first = link == null || link.pos().equals(pos) ? null : waiting(level, link);
        if (first == null) {
            stack.set(ElsewhereDataComponents.FUNNEL_LINK, GlobalPos.of(level.dimension(), pos));
            tell(context.getPlayer(), "first", ChatFormatting.WHITE);
            return InteractionResult.SUCCESS;
        }
        if (!inReach(link, level, pos)) {
            tell(context.getPlayer(), "too_far", ChatFormatting.RED);
            return InteractionResult.FAIL;
        }
        GloamFunnelBlockEntity.link(first, clicked);
        stack.remove(ElsewhereDataComponents.FUNNEL_LINK);
        tell(context.getPlayer(), "done", ChatFormatting.WHITE);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        ItemStack stack = context.getItemInHand();
        GlobalPos link = stack.get(ElsewhereDataComponents.FUNNEL_LINK);
        if (link == null)
            return super.place(context);
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!inReach(link, level, pos)) {
            tell(context.getPlayer(), "too_far", ChatFormatting.RED);
            return InteractionResult.FAIL;
        }
        if (level.isClientSide())
            return super.place(context);
        GloamFunnelBlockEntity first = waiting(level, link);
        if (first == null) {
            stack.remove(ElsewhereDataComponents.FUNNEL_LINK);
            tell(context.getPlayer(), "gone", ChatFormatting.RED);
            return InteractionResult.FAIL;
        }
        InteractionResult result = super.place(context);
        if (result.consumesAction() && level.getBlockEntity(pos) instanceof GloamFunnelBlockEntity second) {
            GloamFunnelBlockEntity.link(first, second);
            stack.remove(ElsewhereDataComponents.FUNNEL_LINK);
        }
        return result;
    }

    /** The one the item remembers, if it is still there without a partner. */
    private static @Nullable GloamFunnelBlockEntity waiting(Level level, GlobalPos link) {
        return link.dimension() == level.dimension() && level.isLoaded(link.pos())
            && level.getBlockEntity(link.pos()) instanceof GloamFunnelBlockEntity funnel && !funnel.isLinked() ? funnel : null;
    }

    private static void tell(@Nullable Player player, String what, ChatFormatting colour) {
        if (player != null && !player.level().isClientSide())
            player.sendOverlayMessage(Component.translatable("create_elsewhere.funnel." + what,
                ElsewhereConfig.FUNNEL_REACH).withStyle(colour));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || !stack.has(ElsewhereDataComponents.FUNNEL_LINK))
            return super.use(level, player, hand);
        stack.remove(ElsewhereDataComponents.FUNNEL_LINK);
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ElsewhereDataComponents.FUNNEL_LINK) || super.isFoil(stack);
    }
}
