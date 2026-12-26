package io.github.soryyyn.elsewhere.client;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * The banners in the mod's creative tab, one over each of its sections (ElsewhereCreativeTab), their titles lit from above. The row over a
 * section is kept empty for its banner (CreativeBannerPickerMixin) and the banner is drawn over it (CreativeBannerScreenMixin), scrolling
 * with it. It moves while the mouse is on it. Art: {@code textures/gui/creative_banner_<section>.png}, its frames of 162x18 one below the
 * other, their slot-like border painted in.
 */
public final class CreativeBanner {
    private static final List<Banner> BANNERS = List.of(new Banner("vacuum", 0xFF6C95BE, 0xFFE4F6F8),
        new Banner("matter", 0xFF000000 | PaletteWords.UNSTABLE_MATTER, 0xFFF773DB), new Banner("below_void", 0xFF2F8D96, 0xFFA8EDD6));
    private static final int ROW = 9, VISIBLE_ROWS = 5, WIDTH = 9 * 18, HEIGHT = 18, FRAMES = 16, TICKS_A_FRAME = 4;
    /** The row of each banner. */
    private static final List<Integer> ROWS = new ArrayList<>();
    /** The row the tab is scrolled to, kept as the item picker scrolls. */
    public static int scrolledRow;

    private CreativeBanner() {
    }

    public static boolean isOurTab(CreativeModeTab tab) {
        return tab == BuiltInRegistries.CREATIVE_MODE_TAB.getValue(ElsewhereCreativeTab.MAIN);
    }

    /** Fills up the last row of each section and puts an empty one over the next, for its banner; once, as the first item then is empty. */
    public static void makeRoom(List<ItemStack> items) {
        if (items.isEmpty() || items.getFirst().isEmpty())
            return;
        ROWS.clear();
        int at = 0;
        for (ElsewhereCreativeTab.Section section : ElsewhereCreativeTab.SECTIONS) {
            int empty = Math.floorMod(-at, ROW) + ROW;
            for (int i = 0; i < empty; i++)
                items.add(at, ItemStack.EMPTY);
            at += empty;
            ROWS.add(at / ROW - 1);
            at += section.size();
        }
    }

    /** Draws each banner over its row while that is in view, its title on the left. */
    public static void draw(GuiGraphicsExtractor graphics, int left, int top, int mouseX, int mouseY) {
        for (int i = 0; i < ROWS.size(); i++) {
            int row = ROWS.get(i) - scrolledRow;
            if (row >= 0 && row < VISIBLE_ROWS)
                BANNERS.get(i).draw(graphics, left + 8, top + 17 + row * HEIGHT, mouseX, mouseY);
        }
    }

    private static final class Banner {
        private final Identifier texture;
        private final Component title;
        private final int dark, light;
        /** The tick at which it would have begun to move, had it never stood still, so that it goes on where it stopped. */
        private int began;
        private int moved;

        Banner(String section, int dark, int light) {
            texture = CreateElsewhere.asResource("textures/gui/creative_banner_" + section + ".png");
            title = Component.translatable("create_elsewhere.creative_banner." + section);
            this.dark = dark;
            this.light = light;
        }

        void draw(GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY) {
            Minecraft minecraft = Minecraft.getInstance();
            if (mouseX >= x && mouseX < x + WIDTH && mouseY >= y && mouseY < y + HEIGHT)
                moved = minecraft.player.tickCount - began;
            else
                began = minecraft.player.tickCount - moved;
            int frame = Math.floorMod(moved / TICKS_A_FRAME, FRAMES);
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, frame * HEIGHT, WIDTH, HEIGHT, WIDTH, FRAMES * HEIGHT);
            Font font = minecraft.font;
            int textX = x + 5;
            graphics.fill(x + 2, y + 2, textX + font.width(title) + 3, y + HEIGHT - 2, 0xAA000000);
            twoTone(graphics, font, title, textX, y + 5, dark, light);
        }
    }

    /** The text in its dark shade with a shadow, its top half in the light one: lit from above. */
    private static void twoTone(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int dark,
        int light) {
        graphics.text(font, text, x, y, dark, true);
        graphics.enableScissor(x, y, x + font.width(text), y + 4);
        graphics.text(font, text, x, y, light, false);
        graphics.disableScissor();
    }
}
