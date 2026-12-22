package io.github.soryyyn.elsewhere.client.depths.life;

import io.github.soryyyn.elsewhere.client.particle.ShoalFishParticle;
import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Life too small to be mobs, which only the client knows of: the shoals of the Shallows. */
public final class SmallLife {
    private static final int SHOALS = 3, FISH = 26;
    /** Ticks between two looks for a place, on average. */
    private static final int GATHERS = 40;
    private static final List<Shoal> LIVE = new ArrayList<>();
    private static @Nullable ClientLevel home;

    private SmallLife() {
    }

    public static void register() {
        ParticleProviderRegistry.getInstance().register(DepthsParticles.SHOAL_FISH, ShoalFishParticle.Provider::new);
        ClientTickEvents.END_LEVEL_TICK.register(SmallLife::tick);
    }

    private static void tick(ClientLevel level) {
        Minecraft minecraft = Minecraft.getInstance();
        if (level != home) {
            LIVE.clear();
            home = level;
        }
        if (minecraft.player == null || level.dimension() != Level.END)
            return;
        Vec3 eye = minecraft.gameRenderer.mainCamera().position();
        RandomSource random = level.getRandom();
        LIVE.removeIf(shoal -> !shoal.tick(level, eye, random));
        ParticleStatus particles = minecraft.options.particles().get();
        if (particles == ParticleStatus.MINIMAL || eye.y > Depth.SHALLOWS.top)
            return;
        if (Depth.at(eye.y) == Depth.SHALLOWS && LIVE.size() < SHOALS && random.nextInt(GATHERS) == 0) {
            Shoal shoal = Shoal.near(level, eye, random);
            if (shoal != null)
                gather(shoal, particles == ParticleStatus.ALL ? FISH : FISH / 2, random);
        }
    }

    public static void gather(Shoal shoal, int fish, RandomSource random) {
        LIVE.add(shoal);
        for (int i = 0; i < fish; i++) {
            Vec3 spot = new Vec3(random.nextGaussian() * 1.8, random.nextGaussian() * 0.8, random.nextGaussian() * 1.8), at = shoal.middle().add(spot);
            if (Minecraft.getInstance().particleEngine.createParticle(DepthsParticles.SHOAL_FISH, at.x, at.y, at.z, 0, 0, 0) instanceof ShoalFishParticle one)
                one.follow(shoal, spot);
        }
    }
}
