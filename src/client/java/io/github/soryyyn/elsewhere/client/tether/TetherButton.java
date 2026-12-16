package io.github.soryyyn.elsewhere.client.tether;

import io.github.soryyyn.elsewhere.tether.TetherNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

/** Turns between the Gloam Tether's order screen and its links page. */
final class TetherButton extends AbstractButton {
    private static final int SIZE = 18, ICON = 8, ICONS_Y = 20;
    static final int SPRITES_X = 180;

    private final boolean toLinks;

    TetherButton(int x, int y, boolean toLinks) {
        super(x, y, SIZE, SIZE, Component.translatable(toLinks ? "create_elsewhere.tether.links"
            : "create_elsewhere.tether.order"));
        this.toLinks = toLinks;
        setTooltip(Tooltip.create(getMessage()));
    }

    @Override
    public void onPress(InputWithModifiers input) {
        ClientPlayNetworking.send(new TetherNetwork.Turn(toLinks));
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TetherScreen.TEXTURE, getX(), getY(),
            SPRITES_X + (isHovered() ? SIZE : 0), 0, SIZE, SIZE, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TetherScreen.TEXTURE, getX() + 5, getY() + 5,
            SPRITES_X + (toLinks ? 0 : ICON), ICONS_Y, ICON, ICON, 256, 256);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
