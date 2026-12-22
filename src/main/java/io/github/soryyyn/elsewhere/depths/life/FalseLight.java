package io.github.soryyyn.elsewhere.depths.life;

import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.lost.Domes;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.ElsewhereTriggers;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Hangs in the Lightless behind a lamp that looks like those on the Lost Rigs, but lights nothing round it. It comes closer while nobody
 * looks. Then its lamp goes out, and when it burns again its mouth is right there. It bites pieces off the bubble of a Void Dome.
 */
public class FalseLight extends Drifter {
    /** What it is up to. It goes through them in this order, and starts over. */
    public enum Mood {
        LURES, COMES, BITES, LEAVES
    }

    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(FalseLight.class, EntityDataSerializers.INT);
    /** Counts its bites into a bubble, so that clients take the same pieces off theirs. */
    private static final EntityDataAccessor<Integer> BITES = SynchedEntityData.defineId(FalseLight.class, EntityDataSerializers.INT);
    private static final double SEES = 72, NEAR = 11, CLOSEST = 22, HUNTS = 44, ALONE = 110, BEFORE_THE_EYE = 5.5;
    /** How long it waits with its lamp on, how long with it off at least, and how long it keeps away after. */
    private static final int PATIENCE = 200, UNSEEN = 70, GONE = 90, REST = 300;
    private static final int FLICKERS = 16, GAPES = 9, MISSES = 45;
    private static final float DAMAGE = 10;

    private Vec3 drift = Vec3.ZERO;
    private int waited, since;
    private float jaw, jawBefore;

    public FalseLight(EntityType<? extends FalseLight> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(MOOD, 0);
        data.define(BITES, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
        super.onSyncedDataUpdated(changed);
        if (MOOD.equals(changed))
            since = 0;
        if (BITES.equals(changed) && level().isClientSide() && entityData.get(BITES) > 0)
            Domes.bite(level(), position());
    }

    public Mood mood() {
        return Mood.values()[entityData.get(MOOD)];
    }

    /** Starts a mood from its beginning. */
    public void become(Mood mood) {
        entityData.set(MOOD, mood.ordinal());
        since = 0;
    }

    /** Whether its lamp and its eyes glow. */
    public boolean isLit() {
        return switch (mood()) {
            case LURES, BITES -> true;
            case COMES -> since < FLICKERS && since * 7 % 5 < 2;
            case LEAVES -> false;
        };
    }

    @Override
    protected Vec3 wish() {
        since++;
        Player prey = prey();
        if (prey == null && mood() != Mood.LURES)
            become(Mood.LURES);
        Vec3 wish = switch (mood()) {
            case LURES -> lure(prey);
            case COMES -> come(prey);
            case BITES -> bite(prey);
            case LEAVES -> leave(prey);
        };
        boolean out = wish.y > 0 && getY() > ceiling() || wish.y < 0 && getY() < Depth.EVENT_HORIZON.top + 10;
        return out ? wish.multiply(1, 0, 1) : wish;
    }

    /** It keeps to the dark. */
    private static double ceiling() {
        return Depth.LIGHTLESS.top - 10;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (getY() > ceiling() + 20) {
            sound(ElsewhereSounds.FALSE_LIGHT_OUT, 2);
            discard();
        }
    }

    private @Nullable Player prey() {
        Player player = level().getNearestPlayer(this, SEES);
        return player != null && player.isAlive() && player.getY() < ceiling() + 10 && Depth.at(player.getY()) != Depth.EVENT_HORIZON ? player : null;
    }

    private Vec3 lure(@Nullable Player prey) {
        if (random.nextInt(160) == 0)
            drift = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.4, random.nextGaussian()).scale(0.02);
        if (prey == null)
            return drift;
        Vec3 there = prey.getEyePosition().subtract(middle());
        double far = there.length();
        if (far < HUNTS && ++waited > PATIENCE) {
            become(Mood.COMES);
            sound(ElsewhereSounds.FALSE_LIGHT_OUT, 3);
            return Vec3.ZERO;
        }
        boolean seen = prey.getLookAngle().dot(there) < -0.5 * far;
        return seen || far < CLOSEST ? drift : there.scale(0.13 / far);
    }

