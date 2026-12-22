package io.github.soryyyn.elsewhere.client.depths.life;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Where a shoal of tiny fish swims. The fish are particles, and each follows it in its own way. */
public final class Shoal {
    private static final int HIGHEST = -14, LOWEST = -112, FRIGHT = 30;
    /** Blocks a tick, unless something frightens it. */
    public static final double SPEED = 0.08;
    private static final double FAR = 80, NEAR = 9, FLIGHT = 0.55;
    private Vec3 middle, way;
    private int fright;
    private boolean gone;

    public Shoal(Vec3 middle, Vec3 way) {
        this.middle = middle;
        this.way = way.normalize();
    }

    /** In open air, some way off, or null if there is none. */
    static @Nullable Shoal near(ClientLevel level, Vec3 eye, RandomSource random) {
        double turn = random.nextDouble() * Mth.TWO_PI, off = 22 + random.nextDouble() * 24;
        Vec3 middle = new Vec3(eye.x + Math.cos(turn) * off, Mth.clamp(eye.y + random.nextInt(25) - 14, LOWEST, HIGHEST), eye.z + Math.sin(turn) * off);
        Vec3 way = new Vec3(random.nextGaussian(), 0, random.nextGaussian());
        return isOpen(level, middle) && isOpen(level, middle.add(way.normalize().scale(6))) ? new Shoal(middle, way) : null;
    }

    private static boolean isOpen(ClientLevel level, Vec3 at) {
        return level.isLoaded(BlockPos.containing(at)) && level.isEmptyBlock(BlockPos.containing(at));
    }

    /** @return whether it is still there */
    public boolean tick(ClientLevel level, Vec3 eye, RandomSource random) {
        gone = middle.distanceTo(eye) > FAR;
        if (middle.distanceTo(eye) < NEAR)
            frighten(eye);
        fright = Math.max(0, fright - 1);
        double up = Mth.clamp(way.y + random.nextGaussian() * 0.02, -0.25, 0.25);
        way = new Vec3(way.x, middle.y > HIGHEST ? -0.2 : middle.y < LOWEST ? 0.2 : up, way.z).yRot((float) random.nextGaussian() * 0.05f).normalize();
        if (!isOpen(level, middle.add(way.scale(5))))
            way = way.yRot(0.6f);
        middle = middle.add(velocity());
        return !gone;
    }

    /** All of it turns away from there at once. */
    public void frighten(Vec3 from) {
        if (fright > FRIGHT / 2)
            return;
        fright = FRIGHT;
        Vec3 away = middle.subtract(from);
        way = new Vec3(away.x, away.y * 0.4, away.z).normalize();
    }

    public Vec3 middle() {
        return middle;
    }

    /** Blocks a tick. */
    public Vec3 velocity() {
        return way.scale(Mth.lerp((double) fright * fright / (FRIGHT * FRIGHT), SPEED, FLIGHT));
    }

    public boolean isGone() {
        return gone;
    }
}
