package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.Gusts;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DestabilizerBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The hood of a Destabilizer: it frosts over as the block fills, slams down on the Basin, shakes harder the longer it pulls
 * while the air rushes in at its rim, and lets go with steam all round.
 */
public class DestabilizerHood extends AnimationBehaviour<DestabilizerBlockEntity> {
    /** Pixels it shakes as it starts to pull, and how many more at the end. */
    private static final float SHAKES = 0.12F, MORE = 0.5F;
    private static final int LANDING_JETS = 3, BLAST_JETS = 5, FLAKES = 12, SPECKS = 5;
    /** With frost this thick, a flake would fall off it every tick. */
    private static final int SNOWS = 110;
    private float down, before, fell, rose, from;

    public DestabilizerHood(DestabilizerBlockEntity destabilizer) {
        super(destabilizer);
    }

    /** From 0, up under the block, to 1, on the Basin. */
    float down(float partialTick) {
        return Mth.lerp(partialTick, before, down);
    }

    /** Pixels it shakes now. */
    float shake() {
        return down >= 1 && blockEntity.working() ? shake(blockEntity.progress()) : 0;
    }

    static float shake(float progress) {
        return SHAKES + MORE * progress;
    }

    /** The frost on it: a level every third of what it can hold, the thickest only once that is enough for a stroke. */
    public int frost() {
        return blockEntity.pulls() ? Frost.THICKEST : Math.min(Frost.THICKEST - 1, (PressureHolder.dial(blockEntity.full()) + 2) / 3);
    }

    @Override
    public void tickAnimation() {
        before = down;
        Level level = getLevel();
        if (level == null)
            return;
        if (blockEntity.lowered())
            fall(level);
        else if (down > 0)
            rise(level);
        if (shake() > 0)
            drawIn(level);
        snow(level);
        Gusts.creak(level, getPos(), blockEntity.strength(), blockEntity.size());
    }

    private void fall(Level level) {
        rose = 0;
        if (down >= 1)
            return;
        fell = Math.min(1, fell + 1F / DestabilizerBlockEntity.FALLS);
        down = Math.max(down, fell * fell);
        if (down >= 1)
            Gusts.ring(level, rim(), 0.4, LANDING_JETS, 0.1);
    }

    private void rise(Level level) {
        if (rose == 0) {
            from = down;
            fell = 0;
            blast(level);
        }
        rose = Math.min(1, rose + 1F / DestabilizerBlockEntity.RISES);
        down = rose >= 1 ? 0 : from * (1 - Mth.smoothstep(rose));
        if (down == 0)
            rose = 0;
    }

    private void blast(Level level) {
        RandomSource random = level.getRandom();
        Vec3 rim = rim();
        Gusts.ring(level, rim, 0.4, BLAST_JETS, 0.25);
        for (int i = 0; i < FLAKES; i++) {
            float angle = random.nextFloat() * Mth.TWO_PI, fast = 0.1F + random.nextFloat() * 0.15F;
            level.addParticle(DepthsParticles.SNOW, rim.x + Mth.cos(angle) * 0.5, rim.y, rim.z + Mth.sin(angle) * 0.5,
                Mth.cos(angle) * fast, 0.05, Mth.sin(angle) * fast);
        }
        for (int i = 0; i < SPECKS; i++)
            level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_RISE, rim.x + (random.nextFloat() - 0.5) * 0.6, rim.y - 0.2,
                rim.z + (random.nextFloat() - 0.5) * 0.6, 0, 0, 0);
    }

    /** Air on its way in under the rim, from about a block away. */
    private void drawIn(Level level) {
        RandomSource random = level.getRandom();
        if (random.nextFloat() > 0.18F + 0.25F * blockEntity.progress())
            return;
        float angle = random.nextFloat() * Mth.TWO_PI, away = 1.1F + random.nextFloat() * 0.3F;
        Vec3 rim = rim();
        level.addParticle(ParticleTypes.WHITE_SMOKE, rim.x + Mth.cos(angle) * away, rim.y + (random.nextFloat() - 0.3) * 0.5,
            rim.z + Mth.sin(angle) * away, -Mth.cos(angle) * 0.09, 0, -Mth.sin(angle) * 0.09);
    }

    /** Snow off a side of the hood, more the thicker its frost. */
    private void snow(Level level) {
        RandomSource random = level.getRandom();
        if (random.nextInt(SNOWS) >= frost())
            return;
        Direction side = Direction.from2DDataValue(random.nextInt(4));
        double along = (random.nextDouble() - 0.5) * 0.8;
        Vec3 at = Vec3.atBottomCenterOf(getPos()).add(0, -0.2 - down * DestabilizerParts.TRAVELS / 16, 0).relative(side, 0.49)
            .relative(side.getClockWise(), along);
        level.addParticle(DepthsParticles.SNOW, at.x, at.y, at.z, 0, 0, 0);
    }

    /** The middle of the Basin's rim. */
    private Vec3 rim() {
        return Vec3.atBottomCenterOf(getPos().below()).add(0, 0.05, 0);
    }
}
