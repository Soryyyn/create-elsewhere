package io.github.soryyyn.elsewhere.client.unstablematter;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

/**
 * The Unstable Matter an unstable copy is drawn in: {@code textures/entity/unstable_copy.png} is a small tile, repeated over a texture
 * the size of the mob's own, so one Unstable Matter pixel is one pixel of the mob whatever its texture size (a chicken's 64x32
 * is not stretched, an iron golem's 128x128 not blown up).
 */
public final class UnstableCopyTextures {
    private static final Identifier TILE = CreateElsewhere.asResource("textures/entity/unstable_copy.png");
    /** When a mob's texture can't be read (made in game): the size most mob textures have. */
    private static final int USUAL_SIZE = 64;
    /** Each mob texture's size (width, height), and the Unstable Matter made for each size. */
    private static final Map<Identifier, Long> SIZES = new HashMap<>();
    private static final Map<Long, Identifier> MADE = new HashMap<>();

    private UnstableCopyTextures() {
    }

    /** The Unstable Matter for a mob drawn with the texture {@code mobTexture}. */
    public static Identifier get(Identifier mobTexture) {
        return MADE.computeIfAbsent(SIZES.computeIfAbsent(mobTexture, UnstableCopyTextures::size), UnstableCopyTextures::make);
    }

    /** Forgets the made textures and sizes, so resource pack changes show (called on resource reload). */
    public static void clear() {
        SIZES.clear();
        MADE.clear();
    }

    private static Identifier make(long size) {
        int width = (int) (size >>> 32);
        int height = (int) size;
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(TILE);
        if (resource.isEmpty())
            return TILE;
        try (InputStream in = resource.get().open(); NativeImage tile = NativeImage.read(in)) {
            NativeImage made = new NativeImage(width, height, false);
            for (int y = 0; y < height; y++)
                for (int x = 0; x < width; x++)
                    made.setPixel(x, y, tile.getPixel(x % tile.getWidth(), y % tile.getHeight()));
            Identifier id = CreateElsewhere.asResource("dynamic/unstable_copy/" + width + "x" + height);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, made));
            return id;
        } catch (IOException e) {
            CreateElsewhere.LOGGER.warn("Couldn't read {}", TILE, e);
            return TILE;
        }
    }

    /** A texture's size from its PNG header, without decoding it. */
    private static long size(Identifier texture) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        if (resource.isPresent())
            try (DataInputStream in = new DataInputStream(resource.get().open())) {
                in.skipNBytes(16); // signature, IHDR length and type
                int width = in.readInt();
                int height = in.readInt();
                if (width > 0 && height > 0 && width <= 4096 && height <= 4096)
                    return pack(width, height);
            } catch (IOException e) {
                CreateElsewhere.LOGGER.warn("Couldn't read the size of {}", texture, e);
            }
        return pack(USUAL_SIZE, USUAL_SIZE);
    }

    private static long pack(int width, int height) {
        return (long) width << 32 | height;
    }
}
