package io.github.soryyyn.sticky.client.tracks;

import com.zurrtum.create.content.trains.track.TrackBlock;
import com.zurrtum.create.content.trains.track.TrackShape;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Where the rails of a track block are, measured from Create's track models, so the honey can sit on them. A track
 * block has one way through it, or two on a crossing. Each way has a frame: its origin on the track's centre line in
 * the middle of the block, +z along the track, +y up from the track bed. In it the two rails run along z at
 * x = +-{@link #GAUGE}, their tops {@link #CAP} wide at y = {@link Way#top()}, for z from -{@link Way#half()} to
 * +{@link Way#half()}. Create's tracks are three blocks wide, so the rails lie over the blocks either side.
 */
public final class HoneyedTrackRails {
    /** How far either side of the centre line the middle of a rail is. */
    public static final float GAUGE = 0.966f;
    /** How wide the top of a rail is. */
    public static final float CAP = 0.25f;
    /** The tops of the rails over the track bed: on flat track from the bottom of the block, on a slope square to it. */
    private static final float FLAT_TOP = 0.343f;
    private static final float SLOPE_TOP = 0.278f;

    private HoneyedTrackRails() {
    }

    /** One way through a track block: its frame (relative to the block's corner), its rails' top, half its length. */
    public record Way(Matrix4f frame, float top, float half) {
        /** A point in this way's frame, in the world. */
        public Vec3 at(BlockPos pos, float x, float y, float z) {
            Vector3f v = frame.transformPosition(x, y, z, new Vector3f());
            return new Vec3(pos.getX() + v.x, pos.getY() + v.y, pos.getZ() + v.z);
        }
    }

    /** The ways through a track block; none if it isn't a track with a shape. */
    public static List<Way> of(BlockState state) {
        List<Way> ways = new ArrayList<>();
        if (!state.hasProperty(TrackBlock.SHAPE))
            return ways;
        TrackShape shape = state.getValue(TrackBlock.SHAPE);
        if (shape == TrackShape.NONE)
            return ways;
        for (Vec3 axis : shape.getAxes()) {
            double flat = Math.sqrt(axis.x * axis.x + axis.z * axis.z);
            if (flat < 1.0E-4)
                continue;
            boolean slope = Math.abs(axis.y) > 1.0E-4;
            // turn +z to the track's heading, then tilt it up the slope
            Matrix4f frame = new Matrix4f().translate(0.5f, slope ? 0.5f : 0f, 0.5f)
                .rotateY((float) Math.atan2(axis.x, axis.z))
                .rotateX((float) -Math.atan2(axis.y, flat));
            ways.add(new Way(frame, slope ? SLOPE_TOP : FLAT_TOP, (float) axis.length() / 2));
        }
        return ways;
    }

    /** A random spot on top of one of the rails, in the world. */
    public static Vec3 onRail(BlockPos pos, List<Way> ways, RandomSource random, float above) {
        Way way = ways.get(random.nextInt(ways.size()));
        float x = (random.nextBoolean() ? GAUGE : -GAUGE) + (random.nextFloat() - 0.5f) * CAP;
        return way.at(pos, x, way.top() + above, (random.nextFloat() * 2 - 1) * way.half());
    }

    /** A random spot just off the side of one of the rails' tops, where a drip would hang, in the world. */
    public static Vec3 offRail(BlockPos pos, List<Way> ways, RandomSource random) {
        Way way = ways.get(random.nextInt(ways.size()));
        float x = (random.nextBoolean() ? GAUGE : -GAUGE) + (random.nextBoolean() ? 1 : -1) * (CAP / 2 + 0.03f);
        return way.at(pos, x, way.top() - 0.04f, (random.nextFloat() * 2 - 1) * way.half());
    }
}
