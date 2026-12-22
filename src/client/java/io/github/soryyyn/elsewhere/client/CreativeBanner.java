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
 * The banner over the mod's creative tab, "Elsewhere" in Unstable Matter's violet, lit pink. The first row is kept empty for it
 * (CreativeBannerPickerMixin) and it is drawn over that row (CreativeBannerScreenMixin), scrolling with it. Art:
 * {@code textures/gui/creative_banner_unstable_matter.png}, 162x18, its slot-like border painted in.
 */
public final class CreativeBanner {
    private static final Identifier TEXTURE = CreateElsewhere.asResource("textures/gui/creative_banner_unstable_matter.png");
    private static final int DARK = 0xFF000000 | PaletteWords.UNSTABLE_MATTER, LIGHT = 0xFFF773DB;
    private static final int ROW = 9, WIDTH = 9 * 18, HEIGHT = 18;
    /** The row the tab is scrolled to, kept as the item picker scrolls. */
    public static int scrolledRow;

    private CreativeBanner() {
    }

    public static boolean isOurTab(CreativeModeTab tab) {
        return tab == BuiltInRegistries.CREATIVE_MODE_TAB.getValue(ElsewhereCreativeTab.MAIN);
    }

    /** Puts an empty row first, for the banner; once, as the first item then is empty. */
    public static void makeRoom(List<ItemStack> items) {
        if (items.isEmpty() || items.getFirst().isEmpty())
            return;
        for (int i = 0; i < ROW; i++)
            items.addFirst(ItemStack.EMPTY);
    }

    /** Draws the banner over the first row while that is in view, its title on the left. */
    public static void draw(GuiGraphicsExtractor graphics, int left, int top) {
        if (scrolledRow != 0)
            return;
        int x = left + 8;
        int y = top + 17;
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        Font font = Minecraft.getInstance().font;
        Component title = Component.translatable("create_elsewhere.creative_banner.unstable_matter");
        int textX = x + 5;
        graphics.fill(x + 2, y + 2, textX + font.width(title) + 3, y + HEIGHT - 2, 0xAA000000);
        twoTone(graphics, font, title, textX, y + 5, DARK, LIGHT);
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
