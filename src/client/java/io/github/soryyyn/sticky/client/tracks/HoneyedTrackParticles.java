package io.github.soryyyn.sticky.client.tracks;

import io.github.soryyyn.sticky.tracks.HoneyedTracks;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** Now and then honey drips off the rails of honeyed track near the player. */
public final class HoneyedTrackParticles {
    private static final int RANGE = 32;

    private HoneyedTrackParticles() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(HoneyedTrackParticles::tick);
    }

    private static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || mc.isPaused())
            return;
        BlockPos center = mc.player.blockPosition();
        RandomSource random = level.getRandom();
        int chunkX = center.getX() >> 4;
        int chunkZ = center.getZ() >> 4;
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                if (!level.hasChunk(chunkX + dx, chunkZ + dz))
                    continue;
                LevelChunk chunk = level.getChunk(chunkX + dx, chunkZ + dz);
                for (BlockPos pos : HoneyedTracks.in(chunk)) {
                    if (!pos.closerThan(center, RANGE) || random.nextFloat() > 0.02f || !HoneyedTracks.honeyed(level, pos))
                        continue;
                    HoneyCoat.Coat coat = HoneyCoat.of(level.getBlockState(pos));
                    if (coat.drips().isEmpty())
                        continue;
                    Vec3 drip = coat.drip(pos, random);
                    level.addParticle(ParticleTypes.DRIPPING_HONEY, drip.x, drip.y, drip.z, 0, 0, 0);
                }
            }
    }
}
