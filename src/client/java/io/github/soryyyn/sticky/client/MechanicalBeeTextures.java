package io.github.soryyyn.sticky.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.flight.BeeCoat;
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
 * swapped to brass and andesite as the game loads, so no Mojang art ships with the mod. In the Nether its coat is red
 * hot, in the End purpur ({@link BeeCoat}); going through a portal it changes from one coat to the other in
 * {@link #COAT_STEPS} steps. As honey (melting through a block, going in and out of a hive) its colours are honey's,
 * with {@link #HONEY_STEPS} steps in between.
 *
 * <p>The swap: {@code textures/palettes/bee_key.png} lists the vanilla bee colours in a row, {@code bee_mechanical.png},
 * {@code bee_nether.png}, {@code bee_end.png} and {@code bee_honey.png} what each becomes; all written by
 * {@code tools/bee_palette.py}. A colour not in the key (a resource pack's bee) takes the nearest key colour's place. A
 * texture of its own at {@code create_sticky:textures/entity/mechanical_bee/<vanilla name>} (for example
 * {@code bee_angry.png}) wins, and one at {@code mechanical_bee/nether/}, {@code end/} or {@code honey/<vanilla name>}
 * for the other coats and the bee as honey.
 */
public final class MechanicalBeeTextures {
    /** How many steps the bee takes from brass to honey. */
    public static final int HONEY_STEPS = 4;
    /** How many steps the bee takes from one coat to another. */
    public static final int COAT_STEPS = 6;
    private static final Identifier KEY = CreateSticky.asResource("textures/palettes/bee_key.png");
    private static final String HONEY = "honey";
    private static final Map<String, Identifier> CACHE = new HashMap<>();
    private static final Map<Identifier, int @Nullable []> PALETTES = new HashMap<>();

    private MechanicalBeeTextures() {
    }

    /** The Mechanical Bee's take on the vanilla bee texture {@code vanilla}, in brass. */
    public static Identifier get(Identifier vanilla) {
        return get(vanilla, BeeCoat.BRASS, BeeCoat.BRASS, 0, 0);
    }

    /**
     * The same in the coat {@code from}, {@code shift} of {@link #COAT_STEPS} of the way to the coat {@code to}, and
     * then {@code honey} of {@link #HONEY_STEPS} of the way to honey.
     */
    public static Identifier get(Identifier vanilla, BeeCoat from, BeeCoat to, int shift, int honey) {
        int h = Mth.clamp(honey, 0, HONEY_STEPS);
        int k = from == to ? 0 : Mth.clamp(shift, 0, COAT_STEPS);
        BeeCoat first = k == COAT_STEPS ? to : from;
        int steps = k == COAT_STEPS ? 0 : k;
        return CACHE.computeIfAbsent(name(vanilla) + "#" + first.id() + ">" + to.id() + "@" + steps + "#" + h,
            key -> make(vanilla, first, to, steps, h));
    }

    /** Forgets the made textures and palettes, so resource pack changes show (called on resource reload). */
    public static void clear() {
        CACHE.clear();
        PALETTES.clear();
    }

    private static Identifier make(Identifier vanilla, BeeCoat from, BeeCoat to, int shift, int honey) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        String name = name(vanilla);
        // a whole texture of its own: as it is
        if (shift == 0 && (honey == 0 || honey == HONEY_STEPS)) {
            Identifier own = own(honey == 0 ? from.id() : HONEY, name);
            if (resources.getResource(own).isPresent())
                return own;
        }
        NativeImage made = null;
        if (honey < HONEY_STEPS) {
            made = image(resources, from.id(), name, vanilla);
            if (shift > 0)
                made = mix(made, image(resources, to.id(), name, vanilla), shift / (float) COAT_STEPS);
        }
        if (honey > 0)
            made = mix(made, image(resources, HONEY, name, vanilla), honey / (float) HONEY_STEPS);
        if (made == null)
            return vanilla;
        Identifier id = CreateSticky.asResource("dynamic/mechanical_bee/" + name + "_" + from.id()
            + (shift == 0 ? "" : "_" + to.id() + "_" + shift) + (honey == 0 ? "" : "_honey_" + honey));
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, made));
        return id;
    }

    /** {@code a} blended {@code k} of the way to {@code b}; if their sizes differ (repainted), the nearer of the two. */
    private static @Nullable NativeImage mix(@Nullable NativeImage a, @Nullable NativeImage b, float k) {
        if (a == null || b == null)
            return a == null ? b : a;
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) {
            NativeImage nearer = k < 0.5f ? a : b;
            (nearer == a ? b : a).close();
            return nearer;
        }
        for (int y = 0; y < a.getHeight(); y++)
            for (int x = 0; x < a.getWidth(); x++)
                a.setPixel(x, y, ARGB.srgbLerp(k, a.getPixel(x, y), b.getPixel(x, y)));
        b.close();
        return a;
    }

    /** A texture of its own for the look {@code look} (brass, nether, end, honey) of the vanilla texture {@code name}. */
    private static Identifier own(String look, String name) {
        return CreateSticky.asResource("textures/entity/mechanical_bee/" + (look.equals("brass") ? "" : look + "/")
            + name + ".png");
    }

    /** The look {@code look} of the vanilla texture: a texture of its own, or the vanilla one recoloured. */
    private static @Nullable NativeImage image(ResourceManager resources, String look, String name,
        Identifier vanilla) {
        return image(resources, own(look, name), vanilla, CreateSticky.asResource("textures/palettes/bee_"
            + (look.equals("brass") ? "mechanical" : look) + ".png"));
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
