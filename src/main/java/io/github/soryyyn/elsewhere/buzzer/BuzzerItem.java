package io.github.soryyyn.elsewhere.buzzer;

import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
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
 * A pager for ordering from Droneports' networks from anywhere, in any world: used on a port it links to it (sneaking:
 * unlinks it), up to {@link #MAX_PORTS}; used in the air it opens the order screen, one stock of all its ports
 * together, whose order the drones of the nearest ports that have it bring to the player.
 */
public class BuzzerItem extends Item {
    public static final int MAX_PORTS = 8;

    public static List<LinkedPort> ports(ItemStack stack) {
        return stack.getOrDefault(ElsewhereDataComponents.LINKED_PORTS, List.of());
    }

    public BuzzerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof DroneportBlockEntity port))
            return super.useOn(context);
        if (!context.getLevel().isClientSide()) {
            ItemStack stack = context.getItemInHand();
            List<LinkedPort> ports = new ArrayList<>(ports(stack));
            LinkedPort link = new LinkedPort(port.globalPos(), port.ownAddress());
            int index = -1;
            for (int i = 0; i < ports.size(); i++)
                if (ports.get(i).pos().equals(link.pos()))
                    index = i;
            Component message;
            if (context.isSecondaryUseActive()) {
                if (index >= 0)
                    ports.remove(index);
                message = index >= 0 ? Component.translatable("create_elsewhere.buzzer.unlinked", describe(link))
                    : Component.translatable("create_elsewhere.buzzer.not_linked_here");
            } else if (index >= 0) {
                ports.set(index, link);
                message = Component.translatable("create_elsewhere.buzzer.already_linked", describe(link));
            } else if (ports.size() >= MAX_PORTS) {
                message = Component.translatable("create_elsewhere.buzzer.full", MAX_PORTS)
                    .withStyle(ChatFormatting.RED);
            } else {
                ports.add(link);
                message = Component.translatable("create_elsewhere.buzzer.linked", describe(link), ports.size());
            }
            if (ports.isEmpty())
                stack.remove(ElsewhereDataComponents.LINKED_PORTS);
            else
                stack.set(ElsewhereDataComponents.LINKED_PORTS, List.copyOf(ports));
            context.getLevel().playSound(null, context.getClickedPos(), SoundEvents.LODESTONE_COMPASS_LOCK, SoundSource.BLOCKS,
                0.8f, context.isSecondaryUseActive() ? 0.8f : 1.4f);
            if (context.getPlayer() != null)
                context.getPlayer().sendOverlayMessage(message);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        List<LinkedPort> ports = ports(player.getItemInHand(hand));
        if (ports.isEmpty()) {
            if (!level.isClientSide())
                player.sendOverlayMessage(Component.translatable("create_elsewhere.buzzer.not_linked")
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
        List<LinkedPort> ports = ports(stack);
        if (ports.isEmpty()) {
            tooltip.accept(Component.translatable("create_elsewhere.buzzer.not_linked").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.accept(Component.translatable("create_elsewhere.buzzer.tooltip").withStyle(ChatFormatting.GRAY));
        for (LinkedPort link : ports)
            tooltip.accept(Component.literal(" ").append(describe(link)));
    }

    /** The port's address, or where it is when it has none. */
    public static Component describe(LinkedPort link) {
        if (!link.name().isBlank())
            return Component.literal(link.name()).withStyle(ChatFormatting.GOLD);
        BlockPos pos = link.pos().pos();
        return Component.translatable("create_elsewhere.buzzer.at", pos.getX(), pos.getY(), pos.getZ());
    }
}
