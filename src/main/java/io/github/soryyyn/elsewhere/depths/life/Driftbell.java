package io.github.soryyyn.elsewhere.depths.life;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A jellyfish of the Shallows. Each beat of its bell lifts it a little, and it sinks until the next. It stings whoever touches it, and
 * keeps close to a Knell if there is one.
 */
public class Driftbell extends Drifter {
    private static final int PUSH = 9, SCARED_BEAT = 13, SCARED = 100;
    private static final double SINK = 0.028, LOWEST = -112, HIGHEST = -20, FOLLOWS = 40;
    private @Nullable Vec3 home, aim;
    private Vec3 push = Vec3.ZERO;
    private int sinceBeat, nextBeat;

    public Driftbell(EntityType<? extends Driftbell> type, Level level) {
        super(type, level);
        nextBeat = random.nextInt(40);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 8);
    }

    /** How many ticks ago its bell last closed. */
    public float sinceBeat(float partialTicks) {
        return sinceBeat + partialTicks;
    }

    @Override
    public void tick() {
        super.tick();
        sinceBeat++;
    }

    @Override
    protected Vec3 wish() {
        if (sinceBeat >= nextBeat)
            beat();
        return sinceBeat < PUSH ? push : new Vec3(push.x * 0.2, -SINK, push.z * 0.2);
    }

    private void beat() {
        LivingEntity enemy = getLastHurtByMob();
        boolean scared = flees() && enemy != null && tickCount - getLastHurtByMobTimestamp() < SCARED;
        if (aim == null || horizontalCollision || verticalCollision || aim.distanceToSqr(position()) < 9 || random.nextInt(12) == 0) {
            home = home();
            aim = new Vec3(home.x + random.nextInt(33) - 16, Mth.clamp(home.y + random.nextInt(21) - 10, LOWEST, HIGHEST), home.z + random.nextInt(33) - 16);
        }
        Vec3 way = scared ? position().subtract(enemy.position()) : aim.subtract(position());
        push = way.horizontal().normalize().scale(scared ? 0.22 : 0.07).add(0, way.y > 0 ? 0.18 : 0.05, 0);
        sinceBeat = 0;
        nextBeat = scared ? SCARED_BEAT : rest();
        level().broadcastEntityEvent(this, EntityEvent.SQUID_ANIM_SYNCH);
    }

    private Vec3 home() {
        List<Knell> knells = level().getEntitiesOfClass(Knell.class, getBoundingBox().inflate(FOLLOWS), knell -> knell != this);
        return !knells.isEmpty() ? knells.getFirst().position() : home == null ? position() : home;
    }

    protected boolean flees() {
        return true;
    }

    /** Ticks until the next beat. */
    protected int rest() {
        return 32 + random.nextInt(16);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == EntityEvent.SQUID_ANIM_SYNCH)
            sinceBeat = 0;
        else
            super.handleEntityEvent(event);
    }

    @Override
    protected double agility() {
        return 0.16;
    }

    /** It swims with its bell first: that leans a little the way it goes. */
    @Override
    protected Vec3 look(Vec3 heading) {
        Vec3 flat = heading.horizontal();
        return flat.lengthSqr() < 1.0E-4 ? Vec3.ZERO : flat.normalize().add(0, -0.3, 0);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        for (LivingEntity touched : level.getEntitiesOfClass(LivingEntity.class, arms(), other -> !(other instanceof Drifter) && other.isAlive()))
            if (touched.hurtServer(level, damageSources().sting(this), sting()))
                touched.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), this);
    }

    /** What touches it there is stung. */
    protected AABB arms() {
        return getBoundingBox();
    }

    protected float sting() {
        return 2;
    }

    /** Most are small, a few are large. */
    protected double size() {
        float share = random.nextFloat();
        return 0.6 + share * share * 1.3;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        getAttribute(Attributes.SCALE).setBaseValue(size());
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH_SMALL;
    }
}
