package io.github.soryyyn.sticky.client;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.registry.StickyCreativeTab;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import net.minecraft.util.Util;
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
 * The banner over the first row of the mod's creative tab: honey and slime meeting, "Sticky" in honey and "Situation"
 * in slime. The row under it is kept empty (CreativeBannerPickerMixin), the banner drawn over it
 * (CreativeBannerScreenMixin); it scrolls away with the row. Art: {@code textures/gui/creative_banner.png}, frames of
 * 162x18 stacked top to bottom: the first shows while it sits still, hovering it plays them all, and when the mouse
 * leaves it finishes the round and stops on the first again.
 */
public final class CreativeBanner {
    private static final Identifier TEXTURE = CreateSticky.asResource("textures/gui/creative_banner.png");
    /** The slot-like bevel round it, over the art: {@code textures/gui/creative_banner_border.png}. */
    private static final Identifier BORDER = CreateSticky.asResource("textures/gui/creative_banner_border.png");
    private static final int ROW = 9, WIDTH = 9 * 18, HEIGHT = 18;
    private static final long FRAME_MS = 150;
    /** How many frames the art has (read from its height), or 0 until read; the resource reload clears it. */
    private static int frames;
    /** When the banner started playing, or -1 while it sits still. */
    private static long playingSince = -1;
    /** The row the tab is scrolled to, kept as the item picker scrolls. */
    public static int scrolledRow;

    private CreativeBanner() {
    }

    public static boolean isOurTab(CreativeModeTab tab) {
        return tab == BuiltInRegistries.CREATIVE_MODE_TAB.getValue(StickyCreativeTab.MAIN);
    }

    /** Puts an empty row first, for the banner to cover; once, as the first item then is empty. */
    public static void makeRoom(List<ItemStack> items) {
        if (items.isEmpty() || items.getFirst().isEmpty())
            return;
        for (int i = 0; i < ROW; i++)
            items.add(0, ItemStack.EMPTY);
    }

    /** Draws the banner over the slots' first row, while that row is in view, its title on the left. */
    public static void draw(GuiGraphicsExtractor graphics, int left, int top, int mouseX, int mouseY) {
        if (scrolledRow != 0)
            return;
        int x = left + 8;
        int y = top + 17;
        int count = frames();
        boolean hovered = mouseX >= x && mouseX < x + WIDTH && mouseY >= y && mouseY < y + HEIGHT;
        long now = Util.getMillis();
        if (hovered && playingSince < 0)
            playingSince = now;
        int frame = 0;
        if (playingSince >= 0) {
            long step = (now - playingSince) / FRAME_MS;
            frame = (int) (step % count);
            // let go of: play to the end of the round, then sit still on the first frame
            if (!hovered && frame == 0 && step > 0)
                playingSince = -1;
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0, frame * HEIGHT, WIDTH, HEIGHT, WIDTH,
            HEIGHT * count);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BORDER, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        Font font = Minecraft.getInstance().font;
        Component honey = Component.translatable("create_sticky.creative_banner.honey");
        Component slime = Component.translatable("create_sticky.creative_banner.slime");
        int gap = font.width(" ");
        int width = font.width(honey) + gap + font.width(slime);
        int textX = x + 5;
        graphics.fill(x + 2, y + 2, textX + width + 3, y + HEIGHT - 2, 0xAA000000);
        twoTone(graphics, font, honey, textX, y + 5, 0xFFD9791A, 0xFFFFD25A);
        twoTone(graphics, font, slime, textX + font.width(honey) + gap, y + 5, 0xFF4E9A48, 0xFFA8E070);
    }

    /** Forgets the frame count, for after the resources reload (the art may have been swapped). */
    public static void reload() {
        frames = 0;
    }

    private static int frames() {
        if (frames == 0) {
            frames = 1;
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(TEXTURE)) {
                byte[] header = in.readNBytes(24);
                int height = (header[20] & 255) << 24 | (header[21] & 255) << 16 | (header[22] & 255) << 8
                    | header[23] & 255;
                frames = Math.max(1, height / HEIGHT);
            } catch (IOException | ArrayIndexOutOfBoundsException e) {
                CreateSticky.LOGGER.warn("Couldn't read the creative banner's size: {}", e.toString());
            }
        }
        return frames;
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
