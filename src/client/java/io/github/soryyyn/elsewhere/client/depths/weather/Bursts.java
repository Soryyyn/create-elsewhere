package io.github.soryyyn.elsewhere.client.depths.weather;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

/** The flash of comets that have just burst. It stays in the air and lights up nothing. */
public final class Bursts {
    private static final int LASTS = 8;
    private static final List<Burst> NOW = new ArrayList<>();

    private record Burst(ClientLevel level, long since, Vec3 at, int colour, float size) {
    }

    private Bursts() {
    }

    public static void start(ClientLevel level, Vec3 at, int colour, float size) {
        NOW.add(new Burst(level, level.getGameTime(), at, colour, size));
    }

    static boolean any(ClientLevel level) {
        NOW.removeIf(burst -> burst.level != level || level.getGameTime() - burst.since >= LASTS);
        return !NOW.isEmpty();
    }

    static void draw(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, double time) {
        for (Burst burst : NOW) {
            float left = 1 - (float) Math.clamp((time - burst.since) / LASTS, 0, 1), grown = 1 - left * left * left;
            var middle = burst.at.add(0, burst.size / 2, 0).subtract(camera).toVector3f();
            Streaks.glow(pose, buffer, middle, burst.size * (0.8f + 0.5f * grown), burst.colour, 0.7f * left * left);
            Streaks.glow(pose, buffer, middle, burst.size * (0.5f + 0.3f * grown), 0xFFFFFF, left * left * left);
        }
    }
}
