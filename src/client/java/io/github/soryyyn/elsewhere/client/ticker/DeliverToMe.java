package io.github.soryyyn.elsewhere.client.ticker;

import com.zurrtum.create.client.content.logistics.AddressEditBox;
import com.zurrtum.create.client.content.logistics.stockTicker.StockKeeperRequestScreen;
import io.github.soryyyn.elsewhere.client.mixin.StockKeeperRequestScreenAccessor;
import io.github.soryyyn.elsewhere.flight.DroneRoutes;
import io.github.soryyyn.elsewhere.flight.FlightTimes;
import io.github.soryyyn.elsewhere.ticker.PortEta;
import io.github.soryyyn.elsewhere.ticker.ElsewherePackets;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A "to me" button beside the address field of Create's stock ticker request screen: it addresses the order to the
 * player, so a drone from a Droneport next to the network's packagers brings it. While the address names the
 * player, the screen shows how long the drone takes, or why no drone can come.
 */
public final class DeliverToMe {
    private static final int ASK_EVERY = 20;
    /** Room the address field keeps on its right for Create's clipboard icon. */
    private static final int FIELD_ICON = 14;
    private static ElsewherePackets.@Nullable EtaReply last;

    private DeliverToMe() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ElsewherePackets.EtaReply.TYPE, (reply, context) -> last = reply);
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof StockKeeperRequestScreen request) || request.addressBox == null)
                return;
            AddressEditBox address = request.addressBox;
            String self = DroneRoutes.playerAddress(client.getUser().getName());
            Button button = Button.builder(Component.literal("@"), b -> {
                    address.setValue(self);
                    ask(request);
                })
                .bounds(address.getX() - 16, address.getY() - 2, 12, 12)
                .tooltip(Tooltip.create(Component.translatable("create_elsewhere.ticker.to_me")))
                .build();
            Screens.getWidgets(request).add(button);
            last = null;
            int[] ticks = {0};
            ScreenEvents.afterTick(request).register(s -> {
                if (ticks[0]++ % ASK_EVERY == 0 && isSelf(address.getValue()))
                    ask(request);
                Component hint = Component.translatable("create_elsewhere.ticker.to_me");
                if (isSelf(address.getValue()) && last != null)
                    hint = hint.copy().append("\n").append(text(last));
                button.setTooltip(Tooltip.create(hint));
            });
            // short, inside the address field after the name; the full sentence is the button's tooltip
            ScreenEvents.afterExtract(request).register((s, graphics, mouseX, mouseY, delta) -> {
                if (!isSelf(address.getValue()) || last == null)
                    return;
                Font font = Minecraft.getInstance().font;
                Component text = shortText(last);
                int color = last.problem() == PortEta.Problem.NONE ? 0xFF3C7A26 : 0xFFB0412E;
                int nameEnd = address.getX() + 6 + font.width(address.getValue());
                // too long to fit after the name: a "!" for a problem (the tooltip says what), nothing for a time
                if (address.getX() + address.getWidth() - FIELD_ICON - font.width(text) < nameEnd) {
                    if (last.problem() == PortEta.Problem.NONE)
                        return;
                    text = Component.literal("!");
                }
                int x = address.getX() + address.getWidth() - FIELD_ICON - font.width(text);
                int y = address.getY() + (address.getHeight() - font.lineHeight) / 2 + 1;
                graphics.text(font, text, x, y, color, false);
            });
        });
    }

    /** What the screen shows now, empty when nothing (for tests). */
    public static String lastText() {
        return last == null ? "" : text(last).getString();
    }

    private static boolean isSelf(String address) {
        String name = DroneRoutes.playerName(address);
        return name != null && name.equalsIgnoreCase(Minecraft.getInstance().getUser().getName());
    }

    private static void ask(StockKeeperRequestScreen screen) {
        var ticker = ((StockKeeperRequestScreenAccessor) screen).elsewhere$blockEntity();
        if (ticker != null)
            ClientPlayNetworking.send(new ElsewherePackets.EtaRequest(ticker.getBlockPos()));
    }

    public static Component shortText(ElsewherePackets.EtaReply reply) {
        return switch (reply.problem()) {
            case NONE -> Component.translatable("create_elsewhere.ticker.eta_short", FlightTimes.format(reply.seconds()));
            case NO_WAX -> Component.translatable("create_elsewhere.ticker.no_wax_short");
            case NO_DRONE -> Component.translatable("create_elsewhere.ticker.no_drone_short");
            case HATCH_BLOCKED -> Component.translatable("create_elsewhere.ticker.hatch_blocked_short");
            case NO_MODULE -> Component.translatable("create_elsewhere.ticker.no_module_short",
                Component.translatable("create_elsewhere.module." + reply.needed().getSerializedName() + ".short"));
            case NO_PORT -> Component.translatable("create_elsewhere.ticker.no_port_short");
        };
    }

    public static Component text(ElsewherePackets.EtaReply reply) {
        return switch (reply.problem()) {
            case NONE -> Component.translatable("create_elsewhere.ticker.eta", FlightTimes.format(reply.seconds()));
            case NO_WAX -> Component.translatable("create_elsewhere.ticker.no_wax");
            case NO_DRONE -> Component.translatable("create_elsewhere.ticker.no_drone");
            case HATCH_BLOCKED -> Component.translatable("create_elsewhere.ticker.hatch_blocked");
            case NO_MODULE -> Component.translatable("create_elsewhere.ticker.no_module", reply.needed().displayName());
            case NO_PORT -> Component.translatable("create_elsewhere.ticker.no_port");
        };
    }
}
