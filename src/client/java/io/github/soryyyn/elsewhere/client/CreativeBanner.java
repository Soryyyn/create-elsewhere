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
 * The banners over the mod's creative tab, one over each section: honey ("Waxworks" in honey) over the first row,
 * ooze ("Oozeworks" in ooze) over the row before the ooze items. The rows under them are kept empty
 * (CreativeBannerPickerMixin), the banners drawn over them (CreativeBannerScreenMixin); they scroll with their rows.
 * Art: {@code textures/gui/creative_banner_honey.png} and {@code creative_banner_ooze.png}, 162x18, their slot-like
 * border painted in.
 */
public final class CreativeBanner {
    private static final Banner HONEY = new Banner("honey", 0xFFD9791A, 0xFFFFD25A);
    private static final Banner OOZE = new Banner("ooze", 0xFF5BA755, 0xFFA7DAB6);
    private static final int ROW = 9, VISIBLE_ROWS = 5, WIDTH = 9 * 18, HEIGHT = 18;
    /** The row the tab is scrolled to, kept as the item picker scrolls. */
    public static int scrolledRow;
    /** The row of the ooze banner, -1 while the tab has no ooze items. */
    private static int oozeRow = -1;

    private CreativeBanner() {
    }

    public static boolean isOurTab(CreativeModeTab tab) {
        return tab == BuiltInRegistries.CREATIVE_MODE_TAB.getValue(ElsewhereCreativeTab.MAIN);
    }

    /**
     * Puts an empty row first, for the honey banner, and one before the ooze items, for the ooze banner, the honey
     * section's last row filled up with empty slots first; once, as the first item then is empty.
     */
    public static void makeRoom(List<ItemStack> items) {
        if (items.isEmpty() || items.getFirst().isEmpty())
            return;
        emptySlots(items, 0, ROW);
        oozeRow = -1;
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (ElsewhereCreativeTab.OOZE.stream().anyMatch(item -> stack.is(item.asItem()))) {
                int fill = (ROW - i % ROW) % ROW;
                emptySlots(items, i, fill + ROW);
                oozeRow = (i + fill) / ROW;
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
        HONEY.draw(graphics, left, top, 0);
        if (oozeRow >= 0)
            OOZE.draw(graphics, left, top, oozeRow);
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
