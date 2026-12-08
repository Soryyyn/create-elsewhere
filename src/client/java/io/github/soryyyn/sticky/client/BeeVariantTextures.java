package io.github.soryyyn.sticky.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.bee.BeeVariant;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;

/**
 * Variant bee textures: the vanilla bee's own texture with its colours swapped, as the game loads, and a glow texture
 * of what shines in the dark (drawn full bright by {@link BeeGlowLayer}).
 *
 * <p>The swap: {@code textures/palettes/bee_key.png} lists the vanilla bee colours in a row, {@code bee_<variant>.png}
 * what each becomes (row 0) and its glow (row 1, transparent where nothing glows); both written by
 * {@code tools/bee_palette.py}. A colour not in the key (a resource pack's bee) takes the nearest key colour's place.
 * A texture of its own at {@code create_sticky:textures/entity/bee/<variant>/<vanilla name>} (for example
 * {@code crimson/bee_angry.png}) wins, with {@code <vanilla name>_glow.png} beside it if it glows.
 */
public final class BeeVariantTextures {
    private static final Identifier KEY = CreateSticky.asResource("textures/palettes/bee_key.png");
    private static final Map<Identifier, Textures> CACHE = new HashMap<>();
    private static final Map<BeeVariant, int[][]> PALETTES = new HashMap<>();
    private static int @Nullable [] key;

    private BeeVariantTextures() {
    }

    /** A variant bee's texture and glow (null when nothing glows). */
    public record Textures(Identifier texture, @Nullable Identifier glow) {
    }

    public static Textures get(Identifier vanilla, BeeVariant variant) {
        if (variant == BeeVariant.COMMON)
            return new Textures(vanilla, null);
        String name = name(vanilla);
        Identifier own = CreateSticky.asResource("textures/entity/bee/" + variant.getSerializedName() + "/" + name + ".png");
        return CACHE.computeIfAbsent(own, key -> make(vanilla, own, variant));
    }

    /** Forgets the made textures and palettes, so resource pack changes show (called on resource reload). */
    public static void clear() {
        CACHE.clear();
        PALETTES.clear();
        key = null;
    }

    private static Textures make(Identifier vanilla, Identifier own, BeeVariant variant) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        if (resources.getResource(own).isPresent()) {
            Identifier glow = Identifier.fromNamespaceAndPath(own.getNamespace(),
                own.getPath().replace(".png", "_glow.png"));
            return new Textures(own, resources.getResource(glow).isPresent() ? glow : null);
        }
        int[][] palette = palette(resources, variant);
        Optional<Resource> source = resources.getResource(vanilla);
        if (palette == null || key == null || source.isEmpty())
            return new Textures(vanilla, null);
        try (InputStream in = source.get().open()) {
            NativeImage image = NativeImage.read(in);
            NativeImage glow = new NativeImage(image.getWidth(), image.getHeight(), true);
            boolean glows = false;
            for (int y = 0; y < image.getHeight(); y++)
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = image.getPixel(x, y);
                    int alpha = argb >>> 24;
                    if (alpha == 0)
                        continue;
                    int index = nearest(argb & 0xFFFFFF);
                    image.setPixel(x, y, alpha << 24 | palette[0][index] & 0xFFFFFF);
                    if (palette[1][index] >>> 24 != 0) {
                        glow.setPixel(x, y, palette[1][index]);
                        glows = true;
                    }
                }
            String base = "dynamic/bee/" + variant.getSerializedName() + "/" + name(vanilla);
            Identifier id = CreateSticky.asResource(base);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
            if (!glows) {
                glow.close();
                return new Textures(id, null);
            }
            Identifier glowId = CreateSticky.asResource(base + "_glow");
            Minecraft.getInstance().getTextureManager().register(glowId, new DynamicTexture(glowId::toString, glow));
            return new Textures(id, glowId);
        } catch (IOException e) {
            CreateSticky.LOGGER.warn("Couldn't recolor {} for {} bees", vanilla, variant.getSerializedName(), e);
            return new Textures(vanilla, null);
        }
    }

    /** The variant's colours (row 0) and glow (row 1), as ARGB, read once; null if its palette is missing. */
    private static int @Nullable [][] palette(ResourceManager resources, BeeVariant variant) {
        if (key == null)
            key = read(resources, KEY, 1) instanceof int[][] rows ? rows[0] : null;
        return PALETTES.computeIfAbsent(variant, v -> read(resources,
            CreateSticky.asResource("textures/palettes/bee_" + v.getSerializedName() + ".png"), 2));
    }

    private static int @Nullable [][] read(ResourceManager resources, Identifier id, int rows) {
        Optional<Resource> resource = resources.getResource(id);
        if (resource.isEmpty())
            return null;
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            if (image.getHeight() < rows)
                return null;
            int[][] out = new int[rows][image.getWidth()];
            for (int row = 0; row < rows; row++)
                for (int x = 0; x < image.getWidth(); x++)
                    out[row][x] = image.getPixel(x, row);
            return out;
        } catch (IOException e) {
            CreateSticky.LOGGER.warn("Couldn't read bee palette {}", id, e);
            return null;
        }
    }

    /** The key colour that is {@code rgb}, or the nearest one. */
    private static int nearest(int rgb) {
        int best = 0;
        long bestDistance = Long.MAX_VALUE;
        for (int i = 0; i < key.length; i++) {
            int k = key[i];
            long dr = (k >> 16 & 255) - (rgb >> 16 & 255), dg = (k >> 8 & 255) - (rgb >> 8 & 255),
                db = (k & 255) - (rgb & 255);
            long distance = dr * dr * 3 + dg * dg * 4 + db * db * 2;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
                if (distance == 0)
                    break;
            }
        }
        return best;
    }

    private static String name(Identifier vanilla) {
        String path = vanilla.getPath();
        return path.substring(path.lastIndexOf('/') + 1).replace(".png", "");
    }
}
