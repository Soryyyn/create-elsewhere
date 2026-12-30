package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import io.github.soryyyn.elsewhere.client.depths.pressure.station.Skin.Spot;
import io.github.soryyyn.elsewhere.client.particle.BrightSpeck;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A speck of Unstable Matter that swerves around a wagon, or floats over the track where one will be, then flies to a spot on the wagon and sticks there.
 * Once the train is gone or has come it lets go.
 */
final class SwarmSpeck extends BrightSpeck {
    static final int GROWS = 5, SHRINKS = 8;
    /** Older than that it was forgotten. */
    private static final int LONGEST = 600;
    /** The part of them that stays for a while where a train was, on its roof, where they would draw a line across the sky, and on one that has come. */
    private static final float LEFT = 0.45F, ROOF = 0.2F, STAYS = 0.12F;
    private final Swarm swarm;
    /** How far off the wagon it swerves, or as a negative number how high it floats up. */
    private final double off;
    private final double speed;
    private final int lands, flies;
    private Vec3 at, before = Vec3.ZERO, way = Vec3.ZERO, axis;
    private @Nullable Spot spot;
    private Vec3 from = Vec3.ZERO, fast = Vec3.ZERO;
    /** The ticks it has been flying to its spot, those since it let go, and those it has left then. */
    private int flown, free, left;
    private float then = 1;

    /** @param lands the ticks from now at which it is on the wagon, at the latest: a train that comes calls it earlier */
    SwarmSpeck(ClientLevel level, Swarm swarm, Vec3 start, double off, int lands, float size, TextureAtlasSprite sprite) {
        super(level, swarm.place.zero().x, swarm.place.zero().y, swarm.place.zero().z, sprite);
        this.swarm = swarm;
        this.off = off;
        this.lands = lands;
        at = start;
        flies = off < 0 ? 11 + random.nextInt(9) : 14 + random.nextInt(9);
        speed = 0.08 + random.nextDouble() * 0.08;
        axis = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
        lifetime = LONGEST;
        quadSize = size;
        move();
        xo = x;
        yo = y;
        zo = z;
    }

    private void move() {
        Vec3 there = swarm.place.place(at.x, at.y, at.z);
        setPos(there.x, there.y, there.z);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        before = at;
        if (age++ > LONGEST || left > 0 && free >= left) {
            remove();
            return;
        }
        if (left == 0 && (swarm.over || swarm.off))
            letGo();
        if (left > 0) {
            free++;
            at = at.add(way);
            way = way.scale(0.97);
        } else if (flown > 0 || age >= lands - flies || swarm.pulls && random.nextInt(4) == 0)
            fly();
        else if (off < 0)
            rise();
        else
            swerve();
        move();
    }

    private void letGo() {
        then = grown(0);
        boolean stays = flown == flies && random.nextFloat() < (swarm.comes ? STAYS : spot.out().y > 0 ? ROOF : LEFT);
        left = swarm.off ? SHRINKS : stays ? 16 + random.nextInt(24) : 2 + random.nextInt(3);
        double up = swarm.comes ? 0.03 : 0.006;
        way = new Vec3(random.nextGaussian() * 0.01, up + random.nextGaussian() * 0.006, random.nextGaussian() * 0.01);
    }

    private void fly() {
        if (spot == null) {
            Skin skin = swarm.skin;
            spot = skin == null ? null : skin.any(random);
            if (spot == null) {
                AABB box = swarm.place.box();
                spot = new Spot(new Vec3(Mth.lerp(random.nextDouble(), box.minX, box.maxX), Mth.lerp(random.nextDouble(), box.minY, box.maxY), box.getCenter().z), Vec3.ZERO);
            }
            from = at;
            fast = way.scale(flies);
        }
        if (flown < flies)
            flown++;
        double part = (double) flown / flies, two = part * part, three = two * part;
        Vec3 end = spot.out().scale(-0.12 * flies);
        at = from.scale(2 * three - 3 * two + 1).add(fast.scale(three - 2 * two + part)).add(spot.at().scale(3 * two - 2 * three)).add(end.scale(three - two));
        way = at.subtract(before);
    }

    private void rise() {
        double part = Math.min(1, age / 40.0), was = Math.min(1, (age - 1) / 40.0);
        double up = -off * (part * (2 - part) - was * (2 - was));
        way = new Vec3(Mth.sin((float) (age * speed + axis.x * 9)) * 0.004, up + Mth.sin((float) (age * speed + axis.y * 9)) * 0.004, Mth.cos((float) (age * speed + axis.z * 9)) * 0.004);
        at = at.add(way);
    }

    private void swerve() {
        AABB wagon = swarm.place.box();
        Vec3 near = new Vec3(Mth.clamp(at.x, wagon.minX, wagon.maxX), Mth.clamp(at.y, wagon.minY, wagon.maxY), Mth.clamp(at.z, wagon.minZ, wagon.maxZ));
        Vec3 away = at.subtract(near);
        double distance = away.length();
        Vec3 out = (distance < 0.01 ? at.subtract(wagon.getCenter()) : away).normalize();
        axis = axis.add(random.nextGaussian() * 0.12, random.nextGaussian() * 0.12, random.nextGaussian() * 0.12).normalize();
        Vec3 wish = axis.cross(out).scale(speed).add(out.scale(Mth.clamp((off - distance) * 0.2, -0.16, 0.16)))
            .add(0, Math.max(0, wagon.minY + 0.1 - at.y) * 0.2 - Math.max(0, at.y - wagon.maxY - 0.6) * 0.08, 0);
        way = way.lerp(wish, 0.22);
        at = at.add(way);
    }

    private float grown(float partial) {
        return Mth.clamp((age + partial) / GROWS, 0, 1);
    }

    @Override
    public float getQuadSize(float partial) {
        float now = left == 0 ? grown(partial) : then * Mth.clamp((left - free - partial) / Math.min(left, SHRINKS), 0, 1);
        return quadSize * nearness * now;
    }
}
