package io.github.soryyyn.elsewhere.end;

import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.EndBlocks;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A pile of stones that walks, its upper stones afloat over a light. While a player looks straight at it, it is settled: a
 * heap of stones that keeps still. A hit makes it forget that and run.
 */
public class Cairn extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> SETTLED = SynchedEntityData.defineId(Cairn.class, EntityDataSerializers.BOOLEAN);
    private static final int LIGHT = 0xFFFA9A7C;
    private static final ParticleOptions MOTE = EndBloomBlock.mote(LIGHT);
    private static final int BOLT_TICKS = 100;

    /** When it last was looked at, or hit, in its own age. */
    private int lastSeen = -ElsewhereConfig.CAIRN_WARY_TICKS, boltUntil;
    /** Client: how far its stones are lifted, from 0 to 1. */
    private float lift = 1, liftBefore = 1;

    public Cairn(EntityType<? extends Cairn> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.2)
            .add(Attributes.ARMOR, 4).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    public static boolean canSpawn(EntityType<Cairn> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos,
        RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        return EntitySpawnReason.isSpawner(reason) || below.is(EndBlocks.STEPSTONE.turf()) || below.is(EndBlocks.STEPSTONE.pillar());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(SETTLED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new KeepStill());
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    public boolean isSettled() {
        return entityData.get(SETTLED);
    }

    /** Client: how far its stones are lifted, from 0 to 1. */
    public float lift(float partialTick) {
        return Mth.lerp(partialTick, liftBefore, lift);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (tickCount % 2 == 0 && isLookedAt(level))
            lastSeen = tickCount;
        boolean settle = tickCount >= boltUntil && tickCount - lastSeen < ElsewhereConfig.CAIRN_WARY_TICKS;
        if (settle == isSettled())
            return;
        entityData.set(SETTLED, settle);
        playSound(settle ? ElsewhereSounds.CAIRN_SETTLE : ElsewhereSounds.CAIRN_RISE, 0.5F, getVoicePitch());
    }

    private boolean isLookedAt(ServerLevel level) {
        double cone = 1 - Math.cos(Math.toRadians(ElsewhereConfig.CAIRN_LOOK_DEGREES));
        for (ServerPlayer player : level.players())
            if (!player.isSpectator() && player.closerThan(this, ElsewhereConfig.CAIRN_LOOK_BLOCKS)
                && isLookingAtMe(player, cone, false, true, getY(0.5)))
                return true;
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt)
            boltUntil = tickCount + BOLT_TICKS;
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide())
            return;
        liftBefore = lift;
        lift = Mth.approach(lift, isSettled() ? 0 : 1, isSettled() ? 0.2F : 0.08F);
        if (lift == 1 && random.nextInt(24) == 0)
            level().addParticle(MOTE, getRandomX(0.5), getY(0.5), getRandomZ(0.5), 0, 0, 0);
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return super.isPushable() && !isSettled();
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return isSettled() ? null : ElsewhereSounds.CAIRN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ElsewhereSounds.CAIRN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ElsewhereSounds.CAIRN_DEATH;
    }

    private class KeepStill extends Goal {
        KeepStill() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isSettled();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            getNavigation().stop();
        }
    }
}
