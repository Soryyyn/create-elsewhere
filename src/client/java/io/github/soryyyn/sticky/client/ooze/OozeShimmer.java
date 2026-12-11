package io.github.soryyyn.sticky.client.ooze;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.soryyyn.sticky.ooze.Cloning;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.Identifier;

/**
 * Makes Mysterious Ooze shiny, a bit like levitite: as its sprites load, every frame gets glints of light that sweep
 * diagonally across it and sparkles that flash up here and there, in the lighter colours of the ooze palette. Done in
 * the texture, so it shines wherever the fluid is drawn: in the world, in tanks and pipes, in the Cloning Chamber.
 */
public final class OozeShimmer {
    /** The glints repeat every this many pixels, so the still texture still tiles. */
    private static final int TILE = 16;
    /** Frames of one sweep (at least: a texture with more frames keeps them all). */
    private static final int FRAMES = 32;
    private static final int FRAME_TIME = 2;
    /** Sparkles per sweep in each 16x16 tile. */
    private static final int SPARKLES = 3;

    private OozeShimmer() {
    }

    /**
     * The shiny sprite made from {@code image} (Create's honey recoloured as ooze; closed here), with the animation it
     * had if any.
     */
    public static SpriteContents contents(Identifier id, NativeImage image, Optional<AnimationMetadataSection> animation) {
        int width = image.getWidth();
        int height = image.getHeight();
        FrameSize size = animation.map(a -> a.calculateFrameSize(width, height)).orElse(new FrameSize(width, height));
        int columns = width / size.width();
        int sourceFrames = columns * (height / size.height());
        int frames = Math.max(FRAMES, sourceFrames);
        int frameTime = animation.map(AnimationMetadataSection::defaultFrameTime).orElse(FRAME_TIME);
        NativeImage out = new NativeImage(size.width(), size.height() * frames, false);
        for (int frame = 0; frame < frames; frame++) {
            int source = frame * sourceFrames / frames;
            int sourceX = source % columns * size.width();
            int sourceY = source / columns * size.height();
            float t = (float) frame / frames;
            for (int y = 0; y < size.height(); y++)
                for (int x = 0; x < size.width(); x++) {
                    int pixel = image.getPixel(sourceX + x, sourceY + y);
                    int steps = glint(x, y, t) + sparkle(x, y, frame, frames, size);
                    out.setPixel(x, frame * size.height() + y, steps == 0 ? pixel : brighten(pixel, steps));
                }
        }
        image.close();
        AnimationMetadataSection shimmer = new AnimationMetadataSection(Optional.empty(), Optional.empty(),
            Optional.empty(), frameTime, false);
        return new SpriteContents(id, size, out, Optional.of(shimmer), List.of(), Optional.empty());
    }

    /** Palette steps of light from two glints: a broad one sweeping one way, a thin quick one crossing it. */
    private static int glint(int x, int y, float t) {
        float shine = band(x + y, t, 2.5f) + 0.7f * band(2 * x - y, 2 * t + 0.4f, 1.2f);
        return shine > 0.7f ? 2 : shine > 0.25f ? 1 : 0;
    }

    /** 1 on the middle of a band moving along {@code s} (one per {@link #TILE}), fading to 0 {@code half} pixels out. */
    private static float band(int s, float t, float half) {
        float d = ((s / (float) TILE - t) % 1 + 1) % 1 * TILE;
        if (d > TILE / 2f)
            d -= TILE;
        return Math.max(0, 1 - Math.abs(d) / half);
    }

    /** Palette steps of light from the sparkles: each flashes for 3 frames, with a little cross at its brightest. */
    private static int sparkle(int x, int y, int frame, int frames, FrameSize size) {
        int count = Math.max(1, size.width() * size.height() / (TILE * TILE)) * SPARKLES;
        int steps = 0;
        for (int k = 0; k < count; k++) {
            int hash = hash(k);
            int born = (k * frames / count + (hash & 3)) % frames;
            int age = Math.floorMod(frame - born, frames);
            if (age > 2)
                continue;
            int distance = Math.abs(x - (hash >>> 8) % size.width()) + Math.abs(y - (hash >>> 16) % size.height());
            if (distance == 0)
                steps = Math.max(steps, age == 1 ? 4 : 1);
            else if (distance == 1 && age == 1)
                steps = Math.max(steps, 1);
        }
        return steps;
    }

    private static int hash(int k) {
        int h = k * 0x9E3779B9 + 0x7F4A7C15;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        return h;
    }

    /** {@code pixel} lit up: its nearest ooze palette colour, {@code steps} lighter. */
    private static int brighten(int pixel, int steps) {
        int[] palette = Cloning.OOZE_PALETTE;
        int nearest = 0;
        int best = Integer.MAX_VALUE;
        for (int i = 0; i < palette.length; i++) {
            int dr = (pixel >> 16 & 0xFF) - (palette[i] >> 16 & 0xFF);
            int dg = (pixel >> 8 & 0xFF) - (palette[i] >> 8 & 0xFF);
            int db = (pixel & 0xFF) - (palette[i] & 0xFF);
            int distance = dr * dr + dg * dg + db * db;
            if (distance < best) {
                best = distance;
                nearest = i;
            }
        }
        return pixel & 0xFF000000 | palette[Math.min(nearest + steps, palette.length - 1)];
    }
}
