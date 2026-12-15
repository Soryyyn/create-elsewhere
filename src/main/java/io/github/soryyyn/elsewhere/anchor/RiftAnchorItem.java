package io.github.soryyyn.elsewhere.anchor;

import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import io.github.soryyyn.elsewhere.rift.RiftChannel;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Lets the Gloam Rifts on its frequency bring packages to whoever carries it ({@link RiftDeliveries}). Used on a Rift it
 * takes over that Rift's frequency, sneaking it forgets it, and used in the air it opens the order screen
 * ({@link AnchorNetwork}).
 */
public class RiftAnchorItem extends Item {
    public RiftAnchorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static RiftChannel channel(ItemStack anchor) {
        return anchor.getOrDefault(ElsewhereDataComponents.RIFT_CHANNEL, RiftChannel.NONE);
    }

    /** Whether {@code player} has an Anchor on {@code channel} anywhere in their inventory. */
    public static boolean carries(Player player, RiftChannel channel) {
        if (channel.isEmpty())
            return false;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++)
            if (channel(inventory.getItem(slot)).equals(channel))
                return true;
        return false;
    }

    /** Whether {@code player} has Anchors, but only on other frequencies than {@code channel}. */
    public static boolean carriesOnlyOthers(Player player, RiftChannel channel) {
        Inventory inventory = player.getInventory();
        boolean others = false;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            RiftChannel carried = channel(inventory.getItem(slot));
            if (carried.equals(channel))
                return false;
            others |= !carried.isEmpty();
        }
        return others;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (player == null)
            return InteractionResult.PASS;
        if (player.isSecondaryUseActive())
            return clear(context.getLevel(), player, context.getItemInHand());
        GloamRiftBlockEntity rift = GloamRiftBlockEntity.at(context.getLevel(), pos);
        if (rift == null)
            return super.useOn(context);
        if (!context.getLevel().isClientSide()) {
            RiftChannel channel = rift.channel();
            if (channel.isEmpty())
                player.sendOverlayMessage(Component.translatable("create_elsewhere.anchor.rift_without_frequency")
                    .withStyle(ChatFormatting.RED));
            else {
                context.getItemInHand().set(ElsewhereDataComponents.RIFT_CHANNEL, channel);
                player.sendOverlayMessage(Component.translatable("create_elsewhere.anchor.tuned", describe(channel)));
                context.getLevel().playSound(null, pos, SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.8f, 0.8f);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack anchor = player.getItemInHand(hand);
        if (player.isSecondaryUseActive())
            return clear(level, player, anchor);
        if (channel(anchor).isEmpty()) {
            if (!level.isClientSide())
                player.sendOverlayMessage(Component.translatable("create_elsewhere.anchor.no_frequency")
                    .withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        if (player instanceof ServerPlayer server)
            AnchorNetwork.open(server);
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult clear(Level level, Player player, ItemStack anchor) {
        if (channel(anchor).isEmpty())
            return InteractionResult.PASS;
        if (!level.isClientSide()) {
            anchor.remove(ElsewhereDataComponents.RIFT_CHANNEL);
            player.sendOverlayMessage(Component.translatable("create_elsewhere.anchor.cleared"));
            level.playSound(null, player.blockPosition(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.PLAYERS, 0.8f, 0.5f);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        RiftChannel channel = channel(stack);
        tooltip.accept((channel.isEmpty() ? Component.translatable("create_elsewhere.anchor.no_frequency")
            : Component.translatable("create_elsewhere.anchor.frequency", describe(channel)))
            .withStyle(ChatFormatting.GRAY));
    }

    private static Component describe(RiftChannel channel) {
        return name(channel.first().getStack()).append(" + ").append(name(channel.last().getStack()))
            .withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    private static MutableComponent name(ItemStack stack) {
        return stack.isEmpty() ? Component.translatable("create_elsewhere.anchor.empty_slot")
            : stack.getHoverName().copy();
    }
}
