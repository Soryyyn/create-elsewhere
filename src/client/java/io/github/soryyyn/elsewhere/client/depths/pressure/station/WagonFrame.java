package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import net.minecraft.world.phys.Vec3;

/** Where a wagon that stands still is in the world, and which way its three axes point. It may be gone by the time one asks. */
record WagonFrame(Vec3 zero, Vec3 right, Vec3 up, Vec3 back) {
    static WagonFrame of(CarriageContraptionEntity wagon) {
        Vec3 zero = wagon.toGlobalVector(Vec3.ZERO, 1);
        return new WagonFrame(zero, wagon.toGlobalVector(new Vec3(1, 0, 0), 1).subtract(zero), wagon.toGlobalVector(new Vec3(0, 1, 0), 1).subtract(zero),
            wagon.toGlobalVector(new Vec3(0, 0, 1), 1).subtract(zero));
    }

    Vec3 place(double x, double y, double z) {
        return zero.add(right.scale(x)).add(up.scale(y)).add(back.scale(z));
    }
}
