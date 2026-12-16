package io.github.soryyyn.elsewhere.client.ticker;

import com.zurrtum.create.client.content.logistics.AddressEditBox;
import com.zurrtum.create.client.content.logistics.stockTicker.StockKeeperRequestScreen;
import io.github.soryyyn.elsewhere.client.mixin.StockKeeperRequestScreenAccessor;
import io.github.soryyyn.elsewhere.tether.PlayerAddress;
import io.github.soryyyn.elsewhere.ticker.ElsewherePackets;
import io.github.soryyyn.elsewhere.ticker.GulletReach;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * While an order in Create's stock ticker is addressed to the player, the address field shows whether a Gloam Gullet can
 * bring it, or why not. The names come from {@link PlayerSuggestions}.
 */
public final class DeliverToMe {
    private static final int ASK_EVERY = 20;
    /** Room the address field keeps on its right for Create's clipboard icon. */
    private static final int FIELD_ICON = 14;
    private static final int TOOLTIP_WIDTH = 170;
    private static GulletReach.@Nullable Problem last;

    private DeliverToMe() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ElsewherePackets.ReachReply.TYPE, (reply, context) -> last = reply.problem());
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof StockKeeperRequestScreen request) || request.addressBox == null)
                return;
            AddressEditBox address = request.addressBox;
            last = null;
            int[] ticks = {0};
            ScreenEvents.afterTick(request).register(s -> {
                if (ticks[0]++ % ASK_EVERY == 0 && isSelf(address.getValue()))
                    ask(request);
            });
            ScreenEvents.afterExtract(request).register((s, graphics, mouseX, mouseY, delta) -> {
                if (!isSelf(address.getValue()) || last == null)
                    return;
                Font font = Minecraft.getInstance().font;
                Component text = shortText(last);
                int color = last == GulletReach.Problem.NONE ? 0xFF3C7A26 : 0xFFB0412E;
                int nameEnd = address.getX() + 6 + font.width(address.getValue());
                if (address.getX() + address.getWidth() - FIELD_ICON - font.width(text) < nameEnd) {
                    if (last == GulletReach.Problem.NONE)
                        return;
                    text = Component.literal("!");
                }
                int x = address.getX() + address.getWidth() - FIELD_ICON - font.width(text);
                int y = address.getY() + (address.getHeight() - font.lineHeight) / 2 + 1;
                graphics.text(font, text, x, y, color, false);
                if (address.isHovered())
                    graphics.setTooltipForNextFrame(font, font.split(text(last), TOOLTIP_WIDTH), mouseX, mouseY);
            });
        });
    }

    /** What the screen shows now, empty when nothing (for tests). */
    public static String lastText() {
        return last == null ? "" : text(last).getString();
    }

    private static boolean isSelf(String address) {
        String name = PlayerAddress.name(address);
        return name != null && name.equalsIgnoreCase(Minecraft.getInstance().getUser().getName());
    }

    private static void ask(StockKeeperRequestScreen screen) {
        var ticker = ((StockKeeperRequestScreenAccessor) screen).elsewhere$blockEntity();
        if (ticker != null)
            ClientPlayNetworking.send(new ElsewherePackets.ReachRequest(ticker.getBlockPos()));
    }

    /** The key of what it says about {@code problem}; {@code .short} for a few words. */
    public static String key(GulletReach.Problem problem) {
        return "create_elsewhere.reach." + problem.name().toLowerCase(Locale.ROOT);
    }

    private static Component shortText(GulletReach.Problem problem) {
        return Component.translatable(key(problem) + ".short");
    }

    public static Component text(GulletReach.Problem problem) {
        return Component.translatable(key(problem));
    }
}