    /** In the dark, to a spot right before its prey's eyes, or before the bubble it is in. */
    private Vec3 come(Player prey) {
        if (since % Math.max(9, 26 - since / 5) == 1)
            sound(ElsewhereSounds.FALSE_LIGHT_HEART, 2.5F);
        Vec3 look = prey.getLookAngle(), ahead = new Vec3(look.x, Mth.clamp(look.y, -0.6, 0.6), look.z).normalize();
        Vec3 there = outside(prey.getEyePosition().add(ahead.scale(BEFORE_THE_EYE)), ahead).subtract(middle());
        double far = there.length();
        if (since >= UNSEEN && far < 2.5 || since > UNSEEN * 3) {
            become(Mood.BITES);
            sound(ElsewhereSounds.FALSE_LIGHT_ROAR, 3);
        }
        return far < 0.5 ? Vec3.ZERO : there.scale(Math.min(0.55, far * 0.2) / far);
    }

    private Vec3 bite(Player prey) {
        if (since < GAPES)
            return Vec3.ZERO;
        Vec3 there = prey.getEyePosition().subtract(middle());
        if (Domes.gap(level(), middle()) < 1.8) {
            Domes.bite(level(), position());
            entityData.set(BITES, entityData.get(BITES) + 1);
            if (prey instanceof ServerPlayer player && Domes.shelters(player))
                ElsewhereTriggers.BUBBLE_BITTEN.trigger(player);
            snap();
        } else if (getBoundingBox().inflate(0.5).intersects(prey.getBoundingBox())) {
            if (prey.hurtServer((ServerLevel) level(), damageSources().mobAttack(this), DAMAGE)) {
                prey.push(0, -1.1, 0);
                prey.syncVelocity = true;
            }
            snap();
        } else if (since > MISSES)
            become(Mood.LEAVES);
        return there.normalize().scale(0.6);
    }

    private void snap() {
        sound(ElsewhereSounds.FALSE_LIGHT_BITE, 2);
        become(Mood.LEAVES);
    }

    private Vec3 leave(Player prey) {
        if (since > GONE) {
            waited = -REST;
            become(Mood.LURES);
        }
        Vec3 away = middle().subtract(prey.getEyePosition());
        return new Vec3(away.x, -away.horizontalDistance() * 0.7 - 1, away.z).normalize().scale(0.45);
    }

    /** That spot, or the first one that way which is not in a bubble. */
    private Vec3 outside(Vec3 spot, Vec3 ahead) {
        for (int i = 0; i < 40 && Domes.gap(level(), spot) < 2.6; i++)
            spot = spot.add(ahead.scale(0.5));
        return spot;
    }

    private Vec3 middle() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    private void sound(SoundEvent sound, float volume) {
        level().playSound(null, getX(), getY(), getZ(), sound, getSoundSource(), volume, 1);
    }

    @Override
    protected Vec3 look(Vec3 heading) {
        Player player = mood() == Mood.LEAVES ? null : level().getNearestPlayer(this, SEES);
        return player == null ? heading : player.getEyePosition().subtract(getEyePosition());
    }

    @Override
    protected double agility() {
        return switch (mood()) {
            case LURES -> 0.04;
            case COMES, LEAVES -> 0.2;
            case BITES -> 0.45;
        };
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && mood() != Mood.LEAVES)
            become(Mood.LEAVES);
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide())
            since++;
        jawBefore = jaw;
        boolean gapes = mood() == Mood.BITES || mood() == Mood.LURES && level().getNearestPlayer(this, NEAR) != null;
        jaw += ((gapes ? 1 : 0) - jaw) * (mood() == Mood.BITES ? 0.35F : 0.12F);
    }

    /** How far its mouth is open, from 0 to 1. */
    public float jaw(float partialTicks) {
        return jawBefore + (jaw - jawBefore) * partialTicks;
    }

    /** Only in the Lightless, and never two close to each other. */
    static boolean hasHuntingGround(EntityType<? extends FalseLight> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return Depth.at(pos.getY()) == Depth.LIGHTLESS && Drifter.hasRoom(type, level, reason, pos, random)
            && level.getEntitiesOfClass(FalseLight.class, new AABB(pos).inflate(ALONE)).isEmpty();
    }
}
