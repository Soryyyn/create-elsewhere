package io.github.soryyyn.sticky.wax;

import io.github.soryyyn.sticky.registry.StickyDataComponents;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A tool used up on copper, such as Quick Ox ({@link PatinaSprayItem}): {@link #USES} uses, filled at a spout
 * (1000 mB). Use it on copper for one block, or sneak for the 3x3 patch facing you; either is one use. The last use
 * leaves the empty container.
 */
public abstract class WaxToolItem extends Item {
    public static final int USES = 50;
    private final Supplier<Item> empty;
    private final int barColor;

    protected WaxToolItem(Properties properties, Supplier<Item> empty, int barColor) {
        super(properties.stacksTo(1).component(StickyDataComponents.TOOL_USES, USES));
        this.empty = empty;
        this.barColor = barColor;
    }

    /** Changes one block; whether it did. */
    protected abstract boolean apply(Level level, BlockPos pos);

    /** Changes a mob (the copper golem); whether it did. */
    protected abstract boolean apply(Player player, InteractionHand hand, LivingEntity entity);

    public static int uses(ItemStack stack) {
        return stack.getOrDefault(StickyDataComponents.TOOL_USES, USES);
    }

    /** One use less, or the empty tin or bottle after the last. */
    public ItemStack useUp(ItemStack stack) {
        int left = uses(stack) - 1;
        if (left <= 0)
            return new ItemStack(empty.get());
        ItemStack used = stack.copy();
        used.set(StickyDataComponents.TOOL_USES, left);
        return used;
    }

    /** The clicked block, or the 3x3 patch around it facing the clicked side. */
    public static List<BlockPos> area(BlockPos center, Direction face, boolean patch) {
        List<BlockPos> area = new ArrayList<>();
        if (!patch) {
            area.add(center);
            return area;
        }
        for (int a = -1; a <= 1; a++)
            for (int b = -1; b <= 1; b++)
                area.add(switch (face.getAxis()) {
                    case X -> center.offset(0, a, b);
                    case Y -> center.offset(a, 0, b);
                    case Z -> center.offset(a, b, 0);
                });
        return area;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        boolean patch = player != null && player.isShiftKeyDown();
        boolean any = false;
        for (BlockPos pos : area(context.getClickedPos(), context.getClickedFace(), patch))
            any |= apply(level, pos);
        if (!any)
            return InteractionResult.PASS;
        if (!level.isClientSide() && player != null && !player.hasInfiniteMaterials())
            player.setItemInHand(context.getHand(), useUp(context.getItemInHand()));
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity,
        InteractionHand hand) {
        if (!apply(player, hand, entity))
            return InteractionResult.PASS;
        if (!player.level().isClientSide() && !player.hasInfiniteMaterials())
            player.setItemInHand(hand, useUp(player.getItemInHand(hand)));
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return uses(stack) < USES;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * uses(stack) / USES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return barColor;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.create_sticky.wax_tool.uses", uses(stack), USES)
            .withStyle(ChatFormatting.GOLD));
    }
}
