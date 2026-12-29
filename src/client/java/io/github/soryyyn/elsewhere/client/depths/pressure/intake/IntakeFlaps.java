package io.github.soryyyn.elsewhere.client.depths.pressure.intake;

import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.client.ponder.api.level.PonderLevel;
import io.github.soryyyn.elsewhere.client.depths.pressure.Gusts;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.intake.Draught;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.intake.Mouth;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The two flaps of an Intake: they click open a step for each strength of its vacuum, tremble under it, flinch at each thing that goes down, and
 * slam shut when it lets go, with steam out of the slit. Dust in the air shows where that goes.
 */
public class IntakeFlaps extends AnimationBehaviour<IntakeBlockEntity> {
    /** Degrees the flaps are open for each strength: the slit grows by 2 pixels for the first and by about one for each more. */
    private static final float[] ANGLES = new float[(int) Pressure.DEEPEST + 1];
    /** The way to the next step, and how far they bounce back open after a slam from all the way, each for a tick. */
    private static final float[] STEPS = {0.6F, 1.25F, 0.95F, 1}, SLAMS = {0.55F, 0, 0.07F, 0.035F, 0};
    /** What it has to fall short of a step by to go back one: else it would rattle. */
    private static final float BACK = 0.3F;
    private static final float TREMBLES = 1.2F, FLINCHES = 18;
    private static final int PUFFS = 9;
    /** Blocks of a wide mouth that steam and that draw dust as one would for each: more would hide it. */
    private static final int MOST = 12;

    static {
        for (int open = 1; open < ANGLES.length; open++)
            ANGLES[open] = (float) Math.toDegrees(Math.acos(1 - (2.2 + 0.95 * (open - 1)) / 12));
    }

    private int step, since, gulps = -1;
    private float from, angle, before, flinch, flinched;
    private @Nullable DraughtSound sound;

    public IntakeFlaps(IntakeBlockEntity intake) {
        super(intake);
    }

    /** Degrees they are open. */
    float angle(float partialTick, float time) {
        float open = Mth.lerp(partialTick, before, angle), much = open / ANGLES[ANGLES.length - 1];
        float trembles = TREMBLES * much * Mth.sin(time * 2.1F + getPos().hashCode() % 7);
        return Math.max(0, open + trembles - FLINCHES * much * Mth.lerp(partialTick, flinched, flinch));
    }

    /** The strength they stand open for. */
    public int step() {
        return step;
    }

    @Override
    public void tickAnimation() {
        Level level = getLevel();
        // A contraption has a level of its own, and moves its flaps itself
        if (level instanceof ClientLevel || level instanceof PonderLevel)
            tick(level, blockEntity);
    }

    /** Moves them a tick on, as that mouth has them. */
    void tick(Level level, Mouth mouth) {
        float pulls = mouth.pulls();
        if (gulps < 0)
            stand(Mth.floor(pulls));
        before = angle;
        since++;
        if (step > 0 && pulls < 1 - BACK)
            slam(level, mouth);
        else if (since >= STEPS.length)
            if (step < Pressure.DEEPEST && pulls >= step + 1)
                step(level, mouth, step + 1);
            else if (step > 1 && pulls < step - BACK)
                step(level, mouth, step - 1);
        angle = step > 0 ? Mth.lerp(STEPS[Math.min(since, STEPS.length - 1)], from, ANGLES[step]) : from * SLAMS[Math.min(since, SLAMS.length - 1)];
        flinched = flinch;
        flinch = gulps >= 0 && gulps != mouth.gulps() ? 1 : flinch * 0.6F;
        gulps = mouth.gulps();
        if (level instanceof ClientLevel world && mouth.isLeader())
            draw(world, mouth);
    }

    /** One that was open before it was loaded, or before a contraption took it or put it down, does not open again. */
    private void stand(int open) {
        step = open;
        since = STEPS.length;
        angle = from = ANGLES[open];
    }

    private void step(Level level, Mouth mouth, int to) {
        from = ANGLES[step];
        step = to;
        since = 0;
        play(level, mouth, ElsewhereSounds.INTAKE_CLICK, 0.35F, 0.8F + 0.04F * to);
    }

    private void slam(Level level, Mouth mouth) {
        float hard = angle / ANGLES[ANGLES.length - 1];
        from = angle;
        step = since = 0;
        play(level, mouth, ElsewhereSounds.INTAKE_SLAM, 0.3F + 0.6F * hard, 1.1F - 0.25F * hard);
        RandomSource random = level.getRandom();
        if (random.nextInt(mouth.width()) >= MOST)
            return;
        Vec3 way = mouth.way(), slit = mouth.centre().add(way.scale(0.5));
        Vec3 along = Math.abs(way.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(-way.z, 0, way.x).normalize();
        if (hard > 0.6F)
            Gusts.jet(level, slit, way);
        for (int i = 0; i < PUFFS * hard; i++) {
            Vec3 at = slit.add(along.scale(random.nextDouble() - 0.5)), out = way.scale(0.08 + random.nextDouble() * 0.2);
            level.addParticle(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, out.x + (random.nextDouble() - 0.5) * 0.12, out.y + (random.nextDouble() - 0.5) * 0.12,
                out.z + (random.nextDouble() - 0.5) * 0.12);
        }
    }

    /** One of a mouth is heard for all of it. */
    private static void play(Level level, Mouth mouth, SoundEvent event, float volume, float pitch) {
        Vec3 at = mouth.centre();
        if (mouth.isLeader())
            level.playLocalSound(at.x, at.y, at.z, event, SoundSource.BLOCKS, volume, pitch + level.getRandom().nextFloat() * 0.08F, false);
    }

    /** The dust and the sound of the air it draws. */
    private void draw(ClientLevel level, Mouth mouth) {
        Draught draught = mouth.draught();
        if (step == 0 || draught == null || draught.isEmpty())
            return;
        if (sound == null || sound.isStopped())
            Minecraft.getInstance().getSoundManager().play(sound = new DraughtSound(mouth, this));
        RandomSource random = level.getRandom();
        for (float left = 0.12F * step * Mth.sqrt(Math.min(MOST, mouth.width())); left > 0; left--) {
            if (random.nextFloat() >= left)
                continue;
            BlockPos pos = draught.cells().get(random.nextInt(draught.cells().size())).pos();
            Minecraft.getInstance().particleEngine.add(new MoteParticle(level, mouth, pos.getX() + random.nextDouble(),
                pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble()));
        }
    }
}
