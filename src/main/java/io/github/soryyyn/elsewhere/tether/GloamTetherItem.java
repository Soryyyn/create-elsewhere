package io.github.soryyyn.elsewhere.tether;

import io.github.soryyyn.elsewhere.gullet.GulletChannel;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Lets the Gloam Gullets on its links bring packages to whoever carries it ({@link TetherDeliveries}). A click on a Gullet
 * adds its link, a click anywhere else opens the order screen ({@link TetherNetwork}), from which the player gets to the
 * page with the links ({@link TetherLinksMenu}).
 */
public class GloamTetherItem extends Item {
    public static final int MAX_LINKS = 6;

    public GloamTetherItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** The links as they are on their page, up to {@link #MAX_LINKS}; some may be empty. */
    static List<GulletChannel> page(ItemStack tether) {
        return tether.getOrDefault(ElsewhereDataComponents.TETHER_LINKS, List.of());
    }

    static void setPage(ItemStack tether, List<GulletChannel> page) {
        if (page.stream().allMatch(GulletChannel::isEmpty))
            tether.remove(ElsewhereDataComponents.TETHER_LINKS);
        else
            tether.set(ElsewhereDataComponents.TETHER_LINKS, List.copyOf(page));
    }

    public static List<GulletChannel> links(ItemStack tether) {
        return page(tether).stream().filter(link -> !link.isEmpty()).distinct().toList();
    }

    /** Adds {@code link} to {@code held}; false if that is no Tether, has it already or has no room for it. */
    public static boolean link(ItemStack held, GulletChannel link) {
        if (!(held.getItem() instanceof GloamTetherItem) || link.isEmpty() || page(held).contains(link))
            return false;
        List<GulletChannel> page = new ArrayList<>(page(held));
        int free = page.indexOf(GulletChannel.NONE);
        if (free >= 0)
            page.set(free, link);
        else if (page.size() < MAX_LINKS)
            page.add(link);
        else
            return false;
        setPage(held, page);
        return true;
    }

    /** The Tether in the player's hand, main hand first, or an empty stack. */
    public static ItemStack held(Player player) {
        for (InteractionHand hand : InteractionHand.values())
            if (player.getItemInHand(hand).getItem() instanceof GloamTetherItem)
                return player.getItemInHand(hand);
        return ItemStack.EMPTY;
    }

    private static List<GulletChannel> carried(Player player) {
        Inventory inventory = player.getInventory();
        List<GulletChannel> links = new ArrayList<>();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++)
            links.addAll(links(inventory.getItem(slot)));
        return links;
    }

    /** Whether {@code player} has a Tether linked to {@code channel} anywhere in their inventory. */
    public static boolean carries(Player player, GulletChannel channel) {
        return carried(player).contains(channel);
    }

    /** Whether {@code player} has linked Tethers, but none to {@code channel}. */
    public static boolean carriesOnlyOthers(Player player, GulletChannel channel) {
        List<GulletChannel> links = carried(player);
        return !links.isEmpty() && !links.contains(channel);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server)
            TetherNetwork.open(server);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
        Consumer<Component> tooltip, TooltipFlag flag) {
        List<GulletChannel> links = links(stack);
        if (links.isEmpty())
            tooltip.accept(Component.translatable("create_elsewhere.tether.no_links.short").withStyle(ChatFormatting.GRAY));
        for (GulletChannel link : links)
            tooltip.accept(name(link.first().getStack()).append(" + ").append(name(link.last().getStack()))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private static MutableComponent name(ItemStack stack) {
        return stack.isEmpty() ? Component.translatable("create_elsewhere.tether.empty_slot")
            : stack.getHoverName().copy();
    }
}
