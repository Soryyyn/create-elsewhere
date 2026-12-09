package io.github.soryyyn.sticky.client.hive;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.hive.ApiaryInventory;
import io.github.soryyyn.sticky.hive.ApiaryMenu;
import io.github.soryyyn.sticky.hive.HiveUpgrade;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.ticker.StickyPackets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Apiary's screen: the address on top, then its Mechanical Bees and upgrades, the honey, the packages waiting for
 * a bee and what bees brought in. Empty bee and upgrade slots show faintly what goes there.
 */
public class ApiaryScreen extends AbstractContainerScreen<ApiaryMenu> {
    public static final Identifier TEXTURE = CreateSticky.asResource("textures/gui/apiary.png");
    private static final int WIDTH = 176, HEIGHT = 214;
    private static final int HONEY_X = 8, HONEY_Y = 42, HONEY_W = 160, HONEY_H = 8;
    private static final int OUT_X = 80, OUT_Y = 20;
    private static final SpriteId HONEY = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        Identifier.fromNamespaceAndPath("create", "block/honey_still"));
    private static final int LABEL = 0xFF4A3A2A, GHOST = 0x99B89A6A;

    private EditBox address;
    private String sent = "";

    public ApiaryScreen(ApiaryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        inventoryLabelY = ApiaryMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        String current = minecraft.level != null && minecraft.level.getBlockEntity(menu.pos) instanceof ApiaryBlockEntity hive
            ? hive.ownAddress() : "";
        if (address != null)
            current = address.getValue();
        else
            sent = current;
        address = new EditBox(font, leftPos + 52, topPos + 5, 116, 10, Component.translatable("create_sticky.apiary.address"));
        address.setBordered(false);
        address.setTextColor(0xFFFFF3D0);
        address.setMaxLength(64);
        address.setHint(Component.translatable("create_sticky.apiary.address_hint").withStyle(ChatFormatting.GRAY));
        address.setValue(current);
        addRenderableWidget(address);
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
        ClientPlayNetworking.send(new StickyPackets.SetAddress(menu.pos, value));
    }

    // sent before the screen closes: once the server closes the menu it takes no address for it
    @Override
    public void onClose() {
        if (address != null)
            sendAddress();
        super.onClose();
    }

    @Override
    public void removed() {
        if (address != null)
            sendAddress();
        super.removed();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        super.extractBackground(graphics, mx, my, delta);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, WIDTH, HEIGHT, 256, 256);
        honey(graphics);
        // what goes in the empty bee and upgrade slots, faintly
        for (Slot slot : menu.slots) {
            if (slot.hasItem() || slot.index >= ApiaryInventory.WAITING)
                continue;
            HiveUpgrade upgrade = ApiaryInventory.upgradeSlot(slot.index);
            ItemStack ghost = new ItemStack(upgrade != null ? upgrade.item() : StickyItems.MECHANICAL_BEE);
            int x = leftPos + slot.x, y = topPos + slot.y;
            graphics.item(ghost, x, y);
            graphics.fill(x, y, x + 16, y + 16, GHOST);
        }
    }

    /** The honey: Create's honey itself, moving, filled from the left. */
    private void honey(GuiGraphicsExtractor graphics) {
        int capacity = menu.capacityMb();
        int filled = capacity <= 0 ? 0 : Math.round(HONEY_W * Math.min(1f, menu.honeyMb() / (float) capacity));
        if (filled <= 0)
            return;
        int x0 = leftPos + HONEY_X, y0 = topPos + HONEY_Y;
        TextureAtlasSprite fluid = graphics.getSprite(HONEY);
        graphics.enableScissor(x0, y0, x0 + filled, y0 + HONEY_H);
        for (int x = x0; x < x0 + filled; x += 16)
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, fluid, x, y0 - 4, 16, 16);
        graphics.disableScissor();
        graphics.fill(x0, y0, x0 + filled, y0 + 1, 0x80FFF6D0);
        graphics.fill(x0, y0 + HONEY_H - 2, x0 + filled, y0 + HONEY_H, 0x40501800);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mx, int my) {
        graphics.text(font, title, titleLabelX, titleLabelY, LABEL, false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL, false);
        graphics.text(font, Component.translatable("create_sticky.apiary.waiting"), 8, ApiaryMenu.WAITING_Y - 10, LABEL,
            false);
        graphics.text(font, Component.translatable("create_sticky.apiary.arrived"), 8, ApiaryMenu.ARRIVED_Y - 10, LABEL,
            false);
        if (menu.beesOut() > 0) {
            Component out = Component.translatable("create_sticky.apiary.out_short", menu.beesOut());
            graphics.text(font, out, OUT_X + (32 - font.width(out)) / 2, OUT_Y + 4, LABEL, false);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mx, int my) {
        super.extractTooltip(graphics, mx, my);
        List<Component> lines = new ArrayList<>();
        if (isHovering(HONEY_X - 1, HONEY_Y - 1, HONEY_W + 2, HONEY_H + 2, mx, my))
            lines.add(Component.translatable("create_sticky.goggles.honey", menu.honeyMb(), menu.capacityMb()));
        else if (menu.beesOut() > 0 && isHovering(OUT_X, OUT_Y, 32, 16, mx, my))
            lines.add(Component.translatable("create_sticky.goggles.bees_out", menu.beesOut()));
        else if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()
            && hoveredSlot.index < ApiaryInventory.WAITING) {
            HiveUpgrade upgrade = ApiaryInventory.upgradeSlot(hoveredSlot.index);
            lines.add(upgrade != null ? upgrade.displayName()
                : Component.translatable("item.create_sticky.mechanical_bee"));
            lines.add(Component.translatable(upgrade != null ? "create_sticky.apiary.upgrade_slot." + upgrade.getSerializedName()
                : "create_sticky.apiary.bee_slot").withStyle(ChatFormatting.GRAY));
        } else if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()
            && ApiaryInventory.isWaiting(hoveredSlot.index))
            lines.add(Component.translatable("create_sticky.apiary.waiting_slot").withStyle(ChatFormatting.GRAY));
        if (!lines.isEmpty())
            graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mx, my);
    }
}
