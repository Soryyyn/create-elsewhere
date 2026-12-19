package io.github.soryyyn.elsewhere.client.particle;

import io.github.soryyyn.elsewhere.end.GloamthornBlock;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** A drop that swells on the tip of a Gloamthorn, lets go and rises, faster and faster. Its speed is how far. */
public class GloamDropParticle extends GloamShapeParticle {
    private static final float DROP = 1.7f / 16;
    private final double way;

    GloamDropParticle(ClientLevel level, Vec3 tip, double way, SpriteSet sprites) {
        super(level, tip, Vec3.ZERO, GloamthornBlock.SWELL_TICKS + GloamthornBlock.riseTicks(Math.floor(way)), sprites);
        this.way = way;
    }

    @Override
    public void tick() {
        if (age++ < lifetime) {
            setPos(root.x, root.y + height(age), root.z);
            return;
        }
        remove();
        for (int i = 0; i < 4; i++)
            level.addParticle(ElsewhereParticleTypes.GLOAM_RISE, root.x + (random.nextDouble() - 0.5) * 0.3, root.y + way - 0.1,
                root.z + (random.nextDouble() - 0.5) * 0.3, 0, 0, 0);
    }

    private double height(float time) {
        float rising = Math.max(0, time - GloamthornBlock.SWELL_TICKS) / (lifetime - GloamthornBlock.SWELL_TICKS);
        return way * rising * rising;
    }

    @Override
    protected void shape(float time, Squares squares) {
        float swollen = Math.min(1, time / GloamthornBlock.SWELL_TICKS);
        double up = height(time);
        squares.add(0, up, 0, DROP * swollen, false);
        // a tail that is drawn out the faster it rises
        for (int i = 1; i <= 3; i++)
            squares.add(0, height(time - i * 1.5f) - 0.02 * i * swollen, 0, DROP * swollen * (1 - i * 0.25f), true);
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level, double x, double y, double z,
            double xa, double ya, double za, RandomSource random) {
            return new GloamDropParticle(level, new Vec3(x, y, z), ya, sprites);
        }
    }
}
