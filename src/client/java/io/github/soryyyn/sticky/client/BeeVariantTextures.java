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
import net.minecraft.util.Mth;

/**
 * Nether and End bee textures. A texture at {@code create_sticky:textures/entity/bee/<variant>/<vanilla name>} (for
 * example {@code nether/bee_angry.png}) wins; without one the vanilla bee texture is recolored at runtime, its
 * yellow turned red or purple (placeholder until the real textures are in).
 */
public final class BeeVariantTextures {
    private static final Map<Identifier, Identifier> CACHE = new HashMap<>();

    private BeeVariantTextures() {
    }

    public static Identifier get(Identifier vanilla, BeeVariant variant) {
        if (variant == BeeVariant.COMMON)
            return vanilla;
        String name = vanilla.getPath().substring(vanilla.getPath().lastIndexOf('/') + 1);
        Identifier own = CreateSticky.asResource("textures/entity/bee/" + variant.getSerializedName() + "/" + name);
        return CACHE.computeIfAbsent(own, key -> make(vanilla, own, variant));
    }

    /** Forgets the made textures, so resource pack changes show (called on resource reload). */
    public static void clear() {
        CACHE.clear();
    }

    private static Identifier make(Identifier vanilla, Identifier own, BeeVariant variant) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        if (resources.getResource(own).isPresent())
            return own;
        Optional<Resource> source = resources.getResource(vanilla);
        if (source.isEmpty())
            return vanilla;
        try (InputStream in = source.get().open()) {
            NativeImage image = NativeImage.read(in);
            float hue = variant == BeeVariant.NETHER ? 0.01f : 0.78f;
            for (int y = 0; y < image.getHeight(); y++)
                for (int x = 0; x < image.getWidth(); x++)
                    image.setPixel(x, y, recolor(image.getPixel(x, y), hue));
            Identifier id = CreateSticky.asResource("dynamic/bee/" + variant.getSerializedName() + "/" + name(vanilla));
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
            return id;
        } catch (IOException e) {
            CreateSticky.LOGGER.warn("Couldn't recolor {} for {} bees", vanilla, variant.getSerializedName(), e);
            return vanilla;
        }
    }

    private static String name(Identifier vanilla) {
        String path = vanilla.getPath();
        return path.substring(path.lastIndexOf('/') + 1).replace(".png", "");
    }

    /** Moves yellow and orange pixels (the fur) to {@code hue}; black stripes, eyes and wings stay. */
    private static int recolor(int argb, float targetHue) {
        int a = argb >>> 24, r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        if (a == 0 || max == 0 || max - min < 40)
            return argb;
        float saturation = (max - min) / (float) max;
        float hue;
        if (max == r)
            hue = ((g - b) / (float) (max - min)) / 6f;
        else if (max == g)
            hue = (2 + (b - r) / (float) (max - min)) / 6f;
        else
            hue = (4 + (r - g) / (float) (max - min)) / 6f;
        if (hue < 0)
            hue += 1;
        if (hue < 0.03f || hue > 0.2f || saturation < 0.25f)
            return argb;
        int rgb = Mth.hsvToRgb(targetHue, Math.min(1, saturation * 1.05f), max / 255f * 0.95f);
        return a << 24 | rgb & 0xFFFFFF;
    }
}
