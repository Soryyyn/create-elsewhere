package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import io.github.soryyyn.elsewhere.client.particle.BrightSpeck;
import java.util.function.BooleanSupplier;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A speck of Unstable Matter that swerves around a wagon on a path of its own while it sinks into it, or hangs where the wagon was. */
final class SwarmSpeck extends BrightSpeck {
    private static final int GROWS = 5, SHRINKS = 8;
    private final AABB wagon;
    private final WagonFrame frame;
    private final double from, to;
    private double speed;
    private final int turns;
    private final BooleanSupplier ends;
    private Vec3 at, flight = Vec3.ZERO, axis;
    private int ending;

    /**
     * Keeps the first distance to the wagon until the tick at which it turns, and has the second one when its life ends.
     *
     * @param start where it begins, as seen from the wagon
     * @param ends whether it goes out early
     */
    SwarmSpeck(ClientLevel level, AABB wagon, WagonFrame frame, Vec3 start, double from, double to, int turns, int life, float size, TextureAtlasSprite sprite, BooleanSupplier ends) {
        super(level, frame.zero().x, frame.zero().y, frame.zero().z, sprite);
        this.wagon = wagon;
        this.frame = frame;
        at = start;
        this.from = from;
        this.to = to;
        this.turns = turns;
        this.ends = ends;
        speed = 0.09 + random.nextDouble() * 0.1;
        axis = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
        lifetime = life;
        quadSize = size;
        place();
        xo = x;
        yo = y;
        zo = z;
    }

    /** One that a train leaves behind: there at once, and slow. */
    SwarmSpeck left() {
        age = GROWS;
        lifetime += GROWS;
        speed *= 0.25;
        return this;
    }

    private void place() {
        Vec3 there = frame.place(at.x, at.y, at.z);
        setPos(there.x, there.y, there.z);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (ending > 0 || ends.getAsBoolean())
            ending++;
        if (age++ >= lifetime || ending > SHRINKS) {
            remove();
            return;
        }
        Vec3 near = new Vec3(Mth.clamp(at.x, wagon.minX, wagon.maxX), Mth.clamp(at.y, wagon.minY, wagon.maxY), Mth.clamp(at.z, wagon.minZ, wagon.maxZ));
        Vec3 off = at.subtract(near);
        double distance = off.length();
        Vec3 out = (distance < 0.01 ? at.subtract(wagon.getCenter()) : off).normalize();
        double part = Mth.clamp((double) (age - turns) / (lifetime - turns), 0, 1);
        double wanted = Mth.lerp(part * part * (3 - 2 * part), from, to);
        axis = axis.add(random.nextGaussian() * 0.12, random.nextGaussian() * 0.12, random.nextGaussian() * 0.12).normalize();
        Vec3 wish = axis.cross(out).scale(speed).add(out.scale(Mth.clamp((wanted - distance) * 0.2, -0.16, 0.16)))
            .add(0, Math.max(0, wagon.minY + 0.1 - at.y) * 0.2 - Math.max(0, at.y - wagon.maxY - 0.6) * 0.08, 0);
        flight = flight.lerp(wish, 0.22);
        at = at.add(flight);
        place();
    }

    @Override
    public float getQuadSize(float partialTick) {
        float now = age + partialTick, grown = now / GROWS, left = Math.min((lifetime - now) / SHRINKS, 1 - (float) ending / SHRINKS);
        return quadSize * nearness * Mth.clamp(Math.min(grown, left), 0, 1);
    }
}
