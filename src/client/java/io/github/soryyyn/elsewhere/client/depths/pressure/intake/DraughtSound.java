package io.github.soryyyn.elsewhere.client.depths.pressure.intake;

import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.intake.Mouth;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The air that an Intake draws, louder and higher the harder it pulls, from the middle of its mouth. */
final class DraughtSound extends AbstractTickableSoundInstance {
    private static final float QUIET = 0.03F, LOUD = 0.4F, LOW = 0.75F, HIGH = 1.35F, EASES = 0.12F;
    private final Mouth intake;
    private final IntakeFlaps flaps;

    DraughtSound(Mouth intake, IntakeFlaps flaps) {
        super(ElsewhereSounds.INTAKE_DRAW, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.intake = intake;
        this.flaps = flaps;
        looping = true;
        volume = 0;
        pitch = LOW;
        move();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    private void move() {
        Vec3 middle = intake.middle();
        x = middle.x;
        y = middle.y;
        z = middle.z;
    }

    @Override
    public void tick() {
        float much = intake.isGone() || !intake.isLeader() ? 0 : flaps.step() / Pressure.DEEPEST;
        volume = Mth.lerp(EASES * (much == 0 ? 3 : 1), volume, LOUD * much);
        pitch = Mth.lerp(EASES, pitch, Mth.lerp(much, LOW, HIGH));
        if (much == 0 && volume < QUIET)
            stop();
        else
            move();
    }
}
