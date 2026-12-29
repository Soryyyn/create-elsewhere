package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import java.util.function.Supplier;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A chip off the ground beside a train that is about to go. It hangs in the air, and is torn along where the train was. */
final class HungChip extends TerrainParticle {
    /** What the air around the train does. If the train stays after all, what hangs in it falls. */
    enum Air { SHAKES, FLOATS, RUSHES_IN, FALLS }

    static final int RUSHES = 8;
    private final Supplier<Air> air;
    private final double ground, height;
    private final Vec3 into;
    private @Nullable Vec3 from;
    private final int light;
    private int rushed;

    HungChip(ClientLevel level, Vec3 at, BlockState state, BlockPos pos, double height, Vec3 into, Supplier<Air> air) {
        super(level, at.x, at.y, at.z, 0, 0, 0, state, pos);
        this.air = air;
        this.into = into;
        ground = at.y;
        this.height = at.y + height;
        yd = 0;
        light = LightCoordsUtil.getLightCoords(level, pos.above());
        quadSize *= 1 + random.nextFloat() * 1.8F;
    }

    /** As bright as where it came from: on its way to the train it may pass through a platform. */
    @Override
    public int getLightCoords(float partialTick) {
        return light;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        switch (air.get()) {
            case SHAKES -> setPos(x + random.nextGaussian() * 0.012, y + (height - y) * 0.14, z + random.nextGaussian() * 0.012);
            case FLOATS -> setPos(x, y + PassageView.FLOATS, z);
            case RUSHES_IN -> {
                if (from == null)
                    from = new Vec3(x, y, z);
                if (++rushed > RUSHES)
                    remove();
                Vec3 now = from.lerp(into, Mth.square(Math.min(1, (double) rushed / RUSHES)));
                setPos(now.x, now.y, now.z);
            }
            case FALLS -> {
                yd -= 0.05;
                setPos(x, y + yd, z);
                if (y < ground)
                    remove();
            }
        }
    }
}
