package io.github.soryyyn.elsewhere.client.particle;

import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** A drip: Unstable Matter stretches down out of a pool, its drop snaps off, hangs and floats back up into it. */
public class UnstableMatterDripParticle extends UnstableMatterShapeParticle {
    private static final int SNAP = 30, RETURN = 45, BEADS = 9;
    private static final float LENGTH = 15 / 16f, DROP = 1.5f / 16;

    UnstableMatterDripParticle(ClientLevel level, Vec3 root, SpriteSet sprites) {
        super(level, root, new Vec3(0, -LENGTH / 2, 0), SNAP + RETURN, sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (removed || age != SNAP)
            return;
        level.playLocalSound(root.x, root.y, root.z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.AMBIENT, 0.3f,
            0.5f + random.nextFloat() * 0.1f, false);
        for (int i = 1; i <= 5; i++)
            level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_RISE, root.x, root.y - LENGTH * i / 7, root.z, 0, 0, 0);
    }

    @Override
    protected void shape(float time, Squares squares) {
        if (time < SNAP) {
            float grown = time / SNAP;
            stretch(LENGTH * grown * grown, Math.min(1, time / 8), DROP * grown, squares);
            return;
        }
        float back = (time - SNAP) / RETURN;
        squares.add(0, -LENGTH * (1 - back * back), 0, DROP, true);
        float left = 1 - (time - SNAP) / 10;
        if (left > 0)
            stretch(LENGTH * 0.3f * left, left, 0, squares);
    }

    private static void stretch(float length, float scale, float drop, Squares squares) {
        for (int i = 0; i < BEADS; i++) {
            float down = i / (BEADS - 1f);
            float neck = (1.9f * (1 - down) * (1 - down) + 0.45f) / 16 * scale;
            squares.add(0, -length * down, 0, i == BEADS - 1 ? Math.max(neck, drop) : neck, i == BEADS - 1);
        }
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new UnstableMatterDripParticle(level, new Vec3(x, y, z), sprites);
        }
    }
}
