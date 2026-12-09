package io.github.soryyyn.sticky.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.CreateSticky;
import java.io.InputStream;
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
 * (vanilla's sticky piston face, the Sticker, the sticky chassis sides) and a ramp from slime brightness to honey
 * colour; every slime-green pixel takes the honey colour of its brightness. Its regions do the same inside one
 * rectangle of a texture (the Frogport's tongue tip, whose texture also has greenish frog parts). Its patches paint a
 * face with other
 * textures instead (the Sticker's sticky face gets the honey block, read from the loaded packs). Switch the pack off
 * and the file is gone, so nothing changes. Nothing of Create's or Minecraft's ships with the mod (tools/honey_look.py).
 */
public final class HoneyLook {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Identifier CONFIG = CreateSticky.asResource("honey_look.json");
    private static final Look NONE = new Look(Set.of(), List.of(), new int[0], new int[0], List.of(), List.of());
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
            List<Patch> patches = new ArrayList<>();
            if (json.has("patches"))
                for (JsonElement element : json.getAsJsonArray("patches")) {
                    JsonObject patch = element.getAsJsonObject();
                    List<int[][]> layers = new ArrayList<>();
                    for (JsonElement layer : patch.getAsJsonArray("layers"))
                        layers.add(pixels(resources, Identifier.parse(layer.getAsString())));
                    patches.add(new Patch(Identifier.parse(patch.get("texture").getAsString()),
                        patch.get("texture_size").getAsInt(), patch.get("x").getAsInt(), patch.get("y").getAsInt(),
                        patch.get("size").getAsInt(), layers, patch.get("layer_size").getAsInt(),
                        patch.get("from").getAsInt()));
                }
            List<Region> regions = new ArrayList<>();
            if (json.has("regions"))
                for (JsonElement element : json.getAsJsonArray("regions")) {
                    JsonObject region = element.getAsJsonObject();
                    regions.add(new Region(Identifier.parse(region.get("texture").getAsString()),
                        region.get("texture_size").getAsInt(), region.get("x").getAsInt(), region.get("y").getAsInt(),
                        region.get("width").getAsInt(), region.get("height").getAsInt()));
                }
            look = new Look(textures, folders, keys, colors, regions, patches);
        } catch (Exception e) {
            LOGGER.warn("Couldn't read {}: {}", CONFIG, e.toString());
            look = NONE;
        }
    }

    /** Whether the Honey Look pack is on (as of the last atlas load). */
    public static boolean active() {
        return look != NONE;
    }

    /** A texture's pixels (ARGB, rows of columns) as the loaded packs have it. */
    private static int[][] pixels(ResourceManager resources, Identifier texture) throws java.io.IOException {
        Identifier file = texture.withPath(path -> "textures/" + path + ".png");
        try (InputStream in = resources.open(file); NativeImage image = NativeImage.read(in)) {
            int[][] pixels = new int[image.getHeight()][image.getWidth()];
            for (int y = 0; y < image.getHeight(); y++)
                for (int x = 0; x < image.getWidth(); x++)
                    pixels[y][x] = image.getPixel(x, y);
            return pixels;
        }
    }

    /**
     * Turns the slime-green pixels of a sprite the pack names to honey and paints its patches, before its mipmaps are
     * made.
     */
    public static void recolor(Identifier sprite, NativeImage image) {
        Look current = look;
        if (current.covers(sprite))
            current.recolor(image, 0, 0, image.getWidth(), image.getHeight());
        for (Region region : current.regions())
            if (region.texture().equals(sprite)) {
                float scale = image.getWidth() / (float) region.textureSize();
                int x0 = Math.round(region.x() * scale), y0 = Math.round(region.y() * scale);
                current.recolor(image, x0, y0, Math.min(image.getWidth(), x0 + Math.round(region.width() * scale)),
                    Math.min(image.getHeight(), y0 + Math.round(region.height() * scale)));
            }
        for (Patch patch : current.patches())
            if (patch.texture().equals(sprite))
                patch.paint(image);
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

    /**
     * Paints the square at x, y (size wide, in pixels of a texture_size texture) with the layers stacked bottom to top,
     * each read from its square at from (size wide, in pixels of a layer_size texture). Scales with the textures'
     * real resolution; the painted face is opaque.
     */
    private record Patch(Identifier texture, int textureSize, int x, int y, int size, List<int[][]> layers,
                         int layerSize, int from) {
        void paint(NativeImage image) {
            float scale = image.getWidth() / (float) textureSize;
            int x0 = Math.round(x * scale), y0 = Math.round(y * scale), n = Math.round(size * scale);
            for (int ty = 0; ty < n; ty++)
                for (int tx = 0; tx < n; tx++) {
                    float u = (tx + 0.5f) / n, v = (ty + 0.5f) / n;
                    int color = 0xFF000000;
                    for (int[][] layer : layers) {
                        int width = layer[0].length;
                        int lx = Math.min(width - 1, (int) ((from + u * size) * width / layerSize));
                        int ly = Math.min(width - 1, (int) ((from + v * size) * width / layerSize));
                        color = over(layer[ly][lx], color);
                    }
                    if (x0 + tx < image.getWidth() && y0 + ty < image.getHeight())
                        image.setPixel(x0 + tx, y0 + ty, color | 0xFF000000);
                }
        }

        private static int over(int top, int below) {
            float a = ARGB.alpha(top) / 255f;
            return ARGB.color(255, Math.round(ARGB.red(top) * a + ARGB.red(below) * (1 - a)),
                Math.round(ARGB.green(top) * a + ARGB.green(below) * (1 - a)),
                Math.round(ARGB.blue(top) * a + ARGB.blue(below) * (1 - a)));
        }
    }

    /** A rectangle (in pixels of a texture_size texture) whose slime-green pixels turn to honey. */
    private record Region(Identifier texture, int textureSize, int x, int y, int width, int height) {
    }

    private record Look(Set<Identifier> textures, List<Identifier> folders, int[] keys, int[] colors,
                        List<Region> regions, List<Patch> patches) {
        /** Turns the slime-green pixels from x0, y0 up to (not including) x1, y1 to honey. */
        void recolor(NativeImage image, int x0, int y0, int x1, int y1) {
            for (int y = y0; y < y1; y++)
                for (int x = x0; x < x1; x++) {
                    int pixel = image.getPixel(x, y), alpha = ARGB.alpha(pixel);
                    if (alpha > 0 && slime(ARGB.red(pixel), ARGB.green(pixel), ARGB.blue(pixel)))
                        image.setPixel(x, y, ARGB.color(alpha, honey(pixel)));
                }
        }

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
