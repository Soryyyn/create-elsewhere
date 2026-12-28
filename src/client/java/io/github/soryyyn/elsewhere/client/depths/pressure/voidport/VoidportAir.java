package io.github.soryyyn.elsewhere.client.depths.pressure.voidport;

import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.client.ponder.api.level.PonderLevel;
import io.github.soryyyn.elsewhere.client.depths.pressure.Gusts;
import io.github.soryyyn.elsewhere.client.depths.pressure.voidport.VoidportLook.Frame;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.Act;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.VoidportBlock;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.VoidportBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** How far a Voidport's doors are, and the air around them: frost that races in past them, matter that bursts out, and steam as they open. */
public class VoidportAir extends AnimationBehaviour<VoidportBlockEntity> {
    private static final int[] FROST = {0xFFFFFF, 0xCFE4F2, 0xAFC8E2}, VIOLETS = {0x6A48C4, 0x8A63E0, 0xB08CF5};
    /** Specks that burst out at each door as a package comes apart, and as one is together again, and those that rise from where it was. */
    private static final int APART = 32, TOGETHER = 14, RISE = 8;
    /** Ticks its clock may jump by and still go through all that happens in between. */
    private static final int SKIPS = 4;
    private @Nullable Act act;
    private int before, now;

    public VoidportAir(VoidportBlockEntity voidport) {
        super(voidport);
    }

    /** What it looks like in the middle of a tick. */
    Frame frame(float partialTick) {
        boolean loaded = blockEntity.pieces() > 0;
        Frame next = VoidportLook.frame(act, now, loaded);
        return act == null || before == now ? next : VoidportLook.frame(act, before, loaded).to(next, partialTick);
    }

    @Override
    public void tickAnimation() {
        Act does = blockEntity.act();
        int tick = does == null ? 0 : blockEntity.tick(does);
        boolean jumps = does != act || tick < now || tick > now + SKIPS;
        before = jumps ? tick : now;
        Level level = getLevel();
        if (does != null && (level instanceof ClientLevel || level instanceof PonderLevel))
            for (int at = jumps ? tick : now + 1; at <= tick; at++)
                blow(level, does, at);
        act = does;
        now = tick;
        if (level instanceof ClientLevel)
            Gusts.creak(level, getPos(), blockEntity.strength(), blockEntity.size());
    }

    private void blow(Level level, Act act, int tick) {
        RandomSource random = level.getRandom();
        boolean sends = act == Act.SENDS;
        for (int mouth = -1; mouth <= 1; mouth += 2) {
            float strain = act.strain(tick);
            for (float more = strain == 0 ? 0 : 1 + 6 * strain; more > random.nextFloat(); more--)
                speck(level, DepthsParticles.RUSHED_IN, sends ? FROST : VIOLETS, mouth, random,
                    new Vec3(mouth, random.nextFloat() * 0.75, (random.nextFloat() - 0.5) * 1.9), Mth.lerp(random.nextFloat(), 0.6F, 1.6F));
            if (tick == (sends ? act.sucked : act.opens + 1))
                for (int i = 0; i < (sends ? APART : TOGETHER); i++)
                    speck(level, DepthsParticles.FLUNG_OUT, VIOLETS, mouth, random,
                        new Vec3(mouth, random.nextFloat() * 0.9, (random.nextFloat() - 0.5) * 1.8), Mth.lerp(random.nextFloat(), 0.4F, 1.6F));
            if (tick == act.opens)
                Gusts.jet(level, foot().add(turned(new Vec3(mouth * 0.55, -0.1, 0))), turned(new Vec3(mouth, 0.05, 0)));
        }
        if (sends && tick == act.opens)
            for (int i = 0; i < RISE; i++)
                add(level, ElsewhereParticleTypes.UNSTABLE_MATTER_RISE,
                    new Vec3((random.nextFloat() - 0.5) * 0.7, 0.05 + random.nextFloat() * 0.4, (random.nextFloat() - 0.5) * 0.5), new Vec3(0, 0.01, 0));
    }

    /** One between a gap of that door and so far off it that way. Most gaps are at the door's foot, the others at its sides. */
    private void speck(Level level, ParticleType<ColorParticleOption> type, int[] colours, int mouth, RandomSource random, Vec3 way, float far) {
        Vec3 gap = random.nextInt(4) > 0 ? new Vec3(mouth * 0.42, -0.16, (random.nextFloat() - 0.5) * 0.66)
            : new Vec3(mouth * 0.42, random.nextFloat() * 0.6 - 0.1, random.nextBoolean() ? 0.36 : -0.36);
        add(level, ColorParticleOption.create(type, ARGB.opaque(colours[random.nextInt(colours.length)])), gap, way.normalize().scale(far));
    }

    private void add(Level level, ParticleOptions speck, Vec3 at, Vec3 way) {
        Vec3 from = foot().add(turned(at)), to = turned(way);
        level.addParticle(speck, from.x, from.y, from.z, to.x, to.y, to.z);
    }

    private Vec3 foot() {
        return Vec3.atBottomCenterOf(getPos());
    }

    /** From along x to along its belt. */
    private Vec3 turned(Vec3 along) {
        return blockEntity.getBlockState().getValue(VoidportBlock.AXIS) == Direction.Axis.X ? along : new Vec3(along.z, along.y, along.x);
    }
}
