package io.github.soryyyn.elsewhere.client;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.flight.DroneCoat;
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
 * The Gloam Drone's texture: the vanilla bee's own texture (whichever the resource packs give) with its colours
 * swapped to brass and andesite as the game loads, so no Mojang art ships with the mod. In the Nether its coat is red
 * hot, in the End purpur ({@link DroneCoat}); going through a portal it changes from one coat to the other in
 * {@link #COAT_STEPS} steps. As Gloam (melting through a block, going in and out of a port) its colours are Gloam's,
 * with {@link #GLOAM_STEPS} steps in between.
 *
 * <p>The swap: {@code textures/palettes/drone_key.png} lists the vanilla bee colours in a row, {@code drone_brass.png},
 * {@code drone_nether.png}, {@code drone_end.png} and {@code drone_gloam.png} what each becomes; all written by
 * {@code tools/drone_palette.py}. A colour not in the key (a resource pack's drone) takes the nearest key colour's place. A
 * texture of its own at {@code create_elsewhere:textures/entity/gloam_drone/<vanilla name>} (for example
 * {@code bee_angry.png}) wins, and one at {@code gloam_drone/nether/}, {@code end/} or {@code gloam/<vanilla name>}
 * for the other coats and the drone as Gloam.
 */
public final class GloamDroneTextures {
    /** How many steps the drone takes from brass to Gloam. */
    public static final int GLOAM_STEPS = 4;
    /** How many steps the drone takes from one coat to another. */
    public static final int COAT_STEPS = 6;
    private static final Identifier KEY = CreateElsewhere.asResource("textures/palettes/drone_key.png");
    private static final String GLOAM = "gloam";
    private static final Map<String, Identifier> CACHE = new HashMap<>();
    private static final Map<Identifier, int @Nullable []> PALETTES = new HashMap<>();

    private GloamDroneTextures() {
    }

    /** The Gloam Drone's take on the vanilla bee texture {@code vanilla}, in brass. */
    public static Identifier get(Identifier vanilla) {
        return get(vanilla, DroneCoat.BRASS, DroneCoat.BRASS, 0, 0);
    }

    /**
     * The same in the coat {@code from}, {@code shift} of {@link #COAT_STEPS} of the way to the coat {@code to}, and
     * then {@code gloam} of {@link #GLOAM_STEPS} of the way to Gloam.
     */
    public static Identifier get(Identifier vanilla, DroneCoat from, DroneCoat to, int shift, int gloam) {
        int h = Mth.clamp(gloam, 0, GLOAM_STEPS);
        int k = from == to ? 0 : Mth.clamp(shift, 0, COAT_STEPS);
        DroneCoat first = k == COAT_STEPS ? to : from;
        int steps = k == COAT_STEPS ? 0 : k;
        return CACHE.computeIfAbsent(name(vanilla) + "#" + first.id() + ">" + to.id() + "@" + steps + "#" + h,
            key -> make(vanilla, first, to, steps, h));
    }

    /** Forgets the made textures and palettes, so resource pack changes show (called on resource reload). */
    public static void clear() {
        CACHE.clear();
        PALETTES.clear();
    }

    private static Identifier make(Identifier vanilla, DroneCoat from, DroneCoat to, int shift, int gloam) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        String name = name(vanilla);
        // a whole texture of its own: as it is
        if (shift == 0 && (gloam == 0 || gloam == GLOAM_STEPS)) {
            Identifier own = own(gloam == 0 ? from.id() : GLOAM, name);
            if (resources.getResource(own).isPresent())
                return own;
        }
        NativeImage made = null;
        if (gloam < GLOAM_STEPS) {
            made = image(resources, from.id(), name, vanilla);
            if (shift > 0)
                made = mix(made, image(resources, to.id(), name, vanilla), shift / (float) COAT_STEPS);
        }
        if (gloam > 0)
            made = mix(made, image(resources, GLOAM, name, vanilla), gloam / (float) GLOAM_STEPS);
        if (made == null)
            return vanilla;
        Identifier id = CreateElsewhere.asResource("dynamic/gloam_drone/" + name + "_" + from.id()
            + (shift == 0 ? "" : "_" + to.id() + "_" + shift) + (gloam == 0 ? "" : "_gloam_" + gloam));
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

    /** A texture of its own for the look {@code look} (brass, nether, end, gloam) of the vanilla texture {@code name}. */
    private static Identifier own(String look, String name) {
        return CreateElsewhere.asResource("textures/entity/gloam_drone/" + (look.equals("brass") ? "" : look + "/")
            + name + ".png");
    }

    /** The look {@code look} of the vanilla texture: a texture of its own, or the vanilla one recoloured. */
    private static @Nullable NativeImage image(ResourceManager resources, String look, String name,
        Identifier vanilla) {
        return image(resources, own(look, name), vanilla, CreateElsewhere.asResource("textures/palettes/drone_"
            + look + ".png"));
    }

    /** The texture {@code own} if a resource pack has one, else {@code vanilla} in the colours of {@code palette}. */
    private static @Nullable NativeImage image(ResourceManager resources, Identifier own, Identifier vanilla,
        Identifier palette) {
        Optional<Resource> ownResource = resources.getResource(own);
        if (ownResource.isPresent())
            try (InputStream in = ownResource.get().open()) {
                return NativeImage.read(in);
            } catch (IOException e) {
                CreateElsewhere.LOGGER.warn("Couldn't read {}", own, e);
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
            CreateElsewhere.LOGGER.warn("Couldn't recolor {} for the Gloam Drone", vanilla, e);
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
            CreateElsewhere.LOGGER.warn("Couldn't read drone palette {}", id, e);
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
