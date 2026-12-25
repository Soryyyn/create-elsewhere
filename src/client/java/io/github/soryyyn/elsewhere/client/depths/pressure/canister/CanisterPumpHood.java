package io.github.soryyyn.elsewhere.client.depths.pressure.canister;

import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity.Work;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The hood of a Canister Pump and the leather over it. The hood drops on the canister, and with each stroke the leather is squeezed: thinner the
 * fuller the canister is. When the hood lets go the leather fills up again. All sizes are in pixels.
 */
public class CanisterPumpHood extends AnimationBehaviour<CanisterPumpBlockEntity> {
    /** How high the hood's lip hangs, and how high it is on the canister. */
    static final float RESTS = 22, GRIPS = 12.7F;
    private static final float WIDE = 10, THIN = 4.5F, SQUEEZE = 0.15F, SHAKE = 0.3F;
    /** Ticks a stroke takes, those of it in which something moves, and those after the last flow in which it still pumps. */
    private static final int STROKE = 20, PUMPS = 5, FLOWS = 25;
    /** Ticks the hood stays down while the leather fills up again, and those in which flakes still fall off it. */
    private static final int LINGERS = 3, THAWS = 20;
    private static final int LANDS = 8, BLAST = 12, SPECKS = 3;
    /** With a canister nearly full, a flake would fall every so many ticks, and just after that. */
    private static final int SNOWS = 110, THAWING = 36;
    private static final int[] FROST = {0xFFFFFF, 0xCFE4F2, 0xAFC8E2};
    private float lip = RESTS, lipBefore = RESTS, squeezed, squeezedBefore, full, last;
    private int fell, loosed = THAWS, flows, stroke = STROKE;
    private boolean fills;

    public CanisterPumpHood(CanisterPumpBlockEntity pump) {
        super(pump);
    }

    float lip(float partialTick) {
        return Mth.lerp(partialTick, lipBefore, lip);
    }

    float leather(float partialTick) {
        return Mth.lerp(Mth.lerp(partialTick, squeezedBefore, squeezed), WIDE, THIN);
    }

    /** How far the hood and the canister are off their middle. */
    float shake(float time) {
        return stroke < PUMPS ? SHAKE * Mth.cos(time * Mth.PI) : 0;
    }

    private boolean isDown() {
        return fell >= CanisterPumpBlockEntity.FALLS;
    }

    @Override
    public void tickAnimation() {
        lipBefore = lip;
        squeezedBefore = squeezed;
        Level level = getLevel();
        if (level == null)
            return;
        if (blockEntity.grips())
            work(level);
        else
            letGo(level);
        full += Mth.clamp((isDown() ? last : 0) - full, -1F / LINGERS, 1F / LINGERS);
        squeezed = Mth.clamp(full + (fills ? 1 : -1) * squeeze(), 0, 1);
    }

    /** More squeezed at the start of a stroke, and then less and less. */
    private float squeeze() {
        return stroke < 4 ? SQUEEZE * Mth.smoothstep(stroke / 3F) : Math.max(0, SQUEEZE - (stroke - 3) * 0.02F);
    }

    private void work(Level level) {
        loosed = 0;
        float holds = VacuumCanisterItem.full(blockEntity.canister());
        if (!isDown()) {
            fell++;
            lip = Math.min(lip, Mth.lerp(Mth.square((float) fell / CanisterPumpBlockEntity.FALLS), RESTS, GRIPS));
            last = holds;
            if (isDown())
                for (int i = 0; i < LANDS; i++)
                    speck(level, DepthsParticles.FLUNG_OUT, 0.2F, 0.5F);
            return;
        }
        if (holds != last) {
            fills = holds > last;
            flows = FLOWS;
            last = holds;
        }
        flows--;
        if (++stroke >= STROKE)
            stroke = flows > 0 ? 0 : STROKE;
        if (stroke == 0)
            level.playLocalSound(getPos(), ElsewhereSounds.CANISTER_PUMP_STROKE, SoundSource.BLOCKS, 0.25F, 0.6F + level.getRandom().nextFloat() * 0.1F, false);
        if (stroke < PUMPS - 1)
            for (int i = 0; i < SPECKS; i++)
                speck(level, fills ? DepthsParticles.RUSHED_IN : DepthsParticles.FLUNG_OUT, 0.5F, 1.1F);
        if (blockEntity.work() == Work.FILLS && level.getRandom().nextInt(SNOWS) < (holds > 0.9F ? 3 : holds > 0.75F ? 2 : holds > 0.6F ? 1 : 0))
            flake(level);
    }

    private void letGo(Level level) {
        if (isDown())
            for (int i = 0; i < BLAST; i++)
                speck(level, DepthsParticles.FLUNG_OUT, 0.4F, 1.1F);
        fell = 0;
        flows = 0;
        stroke = STROKE;
        if (loosed >= THAWS)
            return;
        loosed++;
        if (loosed > LINGERS)
            lip = Math.max(lip, Math.min(RESTS, GRIPS + Mth.square(loosed - LINGERS) * 0.6F));
        if (blockEntity.work() == Work.FILLS && last > 0.9F && (loosed <= 2 || level.getRandom().nextInt(THAWING) < (loosed < 8 ? 3 : 1)))
            flake(level);
    }

    /** Air on its way in under the hood's lip, or out. */
    private void speck(Level level, ParticleType<ColorParticleOption> type, float near, float far) {
        RandomSource random = level.getRandom();
        float turn = random.nextFloat() * Mth.TWO_PI;
        Vec3 way = new Vec3(Mth.cos(turn), (random.nextFloat() - 0.4F) * 0.6F, Mth.sin(turn)), rim = edge(way, 0.4, lip);
        Vec3 to = way.normalize().scale(Mth.lerp(random.nextFloat(), near, far));
        level.addParticle(ColorParticleOption.create(type, ARGB.opaque(FROST[random.nextInt(FROST.length)])), rim.x, rim.y, rim.z, to.x, to.y, to.z);
    }

    private void flake(Level level) {
        RandomSource random = level.getRandom();
        float turn = random.nextFloat() * Mth.TWO_PI;
        Vec3 at = edge(new Vec3(Mth.cos(turn), 0, Mth.sin(turn)), 6.5 / 16, lip + random.nextFloat() * 4 - 1);
        level.addParticle(DepthsParticles.SNOW, at.x, at.y, at.z, 0, 0, 0);
    }

    /** Where that way leaves a square of that half width round the middle, so many pixels up. */
    private Vec3 edge(Vec3 way, double half, float up) {
        double out = half / Math.max(Math.abs(way.x), Math.abs(way.z));
        return Vec3.atBottomCenterOf(getPos()).add(way.x * out, up / 16, way.z * out);
    }
}
