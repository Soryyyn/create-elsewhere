package io.github.soryyyn.sticky.buzzer;

import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A pager for ordering from Apiaries' networks from anywhere, in any world: used on a hive it links to it (sneaking:
 * unlinks it), up to {@link #MAX_HIVES}; used in the air it opens the order screen, one stock of all its hives
 * together, whose order the bees of the nearest hives that have it bring to the player.
 */
public class BuzzerItem extends Item {
    public static final int MAX_HIVES = 8;

    public static List<LinkedHive> hives(ItemStack stack) {
        return stack.getOrDefault(StickyDataComponents.LINKED_HIVES, List.of());
    }

    public BuzzerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof ApiaryBlockEntity hive))
            return super.useOn(context);
        if (!context.getLevel().isClientSide()) {
            ItemStack stack = context.getItemInHand();
            List<LinkedHive> hives = new ArrayList<>(hives(stack));
            LinkedHive link = new LinkedHive(hive.globalPos(), hive.ownAddress());
            int index = -1;
            for (int i = 0; i < hives.size(); i++)
                if (hives.get(i).pos().equals(link.pos()))
                    index = i;
            Component message;
            if (context.isSecondaryUseActive()) {
                if (index >= 0)
                    hives.remove(index);
                message = index >= 0 ? Component.translatable("create_sticky.buzzer.unlinked", describe(link))
                    : Component.translatable("create_sticky.buzzer.not_linked_here");
            } else if (index >= 0) {
                hives.set(index, link);
                message = Component.translatable("create_sticky.buzzer.already_linked", describe(link));
            } else if (hives.size() >= MAX_HIVES) {
                message = Component.translatable("create_sticky.buzzer.full", MAX_HIVES)
                    .withStyle(ChatFormatting.RED);
            } else {
                hives.add(link);
                message = Component.translatable("create_sticky.buzzer.linked", describe(link), hives.size());
            }
            if (hives.isEmpty())
                stack.remove(StickyDataComponents.LINKED_HIVES);
            else
                stack.set(StickyDataComponents.LINKED_HIVES, List.copyOf(hives));
            context.getLevel().playSound(null, context.getClickedPos(), SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS,
                0.8f, context.isSecondaryUseActive() ? 0.8f : 1.4f);
            if (context.getPlayer() != null)
                context.getPlayer().sendOverlayMessage(message);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        List<LinkedHive> hives = hives(player.getItemInHand(hand));
        if (hives.isEmpty()) {
            if (!level.isClientSide())
                player.sendOverlayMessage(Component.translatable("create_sticky.buzzer.not_linked")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer server)
            BuzzerNetwork.open(server);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        List<LinkedHive> hives = hives(stack);
        if (hives.isEmpty()) {
            tooltip.accept(Component.translatable("create_sticky.buzzer.not_linked").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.accept(Component.translatable("create_sticky.buzzer.tooltip").withStyle(ChatFormatting.GRAY));
        for (LinkedHive link : hives)
            tooltip.accept(Component.literal(" ").append(describe(link)));
    }

    /** The hive's address, or where it is when it has none. */
    public static Component describe(LinkedHive link) {
        if (!link.name().isBlank())
            return Component.literal(link.name()).withStyle(ChatFormatting.GOLD);
        BlockPos pos = link.pos().pos();
        return Component.translatable("create_sticky.buzzer.at", pos.getX(), pos.getY(), pos.getZ());
    }
}
