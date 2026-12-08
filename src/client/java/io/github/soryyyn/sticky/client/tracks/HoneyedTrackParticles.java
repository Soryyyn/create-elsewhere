package io.github.soryyyn.sticky.client.tracks;

import io.github.soryyyn.sticky.tracks.HoneyedTracks;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** Honeyed track near the player keeps blobs of honey on its rails and drips off them, with a glint now and then. */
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
                    if (!pos.closerThan(center, RANGE) || random.nextFloat() > 0.08f || !HoneyedTracks.honeyed(level, pos))
                        continue;
                    List<HoneyedTrackRails.Way> ways = HoneyedTrackRails.of(level.getBlockState(pos));
                    if (ways.isEmpty())
                        continue;
                    if (random.nextFloat() < 0.3f) {
                        // honey dripping off the side of a rail
                        Vec3 drip = HoneyedTrackRails.offRail(pos, ways, random);
                        level.addParticle(ParticleTypes.DRIPPING_HONEY, drip.x, drip.y, drip.z, 0, 0, 0);
                        continue;
                    }
                    Vec3 at = HoneyedTrackRails.onRail(pos, ways, random, 0.07f);
                    level.addParticle(ParticleTypes.LANDING_HONEY, at.x, at.y, at.z, 0, 0, 0);
                    if (random.nextFloat() < 0.1f)
                        level.addParticle(ParticleTypes.WAX_ON, at.x, at.y + 0.1, at.z, 0, 0.02, 0);
                }
            }
    }
}
