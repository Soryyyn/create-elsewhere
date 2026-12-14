package io.github.soryyyn.elsewhere.client;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.registry.ElsewhereCreativeTab;
import java.util.Arrays;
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
import net.minecraft.world.level.ItemLike;

/**
 * The banners over the mod's creative tab, one over each section: drones ("Droneworks" in brass) over the first row,
 * Gloam ("Gloamworks" in its pink streak) over the row before the Gloam items, the End's blocks ("The Elsewhere" in
 * Carved Vestige's sky-blue glow) over the row before those. The rows under them are kept empty
 * (CreativeBannerPickerMixin), the banners drawn over them (CreativeBannerScreenMixin); they scroll with their rows.
 * Art: {@code textures/gui/creative_banner_drones.png}, {@code creative_banner_gloam.png} and
 * {@code creative_banner_elsewhere.png}, 162x18, their slot-like border painted in.
 */
public final class CreativeBanner {
    private static final Banner DRONES = new Banner("drones", 0xFFC0882A, 0xFFF8DC86);
    /** The later sections, each with the items that start it, in the tab's order. */
    private static final List<Section> SECTIONS = List.of(
        new Section(new Banner("gloam", 0xFFB04A9C, 0xFFF773DB), ElsewhereCreativeTab.GLOAM),
        new Section(new Banner("elsewhere", 0xFF3E8FB0, 0xFF8BDCF7), ElsewhereCreativeTab.ELSEWHERE));
    private static final int ROW = 9, VISIBLE_ROWS = 5, WIDTH = 9 * 18, HEIGHT = 18;
    /** The row the tab is scrolled to, kept as the item picker scrolls. */
    public static int scrolledRow;
    /** The row of each later section's banner, -1 while the tab has none of its items. */
    private static final int[] sectionRows = new int[SECTIONS.size()];

    static {
        Arrays.fill(sectionRows, -1);
    }

    private CreativeBanner() {
    }

    public static boolean isOurTab(CreativeModeTab tab) {
        return tab == BuiltInRegistries.CREATIVE_MODE_TAB.getValue(ElsewhereCreativeTab.MAIN);
    }

    /**
     * Puts an empty row first, for the drones banner, and one before the first item of each later section, for its
     * banner, the section before's last row filled up with empty slots first; once, as the first item then is empty.
     */
    public static void makeRoom(List<ItemStack> items) {
        if (items.isEmpty() || items.getFirst().isEmpty())
            return;
        emptySlots(items, 0, ROW);
        for (int s = 0; s < SECTIONS.size(); s++) {
            sectionRows[s] = -1;
            List<ItemLike> starts = SECTIONS.get(s).items();
            for (int i = 0; i < items.size(); i++) {
                ItemStack stack = items.get(i);
                if (starts.stream().anyMatch(item -> stack.is(item.asItem()))) {
                    int fill = (ROW - i % ROW) % ROW;
                    emptySlots(items, i, fill + ROW);
                    sectionRows[s] = (i + fill) / ROW;
                    break;
                }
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
        for (int s = 0; s < SECTIONS.size(); s++)
            if (sectionRows[s] >= 0)
                SECTIONS.get(s).banner().draw(graphics, left, top, sectionRows[s]);
    }

    private record Section(Banner banner, List<ItemLike> items) {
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
