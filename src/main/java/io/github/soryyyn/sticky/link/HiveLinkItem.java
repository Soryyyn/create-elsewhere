package io.github.soryyyn.sticky.link;

import io.github.soryyyn.sticky.hive.MechanicalHiveBlockEntity;
import net.minecraft.core.GlobalPos;
import io.github.soryyyn.sticky.hive.HiveDirectory;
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
 * Orders from Mechanical Hives' networks from anywhere: used on a hive it links to it (sneaking: unlinks it), used in
 * the air it opens the order screen of its hives, whose order a bee of the chosen hive brings to the player.
 */
public class HiveLinkItem extends Item {
    public static final int MAX_HIVES = 8;

    public static List<LinkedHive> hives(ItemStack stack) {
        return stack.getOrDefault(StickyDataComponents.LINKED_HIVES, List.of());
    }

    public HiveLinkItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof MechanicalHiveBlockEntity part))
            return super.useOn(context);
        MechanicalHiveBlockEntity hive = part.getControllerBE();
        if (hive == null)
            return InteractionResult.PASS;
        if (!context.getLevel().isClientSide()) {
            ItemStack stack = context.getItemInHand();
            List<LinkedHive> hives = new ArrayList<>(hives(stack));
            LinkedHive link = new LinkedHive(hive.globalPos(), hive.ownAddress());
            // a hive carried here since it was linked (Carry On) is the same hive: its link moves along
            HiveDirectory directory = context.getLevel().getServer() == null ? null
                : HiveDirectory.get(context.getLevel().getServer());
            int index = -1;
            for (int i = 0; i < hives.size(); i++) {
                GlobalPos linked = hives.get(i).pos();
                if (linked.equals(link.pos()) || (directory != null && directory.current(linked).equals(link.pos())))
                    index = i;
            }
            Component message;
            if (context.isSecondaryUseActive()) {
                if (index >= 0)
                    hives.remove(index);
                message = index >= 0 ? Component.translatable("create_sticky.hive_link.unlinked", describe(link))
                    : Component.translatable("create_sticky.hive_link.not_linked_here");
            } else if (index >= 0) {
                hives.set(index, link);
                message = Component.translatable("create_sticky.hive_link.already_linked", describe(link));
            } else if (hives.size() >= MAX_HIVES) {
                message = Component.translatable("create_sticky.hive_link.full", MAX_HIVES)
                    .withStyle(ChatFormatting.RED);
            } else {
                hives.add(link);
                message = Component.translatable("create_sticky.hive_link.linked", describe(link), hives.size());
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
                player.sendOverlayMessage(Component.translatable("create_sticky.hive_link.not_linked")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer server)
            HiveLinkNetwork.open(server, hives.getFirst());
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        List<LinkedHive> hives = hives(stack);
        if (hives.isEmpty()) {
            tooltip.accept(Component.translatable("create_sticky.hive_link.not_linked").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.accept(Component.translatable("create_sticky.hive_link.tooltip").withStyle(ChatFormatting.GRAY));
        for (LinkedHive link : hives)
            tooltip.accept(Component.literal(" ").append(describe(link)));
    }

    /** The hive's address, or where it is when it has none. */
    public static Component describe(LinkedHive link) {
        if (!link.name().isBlank())
            return Component.literal(link.name()).withStyle(ChatFormatting.GOLD);
        BlockPos pos = link.pos().pos();
        return Component.translatable("create_sticky.hive_link.at", pos.getX(), pos.getY(), pos.getZ());
    }
}
