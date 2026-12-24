package io.github.soryyyn.elsewhere.client.depths.pressure.intake;

import io.github.soryyyn.elsewhere.depths.pressure.intake.Draught;
import io.github.soryyyn.elsewhere.depths.pressure.intake.Draught.Cell;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** A speck of dust that goes where the air goes. */
class MoteParticle extends TerrainParticle {
    private static final int LIVES = 70, FADES = 6;
    private static final double SPEED = 0.08, SWAYS = 0.012;
    private final IntakeBlockEntity intake;
    private float farness = 1;

    MoteParticle(ClientLevel level, IntakeBlockEntity intake, double x, double y, double z) {
        super(level, x, y, z, 0, 0, 0, Blocks.CALCITE.defaultBlockState());
        this.intake = intake;
        float shade = 0.62F + random.nextFloat() * 0.3F;
        setColor(shade, shade, shade);
        setParticleSpeed(0, 0, 0);
        quadSize = 0.018F + random.nextFloat() * random.nextFloat() * 0.045F;
        lifetime = LIVES;
        gravity = 0;
        hasPhysics = false;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        Draught draught = intake.draught();
        Vec3 at = new Vec3(x, y, z);
        Cell cell = draught == null ? null : draught.at(BlockPos.containing(at));
        if (age++ >= lifetime || cell == null) {
            remove();
            return;
        }
        Vec3 to = draught.way(cell, at).scale(SPEED * Math.max(1, intake.pulls()) * draught.pull(draught.togo(cell, at)));
        xd += (to.x - xd) * 0.2 + (random.nextDouble() - 0.5) * SWAYS;
        yd += (to.y - yd) * 0.2 + (random.nextDouble() - 0.5) * SWAYS;
        zd += (to.z - zd) * 0.2 + (random.nextDouble() - 0.5) * SWAYS;
        move(xd, yd, zd);
    }

    /** Smaller the closer it is to the eye: right before it, it would be a big plain square. */
    @Override
    protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation, float x, float y, float z, float partialTick) {
        farness = Mth.clamp((Mth.sqrt(x * x + y * y + z * z) - 1) / 5, 0, 1);
        super.extractRotatedQuad(state, rotation, x, y, z, partialTick);
    }

    /** Comes and goes instead of popping up. */
    @Override
    public float getQuadSize(float partialTick) {
        float now = age + partialTick;
        return quadSize * farness * Mth.clamp(Math.min(now, lifetime - now) / FADES, 0, 1);
    }
}
