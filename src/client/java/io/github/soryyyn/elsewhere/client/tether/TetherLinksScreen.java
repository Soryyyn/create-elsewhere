package io.github.soryyyn.elsewhere.client.tether;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.LinkMenu;
import io.github.soryyyn.elsewhere.tether.TetherLinksMenu;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** A Gloam Tether's links page: the two items of every Gullet link that reaches the player. */
public class TetherLinksScreen extends AbstractContainerScreen<TetherLinksMenu> {
    private static final Identifier TEXTURE = CreateElsewhere.asResource("textures/gui/gloam_tether_links.png");
    private static final int WIDTH = 178, HEIGHT = TetherLinksMenu.INVENTORY_Y + 82, LABEL_Y = 25;

    public TetherLinksScreen(TetherLinksMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        titleLabelX = 10;
        titleLabelY = 8;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new TetherButton(leftPos + TetherScreen.TURN_X, topPos + TetherScreen.TURN_Y, false));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        super.extractBackground(graphics, mx, my, delta);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, WIDTH, HEIGHT, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mx, int my) {
        graphics.text(font, title, titleLabelX, titleLabelY, TetherScreen.TITLE, false);
        graphics.text(font, Component.translatable("create_elsewhere.tether.links"), titleLabelX, LABEL_Y,
            TetherScreen.LABEL, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mx, int my) {
        super.extractTooltip(graphics, mx, my);
        if (hoveredSlot != null && LinkMenu.isLink(hoveredSlot) && !hoveredSlot.hasItem())
            graphics.setTooltipForNextFrame(font, List.of(Component.translatable("create_elsewhere.gullet.link"),
                Component.translatable("create_elsewhere.tether.tip.items").withStyle(ChatFormatting.GRAY),
                Component.translatable("create_elsewhere.tether.tip.click").withStyle(ChatFormatting.GRAY)),
                Optional.empty(), mx, my);
    }
}
