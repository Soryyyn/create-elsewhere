package io.github.soryyyn.elsewhere.client.depths.weather;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.soryyyn.elsewhere.depths.Crystal;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather.Kind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The small comets of a shower: they come down all round the eye, the same way as the big ones, and burn out in the air. They make no sound. */
public final class Meteors {
    /** So many a tick, in a full shower. */
    private static final float RATE = 1.2f;
    private static final List<Meteor> NOW = new ArrayList<>();
    private static ClientLevel in;

    private record Meteor(Vec3 from, Vec3 way, long born, int lasts, int colour, float size) {
        Vec3 at(double time) {
            return from.add(way.scale(time - born));
        }
    }

    private Meteors() {
    }

    static void tick(ClientLevel level, LocalPlayer player, RandomSource random) {
        long now = level.getGameTime();
        if (in != level)
            NOW.clear();
        in = level;
        NOW.removeIf(meteor -> now - meteor.born >= meteor.lasts || landed(level, meteor, now, random));
        float shower = EndWeather.strength(level, Kind.COMET_SHOWER, 0);
        if (shower == 0)
            return;
        Vec3 fall = EndWeather.fall(level);
        for (float i = random.nextFloat(); i < RATE * shower; i++) {
            float turned = random.nextFloat() * Mth.TWO_PI, away = 10 + 70 * Mth.sqrt(random.nextFloat());
            int lasts = 12 + random.nextInt(16);
            Vec3 way = fall.add(random.nextGaussian() * 0.06, 0, random.nextGaussian() * 0.06).normalize().scale(1.4 + random.nextDouble() * 1.4);
            Vec3 halfway = player.position().add(Mth.cos(turned) * away, 4 + random.nextDouble() * 36, Mth.sin(turned) * away);
            NOW.add(new Meteor(halfway.subtract(way.scale(lasts / 2.0)), way, now, lasts, Crystal.random(random).colour, 0.6f + 0.7f * random.nextFloat()));
        }
    }

    /** One that comes down on a block goes out there in a few sparks. */
    private static boolean landed(ClientLevel level, Meteor meteor, long now, RandomSource random) {
        Vec3 head = meteor.at(now);
        if (level.isEmptyBlock(BlockPos.containing(head)))
            return false;
        for (int i = 0; i < 4; i++)
            level.addParticle(new DustParticleOptions(meteor.colour, 0.5f), head.x, Math.ceil(head.y) + 0.05, head.z,
                random.nextGaussian() * 0.1, 0.1 + random.nextDouble() * 0.1, random.nextGaussian() * 0.1);
        return true;
    }

    static boolean any(ClientLevel level) {
        return in == level && !NOW.isEmpty();
    }

    public static int count() {
        return NOW.size();
    }

    static void draw(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, double time) {
        for (Meteor meteor : NOW) {
            float life = (float) ((time - meteor.born) / meteor.lasts), shows = Mth.clamp(Math.min(life * 5, (1 - life) * 3), 0, 1);
            Vector3f head = meteor.at(time).subtract(camera).toVector3f(), way = meteor.way.toVector3f();
            Streaks.tail(pose, buffer, head, way, 8 * meteor.size, 0.26f * meteor.size, meteor.colour, 0.7f * shows);
            Streaks.tail(pose, buffer, head, way, 3 * meteor.size, 0.11f * meteor.size, 0xFFFFFF, 0.9f * shows);
            Streaks.glow(pose, buffer, head, 0.3f * meteor.size, meteor.colour, 0.8f * shows);
        }
    }
}
