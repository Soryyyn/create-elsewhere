package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.client.depths.pressure.Gusts;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The lid on a condenser's pot, which hops on the pressure while it cooks and lets steam out, more wildly over seething heat. */
public class CondenserLid extends AnimationBehaviour<CondenserBlockEntity> {
    /** How likely it hops in a tick it lies still, over kindled and over seething heat. */
    private static final float HOPS = 0.13F, SEETHING_HOPS = 0.26F;
    /** In pixels a tick, and the part of its speed it keeps when it bounces. */
    private static final float FALLS = 0.28F, BOUNCES = 0.35F;
    private float height, before, speed, side;

    public CondenserLid(CondenserBlockEntity condenser) {
        super(condenser);
    }

    /** Pixels above the pot. */
    float height(float partialTick) {
        return Mth.lerp(partialTick, before, height);
    }

    /** The side it tips to, in radians round the pot. */
    float side() {
        return side;
    }

    @Override
    public void tickAnimation() {
        Level level = getLevel();
        before = height;
        if (level == null)
            return;
        RandomSource random = level.getRandom();
        boolean cooks = blockEntity.getBlockState().getValue(CondenserBlock.COOKING);
        if (height > 0 || speed > 0) {
            fly(level, random);
            return;
        }
        if (cooks && random.nextFloat() < (blockEntity.heat() > 1 ? SEETHING_HOPS : HOPS))
            hop(level, random);
    }

    private void hop(Level level, RandomSource random) {
        speed = 0.75F + random.nextFloat() * 0.5F;
        side = random.nextFloat() * Mth.TWO_PI;
        Vec3 out = new Vec3(Mth.sin(side), 0, Mth.cos(side));
        Vec3 gap = Vec3.atBottomCenterOf(getPos()).add(out.scale(-0.22)).add(0, 0.92, 0);
        if (random.nextInt(3) == 0)
            Gusts.jet(level, gap, out.scale(-1).add(0, 0.6, 0));
        level.addParticle(ParticleTypes.WHITE_SMOKE, gap.x, gap.y, gap.z, -out.x * 0.05, 0.04, -out.z * 0.05);
    }

    private void fly(Level level, RandomSource random) {
        speed -= FALLS;
        height += speed;
        if (height > 0)
            return;
        height = 0;
        BlockPos pos = getPos();
        if (speed < -0.5F)
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, SoundEvents.COPPER_HIT, SoundSource.BLOCKS, 0.12F,
                1.3F + random.nextFloat() * 0.4F, false);
        speed = speed < -0.6F ? -speed * BOUNCES : 0;
    }
}
