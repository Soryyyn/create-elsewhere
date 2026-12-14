package io.github.soryyyn.elsewhere.client.droneport;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.droneport.DroneportInventory;
import io.github.soryyyn.elsewhere.droneport.DroneportMenu;
import io.github.soryyyn.elsewhere.droneport.PortModule;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.ticker.ElsewherePackets;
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
 * The Droneport's screen: the address on top, then its Wax Drones and modules, the wax, the packages waiting for
 * a drone and what drones brought in. Empty drone and module slots show faintly what goes there.
 */
public class DroneportScreen extends AbstractContainerScreen<DroneportMenu> {
    public static final Identifier TEXTURE = CreateElsewhere.asResource("textures/gui/droneport.png");
    private static final int WIDTH = 176, HEIGHT = 214;
    private static final int WAX_X = 8, WAX_Y = 42, WAX_W = 160, WAX_H = 8;
    private static final int OUT_X = 80, OUT_Y = 20;
    private static final SpriteId WAX = new SpriteId(TextureAtlas.LOCATION_BLOCKS,
        Identifier.fromNamespaceAndPath("create", "block/honey_still_molten_wax"));
    private static final int LABEL = 0xFF4A3A2A, GHOST = 0x99B89A6A, BLOCKED = 0xFFB0412E;

    private EditBox address;
    private String sent = "";

    public DroneportScreen(DroneportMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        inventoryLabelY = DroneportMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        String current = minecraft.level != null && minecraft.level.getBlockEntity(menu.pos) instanceof DroneportBlockEntity port
            ? port.ownAddress() : "";
        if (address != null)
            current = address.getValue();
        else
            sent = current;
        address = new EditBox(font, leftPos + 52, topPos + 5, 116, 10, Component.translatable("create_elsewhere.droneport.address"));
        address.setBordered(false);
        address.setTextColor(0xFFFFF3D0);
        address.setMaxLength(64);
        address.setHint(Component.translatable("create_elsewhere.droneport.address_hint").withStyle(ChatFormatting.GRAY));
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
        ClientPlayNetworking.send(new ElsewherePackets.SetAddress(menu.pos, value));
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
        wax(graphics);
        // what goes in the empty drone and module slots, faintly
        for (Slot slot : menu.slots) {
            if (slot.hasItem() || slot.index >= DroneportInventory.WAITING)
                continue;
            PortModule module = DroneportInventory.moduleSlot(slot.index);
            ItemStack ghost = new ItemStack(module != null ? module.item() : ElsewhereItems.WAX_DRONE);
            int x = leftPos + slot.x, y = topPos + slot.y;
            graphics.item(ghost, x, y);
            graphics.fill(x, y, x + 16, y + 16, GHOST);
        }
    }

    /** The wax: Molten Wax itself, moving, filled from the left. */
    private void wax(GuiGraphicsExtractor graphics) {
        int capacity = menu.capacityMb();
        int filled = capacity <= 0 ? 0 : Math.round(WAX_W * Math.min(1f, menu.waxMb() / (float) capacity));
        if (filled <= 0)
            return;
        int x0 = leftPos + WAX_X, y0 = topPos + WAX_Y;
        TextureAtlasSprite fluid = graphics.getSprite(WAX);
        graphics.enableScissor(x0, y0, x0 + filled, y0 + WAX_H);
        for (int x = x0; x < x0 + filled; x += 16)
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, fluid, x, y0 - 4, 16, 16);
        graphics.disableScissor();
        graphics.fill(x0, y0, x0 + filled, y0 + 1, 0x80FFF6D0);
        graphics.fill(x0, y0 + WAX_H - 2, x0 + filled, y0 + WAX_H, 0x40501800);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mx, int my) {
        graphics.text(font, title, titleLabelX, titleLabelY, LABEL, false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL, false);
        graphics.text(font, Component.translatable("create_elsewhere.droneport.waiting"), 8, DroneportMenu.WAITING_Y - 10, LABEL,
            false);
        graphics.text(font, Component.translatable("create_elsewhere.droneport.arrived"), 8, DroneportMenu.ARRIVED_Y - 10, LABEL,
            false);
        if (menu.hatchBlocked()) {
            Component blocked = Component.translatable("create_elsewhere.droneport.hatch_blocked");
            graphics.text(font, blocked, imageWidth - 8 - font.width(blocked), DroneportMenu.WAITING_Y - 10, BLOCKED,
                false);
        }
        if (menu.dronesOut() > 0) {
            Component out = Component.translatable("create_elsewhere.droneport.out_short", menu.dronesOut());
            graphics.text(font, out, OUT_X + (32 - font.width(out)) / 2, OUT_Y + 4, LABEL, false);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mx, int my) {
        super.extractTooltip(graphics, mx, my);
        List<Component> lines = new ArrayList<>();
        if (isHovering(WAX_X - 1, WAX_Y - 1, WAX_W + 2, WAX_H + 2, mx, my))
            lines.add(Component.translatable("create_elsewhere.goggles.wax", menu.waxMb(), menu.capacityMb()));
        else if (menu.dronesOut() > 0 && isHovering(OUT_X, OUT_Y, 32, 16, mx, my))
            lines.add(Component.translatable("create_elsewhere.goggles.drones_out", menu.dronesOut()));
        else if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()
            && hoveredSlot.index < DroneportInventory.WAITING) {
            PortModule module = DroneportInventory.moduleSlot(hoveredSlot.index);
            lines.add(module != null ? module.displayName()
                : Component.translatable("item.create_elsewhere.wax_drone"));
            lines.add(Component.translatable(module != null ? "create_elsewhere.droneport.module_slot." + module.getSerializedName()
                : "create_elsewhere.droneport.drone_slot").withStyle(ChatFormatting.GRAY));
        } else if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()
            && DroneportInventory.isWaiting(hoveredSlot.index))
            lines.add(Component.translatable("create_elsewhere.droneport.waiting_slot").withStyle(ChatFormatting.GRAY));
        if (!lines.isEmpty())
            graphics.setTooltipForNextFrame(font, lines, Optional.empty(), mx, my);
    }
}
