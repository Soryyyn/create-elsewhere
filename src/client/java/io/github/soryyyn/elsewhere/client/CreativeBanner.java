package io.github.soryyyn.elsewhere.client;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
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
 * The banners over the mod's creative tab, one over each section: drones ("Droneworks" in brass) over the first row,
 * Gloam ("Gloamworks" in its violet) over the row before the Gloam items. The rows under them are kept empty
 * (CreativeBannerPickerMixin), the banners drawn over them (CreativeBannerScreenMixin); they scroll with their rows.
 * Art: {@code textures/gui/creative_banner_drones.png} and {@code creative_banner_gloam.png}, 162x18, their slot-like
 * border painted in.
 */
public final class CreativeBanner {
    private static final Banner DRONES = new Banner("drones", 0xFFC0882A, 0xFFF8DC86);
    private static final Banner GLOAM = new Banner("gloam", 0xFF000000 | PaletteWords.GLOAM, 0xFF8C69E0);
    private static final int ROW = 9, VISIBLE_ROWS = 5, WIDTH = 9 * 18, HEIGHT = 18;
    /** The row the tab is scrolled to, kept as the item picker scrolls. */
    public static int scrolledRow;
    /** The row of the Gloam banner, -1 while the tab has no Gloam items. */
    private static int gloamRow = -1;

    private CreativeBanner() {
    }

    public static boolean isOurTab(CreativeModeTab tab) {
        return tab == BuiltInRegistries.CREATIVE_MODE_TAB.getValue(ElsewhereCreativeTab.MAIN);
    }

    /**
     * Puts an empty row first, for the drones banner, and one before the Gloam items, for the Gloam banner, the drones
     * section's last row filled up with empty slots first; once, as the first item then is empty.
     */
    public static void makeRoom(List<ItemStack> items) {
        if (items.isEmpty() || items.getFirst().isEmpty())
            return;
        emptySlots(items, 0, ROW);
        gloamRow = -1;
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (ElsewhereCreativeTab.GLOAM.stream().anyMatch(item -> stack.is(item.asItem()))) {
                int fill = (ROW - i % ROW) % ROW;
                emptySlots(items, i, fill + ROW);
                gloamRow = (i + fill) / ROW;
                break;
            }
        }
    }

    private static void emptySlots(List<ItemStack> items, int at, int count) {
        for (int i = 0; i < count; i++)
            items.add(at, ItemStack.EMPTY);
    }

    /** Draws each banner over its row while that row is in view, its title on the left. */
    public static void draw(GuiGraphicsExtractor graphics, int left, int top) {
        DRONES.draw(graphics, left, top, 0);
        if (gloamRow >= 0)
            GLOAM.draw(graphics, left, top, gloamRow);
    }

    private record Banner(Identifier texture, String titleKey, int dark, int light) {
        Banner(String name, int dark, int light) {
            this(CreateElsewhere.asResource("textures/gui/creative_banner_" + name + ".png"),
                "create_elsewhere.creative_banner." + name, dark, light);
        }

        void draw(GuiGraphicsExtractor graphics, int left, int top, int row) {
            int shown = row - scrolledRow;
            if (scrolledRow < 0 || shown < 0 || shown >= VISIBLE_ROWS)
                return;
            int x = left + 8;
            int y = top + 17 + shown * 18;
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
            Font font = Minecraft.getInstance().font;
            Component title = Component.translatable(titleKey);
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
