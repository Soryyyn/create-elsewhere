package io.github.soryyyn.elsewhere.client.gullet;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity.Status;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.gullet.GulletMenu;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import io.github.soryyyn.elsewhere.ticker.ElsewherePackets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/**
 * A Gloam Gullet's screen: its address on top, then the two items it is linked by, which way it works and who gets the
 * packages, and below what waits and what arrived.
 */
public class GulletScreen extends AbstractContainerScreen<GulletMenu> {
    private static final Identifier TEXTURE = CreateElsewhere.asResource("textures/gui/gloam_gullet.png");
    private static final int WIDTH = 178, HEIGHT = 216;
    private static final int ADDRESS_Y = 21, LABEL_Y = 35, BUTTON_Y = 44, DIRECTION_X = 56, SPLIT_X = 114;
    private static final int SPRITES_X = 180, ICONS_Y = 20;
    private static final int TITLE = 0xFF9B7BEF, LABEL = 0xFF8A82A0, FAINT = 0xFF55505F;
    /** From the left, not in the order of {@link GulletDirection}. */
    private static final GulletDirection[] DIRECTIONS =
        {GulletDirection.SEND, GulletDirection.RECEIVE, GulletDirection.BOTH};

    private EditBox address;
    private String sent = "";

    public GulletScreen(GulletMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        titleLabelX = 10;
        titleLabelY = 8;
    }

    private @Nullable GloamGulletBlockEntity gullet() {
        return minecraft.level != null && minecraft.level.getBlockEntity(menu.pos) instanceof GloamGulletBlockEntity gullet
            ? gullet : null;
    }

    private GulletDirection direction() {
        GloamGulletBlockEntity gullet = gullet();
        return gullet == null ? GulletDirection.BOTH : gullet.direction();
    }

    private boolean linked() {
        return menu.slots.stream().anyMatch(slot -> GulletMenu.isLink(slot) && slot.hasItem());
    }

