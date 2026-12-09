package io.github.soryyyn.sticky.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.CreateSticky;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import org.slf4j.Logger;

/**
 * Honey sticks, slime bounces: the Honey Look pack (on by default, resourcepacks/honey_look) recolours the slime-green
 * on sticky things to honey as the atlases load. Its {@code assets/create_sticky/honey_look.json} names the textures
 * (vanilla's sticky piston face, the Sticker, Super Glue, the sticky chassis sides) and a ramp from slime brightness to
 * honey colour; every slime-green pixel takes the honey colour of its brightness. Switch the pack off and the file is
 * gone, so nothing is recoloured. Nothing of Create's or Minecraft's ships with the mod (tools/honey_look.py).
 */
public final class HoneyLook {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Identifier CONFIG = CreateSticky.asResource("honey_look.json");
    private static final Look NONE = new Look(Set.of(), List.of(), new int[0], new int[0]);
    private static volatile Look look = NONE;

    private HoneyLook() {
    }

    /** Reads the pack's honey_look.json (none when the pack is off) before an atlas loads its sprites. */
    public static void load(ResourceManager resources) {
        Optional<Resource> resource = resources.getResource(CONFIG);
        if (resource.isEmpty()) {
            look = NONE;
            return;
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            Set<Identifier> textures = new HashSet<>();
            List<Identifier> folders = new ArrayList<>();
            for (JsonElement texture : json.getAsJsonArray("textures")) {
                Identifier id = Identifier.parse(texture.getAsString());
                (id.getPath().endsWith("/") ? folders : textures).add(id);
            }
            List<JsonElement> ramp = json.getAsJsonArray("ramp").asList();
            int[] keys = new int[ramp.size()], colors = new int[ramp.size()];
            for (int i = 0; i < ramp.size(); i++) {
                JsonObject stop = ramp.get(i).getAsJsonObject();
                keys[i] = stop.get("slime").getAsInt();
                colors[i] = Integer.parseInt(stop.get("honey").getAsString().substring(1), 16);
            }
            look = new Look(textures, folders, keys, colors);
        } catch (Exception e) {
            LOGGER.warn("Couldn't read {}: {}", CONFIG, e.toString());
            look = NONE;
        }
    }

    /** Whether the Honey Look pack is on (as of the last atlas load). */
    public static boolean active() {
        return look != NONE;
    }

    /** Turns the slime-green pixels of a sprite the pack names to honey, before its mipmaps are made. */
    public static void recolor(Identifier sprite, NativeImage image) {
        Look current = look;
        if (!current.covers(sprite))
            return;
        for (int y = 0; y < image.getHeight(); y++)
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getPixel(x, y), alpha = ARGB.alpha(pixel);
                if (alpha > 0 && slime(ARGB.red(pixel), ARGB.green(pixel), ARGB.blue(pixel)))
                    image.setPixel(x, y, ARGB.color(alpha, current.honey(pixel)));
            }
    }

    /** Slime-green: a green hue (70 to 170 degrees), not grey and not near black. Same test as tools/honey_look.py. */
    static boolean slime(int r, int g, int b) {
        int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        if (max < 0.15 * 255 || (max - min) < 0.12 * max)
            return false;
        float delta = max - min;
        float hue = max == g ? 60 * ((b - r) / delta + 2) : max == r ? 60 * (((g - b) / delta) % 6) : 60 * ((r - g) / delta + 4);
        if (hue < 0)
            hue += 360;
        return hue >= 70 && hue <= 170;
    }

    private record Look(Set<Identifier> textures, List<Identifier> folders, int[] keys, int[] colors) {
        boolean covers(Identifier sprite) {
            if (textures.contains(sprite))
                return true;
            for (Identifier folder : folders)
                if (sprite.getNamespace().equals(folder.getNamespace()) && sprite.getPath().startsWith(folder.getPath()))
                    return true;
            return false;
        }

        /** The honey colour (RGB) for the pixel's brightness, between the ramp's stops. */
        int honey(int pixel) {
            float lum = 0.3f * ARGB.red(pixel) + 0.59f * ARGB.green(pixel) + 0.11f * ARGB.blue(pixel);
            if (lum <= keys[0])
                return colors[0];
            for (int i = 1; i < keys.length; i++)
                if (lum <= keys[i]) {
                    float f = (lum - keys[i - 1]) / (keys[i] - keys[i - 1]);
                    return lerp(f, colors[i - 1], colors[i], 16) | lerp(f, colors[i - 1], colors[i], 8)
                        | lerp(f, colors[i - 1], colors[i], 0);
                }
            return colors[colors.length - 1];
        }

        private static int lerp(float f, int from, int to, int shift) {
            int a = from >> shift & 0xFF, b = to >> shift & 0xFF;
            return Math.round(a + (b - a) * f) << shift;
        }
    }
}
