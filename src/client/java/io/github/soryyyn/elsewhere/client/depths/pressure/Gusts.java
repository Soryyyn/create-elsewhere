package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.AllParticleTypes;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** What makes the pressure felt around a machine: jets of steam where it escapes, and metal that creaks when it pulls hard. */
public final class Gusts {
    /** The strength from which on metal creaks, and how often it does at the bottom of the void: about every 20 seconds. */
    private static final float CREAKS = 8, OFTEN = 1 / 400F;

    private Gusts() {
    }

    /** One of Create's steam jets, from there, that way. */
    public static void jet(Level level, Vec3 from, Vec3 way) {
        level.addParticle(AllParticleTypes.STEAM_JET, from.x, from.y, from.z, way.x, way.y, way.z);
    }

    /** Jets all round, out from a ring of that radius, each climbing that much for a block out. */
    public static void ring(Level level, Vec3 middle, double radius, int jets, double climb) {
        double start = level.getRandom().nextDouble() * Mth.TWO_PI;
        for (int i = 0; i < jets; i++) {
            double angle = start + i * Mth.TWO_PI / jets;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            jet(level, middle.add(out.scale(radius)), out.add(0, climb, 0));
        }
    }

    /** Now and then a creak of what stands there, more often the stronger its vacuum is, and lower the bigger it is. */
    public static void creak(Level level, BlockPos pos, int strength, float size) {
        RandomSource random = level.getRandom();
        float strained = (strength - CREAKS) / (Pressure.DEEPEST - CREAKS);
        if (strained <= 0 || random.nextFloat() >= strained * OFTEN)
            return;
        float pitch = (size > 1 ? 0.6F : 0.95F) + random.nextFloat() * 0.15F;
        level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, ElsewhereSounds.CONTRAPTION_CREAK, SoundSource.BLOCKS,
            0.15F + 0.1F * strained, pitch, false);
    }
}
