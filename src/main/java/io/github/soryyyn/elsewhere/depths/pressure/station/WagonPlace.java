package io.github.soryyyn.elsewhere.depths.pressure.station;

import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.content.trains.entity.CarriageContraption;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where a wagon stands in the world, or where it will: its blocks' box as the wagon sees it, where that has its zero and its three axes, and
 * which of them runs along the track.
 */
public record WagonPlace(AABB box, Vec3 zero, Vec3 right, Vec3 up, Vec3 back, Axis track) {
    static final StreamCodec<ByteBuf, WagonPlace> CODEC = StreamCodec.composite(
        StreamCodec.composite(Vec3.STREAM_CODEC, AABB::getMinPosition, Vec3.STREAM_CODEC, AABB::getMaxPosition, AABB::new), WagonPlace::box,
        Vec3.STREAM_CODEC, WagonPlace::zero, Vec3.STREAM_CODEC, WagonPlace::right, Vec3.STREAM_CODEC, WagonPlace::up,
        Vec3.STREAM_CODEC, WagonPlace::back, ByteBufCodecs.BOOL.map(x -> x ? Axis.X : Axis.Z, track -> track == Axis.X), WagonPlace::track, WagonPlace::new);

    public static WagonPlace of(CarriageContraptionEntity wagon, float partial) {
        Vec3 zero = wagon.toGlobalVector(Vec3.ZERO, partial);
        return new WagonPlace(blocks(wagon), zero, wagon.toGlobalVector(new Vec3(1, 0, 0), partial).subtract(zero),
            wagon.toGlobalVector(new Vec3(0, 1, 0), partial).subtract(zero), wagon.toGlobalVector(new Vec3(0, 0, 1), partial).subtract(zero), track(wagon));
    }

    /** Where it would stand with its anchor there, turned from the second of those points to the first: as Create turns it. */
    static WagonPlace standing(CarriageContraptionEntity wagon, Vec3 anchor, Vec3 first, Vec3 second) {
        Vec3 along = first.subtract(second);
        double yaw = Mth.atan2(along.z, along.x) * Mth.RAD_TO_DEG + 180, pitch = -Mth.atan2(along.y, along.horizontalDistance()) * Mth.RAD_TO_DEG;
        Turn turn = local -> VecHelper.rotate(VecHelper.rotate(VecHelper.rotate(local, wagon.getInitialYaw(), Axis.Y), pitch, Axis.Z), -yaw, Axis.Y);
        Vec3 zero = turn.of(new Vec3(-0.5, -0.5, -0.5)).add(anchor).add(0, 0.5, 0);
        return new WagonPlace(blocks(wagon), zero, turn.of(new Vec3(1, 0, 0)), turn.of(new Vec3(0, 1, 0)), turn.of(new Vec3(0, 0, 1)), track(wagon));
    }

    /** Not the contraption's own bounds: Create makes those as wide as a wagon is long, so that it can turn. */
    private static AABB blocks(CarriageContraptionEntity wagon) {
        return BoundingBox.encapsulatingPositions(wagon.getContraption().getBlocks().keySet()).map(AABB::of).orElse(wagon.getContraption().bounds);
    }

    private static Axis track(CarriageContraptionEntity wagon) {
        return ((CarriageContraption) wagon.getContraption()).getAssemblyDirection().getAxis();
    }

    public Vec3 place(double x, double y, double z) {
        return zero.add(right.scale(x)).add(up.scale(y)).add(back.scale(z));
    }

    /** The other way round: that point as the wagon sees it. */
    public Vec3 local(Vec3 point) {
        Vec3 off = point.subtract(zero);
        return new Vec3(off.dot(right), off.dot(up), off.dot(back));
    }

    public Vec3 middle() {
        Vec3 middle = box.getCenter();
        return place(middle.x, middle.y, middle.z);
    }

    private interface Turn {
        Vec3 of(Vec3 local);
    }
}
