package io.github.soryyyn.elsewhere.client.gullet;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** One of a row of buttons of which one is on, in the screens of Gloam Gullets and Gloam Siphons. */
public class ModeButton extends AbstractButton {
    private static final Identifier TEXTURE = CreateElsewhere.asResource("textures/gui/gloam_gullet.png");
    private static final int SPRITES_X = 180, ICONS_Y = 20;
    private static final int LABEL = 0xFF8BDCF7, UNUSABLE = 0xFF6A48C4;

    private final AbstractContainerMenu menu;
    private final int icon, id;
    private final BooleanSupplier on, usable;

    /** @param id what {@link AbstractContainerMenu#clickMenuButton} gets when it is pressed */
    public ModeButton(AbstractContainerMenu menu, int x, int y, int icon, int id, Component name, BooleanSupplier on,
        BooleanSupplier usable) {
        super(x, y, 18, 18, name);
        this.menu = menu;
        this.icon = icon;
        this.id = id;
        this.on = on;
        this.usable = usable;
        setTooltip(Tooltip.create(name));
    }

    public static int icon(GulletDirection direction) {
        return direction.ordinal();
    }

    public static int icon(GulletSplit split) {
        return GulletDirection.values().length + split.ordinal();
    }

    @Override
    public void onPress(InputWithModifiers input) {
        if (usable.getAsBoolean())
            Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        active = usable.getAsBoolean();
        int look = !active ? 3 : on.getAsBoolean() ? 2 : isHovered() ? 1 : 0;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX(), getY(), SPRITES_X + 18 * look, 0, 18, 18, 256, 256);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, getX() + 5, getY() + 5, SPRITES_X + 8 * icon, ICONS_Y, 8, 8,
            256, 256, look == 2 ? 0xFFFFFFFF : look == 3 ? UNUSABLE : LABEL);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
