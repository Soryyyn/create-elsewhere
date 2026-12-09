package io.github.soryyyn.sticky.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.soryyyn.sticky.CreateSticky;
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
 * The Mechanical Bee's texture: the vanilla bee's own texture (whichever the resource packs give) with its colours
 * swapped to brass and andesite as the game loads, so no Mojang art ships with the mod.
 *
 * <p>The swap: {@code textures/palettes/bee_key.png} lists the vanilla bee colours in a row,
 * {@code bee_mechanical.png} what each becomes; both written by {@code tools/bee_palette.py}. A colour not in the key
 * (a resource pack's bee) takes the nearest key colour's place. A texture of its own at
 * {@code create_sticky:textures/entity/mechanical_bee/<vanilla name>} (for example {@code bee_angry.png}) wins.
 */
public final class MechanicalBeeTextures {
    private static final Identifier KEY = CreateSticky.asResource("textures/palettes/bee_key.png");
    private static final Identifier PALETTE = CreateSticky.asResource("textures/palettes/bee_mechanical.png");
    private static final Map<Identifier, Identifier> CACHE = new HashMap<>();
    private static int @Nullable [] key;
    private static int @Nullable [] palette;

    private MechanicalBeeTextures() {
    }

    /** The Mechanical Bee's take on the vanilla bee texture {@code vanilla}. */
    public static Identifier get(Identifier vanilla) {
        String name = name(vanilla);
        Identifier own = CreateSticky.asResource("textures/entity/mechanical_bee/" + name + ".png");
        return CACHE.computeIfAbsent(own, k -> make(vanilla, own));
    }

    /** Forgets the made textures and palettes, so resource pack changes show (called on resource reload). */
    public static void clear() {
        CACHE.clear();
        key = null;
        palette = null;
    }

    private static Identifier make(Identifier vanilla, Identifier own) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        if (resources.getResource(own).isPresent())
            return own;
        if (key == null)
            key = read(resources, KEY);
        if (palette == null)
            palette = read(resources, PALETTE);
        Optional<Resource> source = resources.getResource(vanilla);
        if (palette == null || key == null || source.isEmpty())
            return vanilla;
        try (InputStream in = source.get().open()) {
            NativeImage image = NativeImage.read(in);
            for (int y = 0; y < image.getHeight(); y++)
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = image.getPixel(x, y);
                    int alpha = argb >>> 24;
                    if (alpha == 0)
                        continue;
                    int index = nearest(argb & 0xFFFFFF);
                    if (index < palette.length)
                        image.setPixel(x, y, alpha << 24 | palette[index] & 0xFFFFFF);
                }
            Identifier id = CreateSticky.asResource("dynamic/mechanical_bee/" + name(vanilla));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
            return id;
        } catch (IOException e) {
            CreateSticky.LOGGER.warn("Couldn't recolor {} for the Mechanical Bee", vanilla, e);
            return vanilla;
        }
    }

    /** The first row of a palette image, as ARGB; null if it is missing. */
    private static int @Nullable [] read(ResourceManager resources, Identifier id) {
        Optional<Resource> resource = resources.getResource(id);
        if (resource.isEmpty())
            return null;
        try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
            int[] row = new int[image.getWidth()];
            for (int x = 0; x < image.getWidth(); x++)
                row[x] = image.getPixel(x, 0);
            return row;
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
