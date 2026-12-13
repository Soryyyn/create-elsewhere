package io.github.soryyyn.sticky.slimeline;

import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Prediction;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A coil of Slimeline hose. Used on a Slimeline Pylon and then on another, it hangs a hose between them (one item per
 * {@link StickyConfig#SLIMELINE_BLOCKS_PER_ITEM} blocks); used the same way on two pylons a hose already joins, it takes
 * the hose down and gives the items back. Sneak-use anywhere else to let go of the first pylon.
 */
public class SlimelineItem extends Item {
    public SlimelineItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(StickyDataComponents.SLIMELINE_START) || super.isFoil(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (!(level.getBlockEntity(pos) instanceof SlimelinePylonBlockEntity to)) {
            if (player != null && player.isShiftKeyDown() && stack.has(StickyDataComponents.SLIMELINE_START)) {
                if (!level.isClientSide()) {
                    stack.remove(StickyDataComponents.SLIMELINE_START);
                    tell(player, "let_go");
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
        if (level.isClientSide())
            return InteractionResult.SUCCESS;
        GlobalPos start = stack.get(StickyDataComponents.SLIMELINE_START);
        if (start == null || !start.dimension().equals(level.dimension()) || !level.isLoaded(start.pos())
            || !(level.getBlockEntity(start.pos()) instanceof SlimelinePylonBlockEntity from) || start.pos().equals(pos)) {
            boolean again = start != null && start.pos().equals(pos);
            if (again) {
                stack.remove(StickyDataComponents.SLIMELINE_START);
                tell(player, "let_go");
            } else {
                stack.set(StickyDataComponents.SLIMELINE_START, GlobalPos.of(level.dimension(), pos));
                tell(player, "started", StickyConfig.SLIMELINE_MAX_SPAN);
            }
            return InteractionResult.SUCCESS;
        }
        BlockPos offset = pos.subtract(start.pos());
        double length = Math.sqrt(offset.distSqr(BlockPos.ZERO));
        int cost = SlimelinePylonBlockEntity.cost(length);
        boolean free = player == null || player.hasInfiniteMaterials();
        if (from.hose(offset) != null) {
            SlimelinePylonBlockEntity.cut(from, to);
            stack.remove(StickyDataComponents.SLIMELINE_START);
            if (!free)
                player.getInventory().placeItemBackInInventory(new ItemStack(this, cost), Prediction.SERVER_ONLY);
            tell(player, "cut");
            return InteractionResult.SUCCESS;
        }
        if (length > StickyConfig.SLIMELINE_MAX_SPAN) {
            tell(player, "too_far", StickyConfig.SLIMELINE_MAX_SPAN);
            return InteractionResult.FAIL;
        }
        if (from.hoses().size() >= StickyConfig.SLIMELINE_MAX_HOSES
            || to.hoses().size() >= StickyConfig.SLIMELINE_MAX_HOSES) {
            tell(player, "full", StickyConfig.SLIMELINE_MAX_HOSES);
            return InteractionResult.FAIL;
        }
        if (!free) {
            int have = ContainerHelper.clearOrCountMatchingItems(player.getInventory(), item -> item.is(this), cost,
                true);
            if (have < cost) {
                tell(player, "not_enough", cost);
                return InteractionResult.FAIL;
            }
        }
        // the hand's stack forgets the first pylon before items are taken (it may be among them)
        stack.remove(StickyDataComponents.SLIMELINE_START);
        if (!free)
            ContainerHelper.clearOrCountMatchingItems(player.getInventory(), item -> item.is(this), cost, false);
        SlimelinePylonBlockEntity.connect(from, to);
        tell(player, "connected", Math.round(length), cost);
        return InteractionResult.SUCCESS;
    }

    private static void tell(Player player, String key, Object... args) {
        if (player != null)
            player.sendOverlayMessage(Component.translatable("create_sticky.slimeline." + key, args));
    }
}
