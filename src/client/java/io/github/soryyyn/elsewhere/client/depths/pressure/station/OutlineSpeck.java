package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.particle.BrightSpeck;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** One speck of the outline a wagon leaves in the air: it may fly there first, stands still, then the blow takes it along and it shrinks away. */
final class OutlineSpeck extends BrightSpeck {
    private final Vec3 from, at, way;
    private final int comes, stands, flies, colour;

    /** Flies there within the first number of ticks and is taken along by the blow at the second one. */
    OutlineSpeck(ClientLevel level, Vec3 from, Vec3 at, Vec3 way, int comes, int blow, int colour) {
        super(level, from.x, from.y, from.z, Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES)
            .getSprite(CreateElsewhere.asResource("void_mote")));
        this.from = from;
        this.at = at;
        this.way = way;
        this.comes = comes;
        this.colour = colour;
        stands = blow - comes;
        flies = 9 + random.nextInt(12);
        lifetime = blow + flies;
        quadSize = 0.045F + random.nextFloat() * 0.03F;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        int flown = age - comes - stands;
        Vec3 now = at;
        if (age < comes)
            now = from.lerp(at, Mth.square((double) age / comes));
        else if (flown > 0) {
            double left = 1 - (double) flown / flies;
            now = at.add(way.scale(1 - left * left * left));
        }
        setPos(now.x, now.y, now.z);
        // white as it appears, then its own colour
        int lit = ARGB.srgbLerp(Mth.clamp((age - comes) / 5F, 0, 1), 0xFFFFFFFF, 0xFF000000 | colour);
        setColor(ARGB.redFloat(lit), ARGB.greenFloat(lit), ARGB.blueFloat(lit));
    }

    @Override
    public float getQuadSize(float partialTick) {
        float left = (lifetime - age - partialTick) / flies * 1.5F, grown = comes == 0 ? 1 : (age + partialTick) / 3;
        return quadSize * nearness * Mth.clamp(Math.min(left, grown), 0, 1);
    }
}
