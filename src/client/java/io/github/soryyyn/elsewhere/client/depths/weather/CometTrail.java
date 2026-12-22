package io.github.soryyyn.elsewhere.client.depths.weather;

import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.depths.weather.Comet;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** What every comet leaves behind on its way. */
final class CometTrail {
    private static final int EACH_BLOCK = 3, MOST = 30;
    /** How far the trail of each reaches. The server corrects where they are, so a step can be longer than they are fast. */
    private static final Map<Comet, Vec3> REACHED = new WeakHashMap<>();

    private CometTrail() {
    }

    static void tick(ClientLevel level) {
        for (Entity entity : level.entitiesForRendering())
            if (entity instanceof Comet comet)
                follow(level, comet, level.getRandom());
    }

    private static void follow(ClientLevel level, Comet comet, RandomSource random) {
        // it is drawn between where it was and where it is, so this goes no further than where it was
        Vec3 to = new Vec3(comet.xo, comet.yo + comet.size() / 2, comet.zo), way = comet.getDeltaMovement(), drags = way.scale(0.05), from = REACHED.put(comet, to);
        if (from == null)
            return;
        ParticleOptions sparks = ColorParticleOption.create(DepthsParticles.COMET_TRAIL, ARGB.opaque(comet.crystal().colour));
        ParticleEngine particles = Minecraft.getInstance().particleEngine;
        Vec3 gone = to.subtract(from);
        double wide = 0.16 * comet.size();
        int many = Math.min(MOST, Mth.ceil(gone.length() * EACH_BLOCK));
        for (int i = 0; i < many; i++) {
            Vec3 at = from.add(gone.scale((i + random.nextDouble()) / many));
            Particle spark = particles.createParticle(sparks, at.x + random.nextGaussian() * wide, at.y, at.z + random.nextGaussian() * wide, drags.x, drags.y, drags.z);
            if (spark != null)
                spark.scale(0.6f + 0.4f * comet.size());
        }
    }
}
