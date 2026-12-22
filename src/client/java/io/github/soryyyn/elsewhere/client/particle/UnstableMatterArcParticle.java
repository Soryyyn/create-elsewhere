package io.github.soryyyn.elsewhere.client.particle;

import io.github.soryyyn.elsewhere.fluid.UnstableMatterFluid;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** An arc: a strand of Unstable Matter leaves a pool, curves through the air below and dives back in, like a solar flare. */
public class UnstableMatterArcParticle extends UnstableMatterShapeParticle {
    private static final int BEADS = 22, FLIGHT = 40;
    /** Ticks between one bead and the next. */
    private static final float SPACING = 1.1f;

    private final Vec3 across;
    private final float depth;

    UnstableMatterArcParticle(ClientLevel level, Vec3 root, Vec3 across, float depth, SpriteSet sprites) {
        super(level, root, across.scale(0.5).add(0, -depth / 2, 0), FLIGHT + Mth.ceil(BEADS * SPACING), sprites);
        this.across = across;
        this.depth = depth;
    }

    @Override
    public void tick() {
        super.tick();
        if (removed)
            return;
        if (age == 1)
            level.playLocalSound(root.x, root.y, root.z, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, SoundSource.AMBIENT,
                0.15f, 0.5f + random.nextFloat() * 0.1f, false);
        if (age > 10 && age < FLIGHT && random.nextInt(4) == 0) {
            Vec3 lost = root.add(at(random.nextFloat() * age / FLIGHT));
            level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_RISE, lost.x, lost.y, lost.z, 0, -0.008, 0);
        }
    }

    private Vec3 at(float along) {
        return across.scale(along).add(0, -depth * Mth.sin(Mth.PI * along), 0);
    }

    @Override
    protected void shape(float time, Squares squares) {
        for (int i = 0; i < BEADS; i++) {
            float along = (time - i * SPACING) / FLIGHT;
            if (along < 0 || along > 1)
                continue;
            Vec3 at = at(along);
            float wobble = Mth.sin(i * 2.4f) * 0.04f;
            squares.add(at.x + wobble / 2, at.y + wobble, at.z,
                (0.45f + 0.75f * Mth.sin(Mth.PI * i / (BEADS - 1))) / 16, i % 3 == 0);
        }
    }

    /** The speed a particle is spawned with says where it goes: x and z how far across, y how deep. */
    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            Vec3 root = new Vec3(x, y, z), across = new Vec3(xa, 0, za);
            return new UnstableMatterArcParticle(level, root, across.add(0, UnstableMatterFluid.rise(level, root, across), 0), (float) -ya,
                sprites);
        }
    }
}