    @Override
    protected void init() {
        super.init();
        GloamGulletBlockEntity gullet = gullet();
        String current = address != null ? address.getValue() : gullet == null ? "" : gullet.address();
        if (address == null)
            sent = current;
        address = new EditBox(font, leftPos + 15, topPos + ADDRESS_Y, WIDTH - 30, 10,
            Component.translatable("create_elsewhere.gullet.address"));
        address.setBordered(false);
        address.setTextColor(0xFFFFFFFF);
        address.setMaxLength(GloamGulletBlockEntity.MAX_ADDRESS);
        address.setValue(current);
        addRenderableWidget(address);
        for (int i = 0; i < DIRECTIONS.length; i++) {
            GulletDirection direction = DIRECTIONS[i];
            addRenderableWidget(new ModeButton(DIRECTION_X + 18 * i, direction.ordinal(),
                GulletMenu.DIRECTION_BUTTONS + direction.ordinal(), GulletNames.of(direction),
                () -> direction() == direction, () -> true));
        }
        for (GulletSplit split : GulletSplit.values())
            addRenderableWidget(new ModeButton(SPLIT_X + 18 * split.ordinal(), DIRECTIONS.length + split.ordinal(),
                GulletMenu.SPLIT_BUTTONS + split.ordinal(), GulletNames.of(split),
                () -> gullet() != null && gullet().split() == split, () -> direction().sends()));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        boolean receives = direction().receives();
        address.setVisible(receives);
        if (!receives)
            address.setFocused(false);
        address.setHint(Component.translatable(linked() ? "create_elsewhere.gullet.address_optional"
            : "create_elsewhere.gullet.address_needed").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (address.isFocused()) {
            if (event.isConfirmation()) {
                sendAddress();
                address.setFocused(false);
                return true;
            }
            // typing in the address doesn't close the screen (E) or drop items (Q)
            if (!event.isEscape())
                return address.keyPressed(event) || address.canConsumeInput();
        }
        return super.keyPressed(event);
    }

    private void sendAddress() {
        String value = address.getValue().trim();
        if (value.equals(sent))
            return;
        sent = value;
        ClientPlayNetworking.send(new ElsewherePackets.SetAddress(menu.pos, value));
    }

    // sent before the screen closes: once the server closes the menu it takes no address for it
    @Override
    public void onClose() {
        sendAddress();
        super.onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        super.extractBackground(graphics, mx, my, delta);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, WIDTH, HEIGHT, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mx, int my) {
        graphics.text(font, title, titleLabelX, titleLabelY, TITLE, false);
        GloamGulletBlockEntity gullet = gullet();
        if (gullet != null && gullet.status() != Status.IDLE) {
            Component status = brief(gullet.status());
            graphics.text(font, status, statusX(status), titleLabelY, 0xFFFFFFFF, false);
        }
        if (!direction().receives())
            graphics.text(font, Component.translatable("create_elsewhere.gullet.address_unused"), 15, ADDRESS_Y, FAINT,
                false);
        label(graphics, "link", 10, LABEL_Y, LABEL);
        label(graphics, "mode", DIRECTION_X, LABEL_Y, LABEL);
        label(graphics, "split", SPLIT_X, LABEL_Y, direction().sends() ? LABEL : FAINT);
        label(graphics, "to_send", GulletMenu.LEFT, GulletMenu.WAITING_Y - 10, LABEL);
        label(graphics, "arrived", GulletMenu.LEFT, GulletMenu.ARRIVED_Y - 10, LABEL);
    }

    private void label(GuiGraphicsExtractor graphics, String key, int x, int y, int colour) {
        graphics.text(font, Component.translatable("create_elsewhere.gullet." + key), x, y, colour, false);
    }

    private static Component brief(Status status) {
        return GulletNames.brief(status).withStyle(GulletNames.colour(status));
    }

    private int statusX(Component status) {
        return WIDTH - 10 - font.width(status);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mx, int my) {
        super.extractTooltip(graphics, mx, my);
        GloamGulletBlockEntity gullet = gullet();
        List<Component> lines = new ArrayList<>();
        if (gullet != null && gullet.status() != Status.IDLE) {
            int x = statusX(brief(gullet.status()));
            if (isHovering(x, titleLabelY, WIDTH - 10 - x, 8, mx, my))
                lines.add(GulletNames.status(gullet).withStyle(GulletNames.colour(gullet.status())));
        }
        if (address.isVisible() && address.isHovered() && !address.isFocused()) {
            lines.add(Component.translatable("create_elsewhere.gullet.address"));
            lines.add(tip(linked() ? "address.linked" : "address.open"));
            lines.add(tip("address.postbox"));
        }
        if (hoveredSlot != null && GulletMenu.isLink(hoveredSlot) && !hoveredSlot.hasItem()) {
            lines.add(Component.translatable("create_elsewhere.gullet.link"));
            lines.add(tip("link.items"));
            lines.add(tip("link.empty"));
        }
        if (!lines.isEmpty())
            graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mx, my);
    }

    private static Component tip(String key) {
        return Component.translatable("create_elsewhere.gullet.tip." + key).withStyle(ChatFormatting.GRAY);
    }

    /** One of a row of which one is on. */
    private class ModeButton extends AbstractButton {
        private final int icon, id;
        private final BooleanSupplier on, usable;

        ModeButton(int x, int icon, int id, Component name, BooleanSupplier on, BooleanSupplier usable) {
            super(GulletScreen.this.leftPos + x, GulletScreen.this.topPos + BUTTON_Y, 18, 18, name);
            this.icon = icon;
            this.id = id;
            this.on = on;
            this.usable = usable;
            setTooltip(Tooltip.create(name));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            if (usable.getAsBoolean())
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
            active = usable.getAsBoolean();
            int look = !active ? 3 : on.getAsBoolean() ? 2 : isHovered() ? 1 : 0;
            graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX(), getY(), SPRITES_X + 18 * look, 0, 18, 18, 256,
                256);
            graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX() + 5, getY() + 5, SPRITES_X + 8 * icon, ICONS_Y, 8,
                8, 256, 256, look == 2 ? 0xFFFFFFFF : look == 3 ? FAINT : 0xFF9A93A8);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
