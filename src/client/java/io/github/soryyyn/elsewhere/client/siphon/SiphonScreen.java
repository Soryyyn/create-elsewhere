package io.github.soryyyn.elsewhere.client.siphon;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.gullet.GulletNames;
import io.github.soryyyn.elsewhere.client.gullet.ModeButton;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import io.github.soryyyn.elsewhere.gullet.LinkMenu;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity.Status;
import io.github.soryyyn.elsewhere.siphon.SiphonMenu;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import org.jspecify.annotations.Nullable;

/** A Gloam Siphon's screen: the two items it is linked by, its filter, whether it sends or receives, and who gets the liquid. */
public class SiphonScreen extends AbstractContainerScreen<SiphonMenu> {
    private static final Identifier TEXTURE = CreateElsewhere.asResource("textures/gui/gloam_siphon.png");
    private static final int WIDTH = 178, HEIGHT = SiphonMenu.INVENTORY_Y + 82;
    private static final int LABEL_Y = 25, BUTTON_Y = 34, DIRECTION_X = 90, SPLIT_X = 131;
    private static final int TITLE = 0xFF9B7BEF, LABEL = 0xFF8A82A0, FAINT = 0xFF55505F;
    private static final GulletDirection[] DIRECTIONS = {GulletDirection.SEND, GulletDirection.RECEIVE};
    private static final GulletSplit[] SPLITS = {GulletSplit.ROUND_ROBIN, GulletSplit.NEAREST};

    public SiphonScreen(SiphonMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        titleLabelX = 10;
        titleLabelY = 8;
    }

    private @Nullable GloamSiphonBlockEntity siphon() {
        return minecraft.level != null && minecraft.level.getBlockEntity(menu.pos) instanceof GloamSiphonBlockEntity siphon
            ? siphon : null;
    }

    private boolean sends() {
        GloamSiphonBlockEntity siphon = siphon();
        return siphon == null || siphon.direction().sends();
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < DIRECTIONS.length; i++) {
            GulletDirection direction = DIRECTIONS[i];
            addRenderableWidget(new ModeButton(menu, leftPos + DIRECTION_X + 18 * i, topPos + BUTTON_Y,
                ModeButton.icon(direction), SiphonMenu.DIRECTION_BUTTONS + direction.ordinal(), SiphonNames.of(direction),
                () -> siphon() != null && siphon().direction() == direction, () -> true));
        }
        for (int i = 0; i < SPLITS.length; i++) {
            GulletSplit split = SPLITS[i];
            addRenderableWidget(new ModeButton(menu, leftPos + SPLIT_X + 18 * i, topPos + BUTTON_Y, ModeButton.icon(split),
                SiphonMenu.SPLIT_BUTTONS + split.ordinal(), GulletNames.of(split),
                () -> siphon() != null && siphon().split() == split, this::sends));
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mx, int my, float delta) {
        super.extractBackground(graphics, mx, my, delta);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, WIDTH, HEIGHT, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mx, int my) {
        graphics.text(font, title, titleLabelX, titleLabelY, TITLE, false);
        GloamSiphonBlockEntity siphon = siphon();
        if (siphon != null && siphon.status() != Status.IDLE) {
            Component status = SiphonNames.brief(siphon.status());
            graphics.text(font, status, statusX(status), titleLabelY, 0xFFFFFFFF, false);
        }
        label(graphics, "gullet.link", titleLabelX, LABEL);
        label(graphics, "siphon.filter", SiphonMenu.FILTER_X - 1, LABEL);
        label(graphics, "gullet.mode", DIRECTION_X, LABEL);
        label(graphics, "gullet.split", SPLIT_X, sends() ? LABEL : FAINT);
    }

    private void label(GuiGraphicsExtractor graphics, String key, int x, int colour) {
        graphics.text(font, Component.translatable("create_elsewhere." + key), x, LABEL_Y, colour, false);
    }

    private int statusX(Component status) {
        return WIDTH - 10 - font.width(status);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mx, int my) {
        super.extractTooltip(graphics, mx, my);
        GloamSiphonBlockEntity siphon = siphon();
        if (siphon != null && siphon.status() != Status.IDLE) {
            int x = statusX(SiphonNames.brief(siphon.status()));
            if (isHovering(x, titleLabelY, WIDTH - 10 - x, 8, mx, my))
                tooltip(graphics, mx, my, SiphonNames.status(siphon.status()));
        }
        if (hoveredSlot == null || !LinkMenu.isLink(hoveredSlot) || hoveredSlot.hasItem())
            return;
        if (hoveredSlot.index == SiphonMenu.FILTER)
            tooltip(graphics, mx, my, Component.translatable("create_elsewhere.siphon.filter"), tip("filter.items"),
                tip("link.empty"));
        else
            tooltip(graphics, mx, my, Component.translatable("create_elsewhere.gullet.link"), tip("link.items"),
                tip("link.empty"));
    }

    private void tooltip(GuiGraphicsExtractor graphics, int mx, int my, Component... lines) {
        graphics.setTooltipForNextFrame(font, List.of(lines), Optional.empty(), mx, my);
    }

    private static Component tip(String key) {
        return Component.translatable("create_elsewhere.siphon.tip." + key).withStyle(ChatFormatting.GRAY);
    }
}
