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
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * The Mechanical Bee's texture: the vanilla bee's own texture (whichever the resource packs give) with its colours
 * swapped to brass and andesite as the game loads, so no Mojang art ships with the mod. As honey (melting through a
 * block, going in and out of a hive) its colours are honey's, with {@link #HONEY_STEPS} steps in between.
 *
 * <p>The swap: {@code textures/palettes/bee_key.png} lists the vanilla bee colours in a row,
 * {@code bee_mechanical.png} and {@code bee_honey.png} what each becomes; all written by {@code tools/bee_palette.py}.
 * A colour not in the key (a resource pack's bee) takes the nearest key colour's place. A texture of its own at
 * {@code create_sticky:textures/entity/mechanical_bee/<vanilla name>} (for example {@code bee_angry.png}) wins, and one
 * at {@code mechanical_bee/honey/<vanilla name>} for the bee as honey.
 */
public final class MechanicalBeeTextures {
    /** How many steps the bee takes from brass to honey. */
    public static final int HONEY_STEPS = 4;
    private static final Identifier KEY = CreateSticky.asResource("textures/palettes/bee_key.png");
    private static final Identifier BRASS = CreateSticky.asResource("textures/palettes/bee_mechanical.png");
    private static final Identifier HONEY = CreateSticky.asResource("textures/palettes/bee_honey.png");
    private static final Map<String, Identifier> CACHE = new HashMap<>();
    private static final Map<Identifier, int @Nullable []> PALETTES = new HashMap<>();

    private MechanicalBeeTextures() {
    }

    /** The Mechanical Bee's take on the vanilla bee texture {@code vanilla}. */
    public static Identifier get(Identifier vanilla) {
        return get(vanilla, 0);
    }

    /** The same, {@code step} of {@link #HONEY_STEPS} of the way to honey. */
    public static Identifier get(Identifier vanilla, int step) {
        int honey = Mth.clamp(step, 0, HONEY_STEPS);
        return CACHE.computeIfAbsent(name(vanilla) + "#" + honey, k -> make(vanilla, honey));
    }

    /** Forgets the made textures and palettes, so resource pack changes show (called on resource reload). */
    public static void clear() {
        CACHE.clear();
        PALETTES.clear();
    }

    private static Identifier make(Identifier vanilla, int step) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        String name = name(vanilla);
        Identifier ownBrass = CreateSticky.asResource("textures/entity/mechanical_bee/" + name + ".png");
        Identifier ownHoney = CreateSticky.asResource("textures/entity/mechanical_bee/honey/" + name + ".png");
        if (step == 0 && resources.getResource(ownBrass).isPresent())
            return ownBrass;
        if (step == HONEY_STEPS && resources.getResource(ownHoney).isPresent())
            return ownHoney;
        NativeImage brass = step == HONEY_STEPS ? null : image(resources, ownBrass, vanilla, BRASS);
        NativeImage honey = step == 0 ? null : image(resources, ownHoney, vanilla, HONEY);
        NativeImage made;
        if (honey == null)
            made = brass;
        else if (brass == null)
            made = honey;
        else if (brass.getWidth() != honey.getWidth() || brass.getHeight() != honey.getHeight()) {
            // a repainted texture of another size: no mixing, the nearer of the two
            made = step * 2 < HONEY_STEPS ? brass : honey;
            (made == brass ? honey : brass).close();
        } else {
            float k = step / (float) HONEY_STEPS;
            for (int y = 0; y < brass.getHeight(); y++)
                for (int x = 0; x < brass.getWidth(); x++)
                    brass.setPixel(x, y, ARGB.srgbLerp(k, brass.getPixel(x, y), honey.getPixel(x, y)));
            honey.close();
            made = brass;
        }
        if (made == null)
            return vanilla;
        Identifier id = CreateSticky.asResource("dynamic/mechanical_bee/" + name + (step == 0 ? "" : "_honey_" + step));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, made));
        return id;
    }

    /** The texture {@code own} if a resource pack has one, else {@code vanilla} in the colours of {@code palette}. */
    private static @Nullable NativeImage image(ResourceManager resources, Identifier own, Identifier vanilla,
        Identifier palette) {
        Optional<Resource> ownResource = resources.getResource(own);
        if (ownResource.isPresent())
            try (InputStream in = ownResource.get().open()) {
                return NativeImage.read(in);
            } catch (IOException e) {
                CreateSticky.LOGGER.warn("Couldn't read {}", own, e);
            }
        int[] key = palette(resources, KEY);
        int[] colours = palette(resources, palette);
        Optional<Resource> source = resources.getResource(vanilla);
        if (key == null || colours == null || source.isEmpty())
            return null;
        try (InputStream in = source.get().open()) {
            NativeImage image = NativeImage.read(in);
            for (int y = 0; y < image.getHeight(); y++)
                for (int x = 0; x < image.getWidth(); x++) {
                    int argb = image.getPixel(x, y);
                    int alpha = argb >>> 24;
                    if (alpha == 0)
                        continue;
                    int index = nearest(key, argb & 0xFFFFFF);
                    if (index < colours.length)
                        image.setPixel(x, y, alpha << 24 | colours[index] & 0xFFFFFF);
                }
            return image;
        } catch (IOException e) {
            CreateSticky.LOGGER.warn("Couldn't recolor {} for the Mechanical Bee", vanilla, e);
            return null;
        }
    }

    /** The first row of a palette image, as ARGB; null if it is missing. */
    private static int @Nullable [] palette(ResourceManager resources, Identifier id) {
        return PALETTES.computeIfAbsent(id, k -> read(resources, id));
    }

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
    private static int nearest(int[] key, int rgb) {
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
