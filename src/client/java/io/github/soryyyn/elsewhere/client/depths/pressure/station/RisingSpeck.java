package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import io.github.soryyyn.elsewhere.client.particle.BrightSpeck;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A speck of Unstable Matter that comes off a station and floats up, slower and slower. */
final class RisingSpeck extends BrightSpeck {
    private final double height, driftX, driftZ;
    private final Vec3 start;

    RisingSpeck(ClientLevel level, Vec3 start, double height, int life, float size, TextureAtlasSprite sprite) {
        super(level, start.x, start.y, start.z, sprite);
        this.start = start;
        this.height = height;
        driftX = random.nextGaussian() * 0.12;
        driftZ = random.nextGaussian() * 0.12;
        lifetime = life;
        quadSize = size;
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
        double part = (double) age / lifetime;
        setPos(start.x + driftX * part, start.y + height * part * (2 - part), start.z + driftZ * part);
    }

    @Override
    public float getQuadSize(float partial) {
        float now = age + partial;
        return quadSize * nearness * Mth.clamp(Math.min(now / SwarmSpeck.GROWS, (lifetime - now) / SwarmSpeck.SHRINKS), 0, 1);
    }
}
