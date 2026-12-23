package io.github.soryyyn.elsewhere.depths.weather;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import io.github.soryyyn.elsewhere.depths.Crystal;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.depths.Swing;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** A block of crystal that falls from the sky of the End and bursts on what it hits, or far down in the void. Now and then that leaves some dust. */
public class Comet extends Entity {
    public static final double SPEED = 1.65;
    /** Blocks from side to side. */
    public static final float SMALLEST = 0.6f, LARGEST = 3;
    /** From this size on it bursts like a block of TNT; smaller ones only in a few puffs. */
    private static final float GREAT = 1.4f;
    /** For so many ticks before it comes down, one that is meant for somebody keeps its course: time to run. */
    public static final int WARNS = 60;
    private static final EntityDataAccessor<Vector3fc> TARGET = SynchedEntityData.defineId(Comet.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> AIMED = SynchedEntityData.defineId(Comet.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CRYSTAL = SynchedEntityData.defineId(Comet.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(Comet.class, EntityDataSerializers.FLOAT);
    private static final byte STRIKES = 60, BURSTS = 61;
    private static final int LONGEST = 20 * 60;
    private static final float HURTS = 10, REACHES = 5.5f;

    /** What a client shows where one comes down, and how hard: 1 for a block of crystal on something solid, more for a larger one, less in the void. */
    public static BiConsumer<Vec3, Float> onImpact = (at, hard) -> {
    };

    private @Nullable ServerPlayer prey;
    /** It falls out of the bottom of the void instead of bursting in it. */
    private boolean passes;

    public Comet(EntityType<? extends Comet> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** It comes from {@code high} blocks above its target, or from as far up as anything moves there. */
    static void fall(ServerLevel level, Vec3 target, double high, @Nullable ServerPlayer prey, boolean passes) {
        fall(level, Crystal.random(level.getRandom()), size(level.getRandom()), target, high, prey, passes);
    }

    /** Most are about a block, and few are large. */
    public static float size(RandomSource random) {
        float large = random.nextFloat();
        return Mth.lerp(large * large * large, SMALLEST, LARGEST);
    }

    public static void fall(ServerLevel level, Crystal crystal, float size, Vec3 target, double high, @Nullable ServerPlayer prey, boolean passes) {
        Comet comet = new Comet(ElsewhereEntityTypes.COMET, level);
        comet.entityData.set(CRYSTAL, crystal.ordinal());
        comet.entityData.set(SIZE, size);
        Vec3 way = EndWeather.fall(level);
        comet.prey = prey;
        comet.passes = passes;
        comet.entityData.set(TARGET, target.toVector3f());
        comet.entityData.set(AIMED, prey != null);
        comet.setPos(target.add(way.scale(high / way.y)));
        comet.setDeltaMovement(way.scale(SPEED));
        // its way there may lead over land nobody has loaded, where it would wait
        for (int i = 0; i < 200 && !level.isPositionEntityTicking(comet.blockPosition()); i++)
            comet.setPos(comet.position().add(comet.getDeltaMovement()));
        level.addFreshEntity(comet);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(TARGET, new Vector3f());
        data.define(AIMED, false);
        data.define(CRYSTAL, 0);
        data.define(SIZE, 1f);
    }

    public Crystal crystal() {
        return Crystal.values()[entityData.get(CRYSTAL)];
    }

    public float size() {
        return entityData.get(SIZE);
    }

    /** How hard it hits: 1 for a block, almost twice that for the largest. */
    private float hard() {
        return 0.55f + 0.45f * size();
    }

    public boolean isAimed() {
        return entityData.get(AIMED);
    }

    public Vec3 target() {
        return new Vec3(entityData.get(TARGET));
    }

    /** How many ticks it still falls. */
    public double ticksLeft() {
        return (getY() - target().y) / Math.max(0.01, -getDeltaMovement().y);
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            if (prey != null && ticksLeft() > WARNS)
                follow(level, prey);
            Vec3 from = position(), to = from.add(getDeltaMovement());
            BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() != HitResult.Type.MISS) {
                LineRun.knock(level, hit.getBlockPos());
                strike(level, hit.getLocation(), true);
                return;
            }
            BlockPos line = grazed(level, from, to);
            if (line != null) {
                LineRun.knock(level, line);
                strike(level, Vec3.atCenterOf(line), false);
                return;
            }
            for (AbstractContraptionEntity contraption : level.getEntitiesOfClass(AbstractContraptionEntity.class, new AABB(from, to).inflate(size()))) {
                Vec3 at = contraption.getBoundingBox().inflate(size() / 2).clip(from, to).orElse(null);
                if (at != null) {
                    strike(level, at, false);
                    return;
                }
            }
            if (passes && from.y >= target().y && to.y < target().y)
                Swing.shake(level, target().y, 0.45f * hard());
            if (passes ? to.y < level.getMinY() + 4 : to.y < target().y) {
                end(level, to);
                return;
            }
            if (tickCount > LONGEST)
                discard();
        }
        setPos(position().add(getDeltaMovement()));
    }

    /** A line in the void is thin, and the middle of a large comet may pass beside it. */
    private @Nullable BlockPos grazed(ServerLevel level, Vec3 from, Vec3 to) {
        double half = size() / 2 - 0.3;
        if (half < 0.3 || !Pressure.inVoid(level, from.y))
            return null;
        for (BlockPos pos : BlockPos.betweenClosed(new AABB(from, to).inflate(half)))
            if (level.getBlockState(pos).is(PressureBlocks.VACUUM_LINE))
                return pos.immutable();
        return null;
    }

    /** High up nobody sees that it moves along with whom it is meant for. */
    private void follow(ServerLevel level, ServerPlayer prey) {
        if (prey.isRemoved() || prey.level() != level || prey.isSpectator())
            return;
        Vec3 before = target();
        double y = before.y;
        if (!passes) {
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, prey.getBlockX(), prey.getBlockZ());
            if (ground <= level.getMinY())
                return;
            y = ground;
        } else
            y = prey.getY();
        Vec3 now = new Vec3(prey.getX(), y, prey.getZ());
        entityData.set(TARGET, now.toVector3f());
        setPos(position().add(now.subtract(before)));
    }

    /** It bursts, and hurts who is near and can be seen from there. It takes nobody's blocks, only a collar off a vacuum line, and throws nobody off a contraption. */
    private void strike(ServerLevel level, Vec3 at, boolean ground) {
        level.broadcastEntityEvent(this, STRIKES);
        level.playSound(null, at.x, at.y, at.z, ElsewhereSounds.COMET_STRIKE, SoundSource.WEATHER, 4 + 2 * size(), pitch());
        burst(level, at.add(0, 0.5, 0));
        Vec3 from = at.add(0, 0.6, 0);
        float reaches = REACHES * (0.75f + 0.25f * size());
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(reaches))) {
            float close = 1 - (float) near.getBoundingBox().getCenter().distanceTo(from) / reaches, seen = ServerExplosion.getSeenPercent(from, near);
            if (close <= 0 || seen == 0)
                continue;
            near.hurtServer(level, level.damageSources().explosion(this, null), HURTS * Math.min(1, close * 1.6f) * seen);
            if (!ground)
                continue;
            Vec3 away = near.position().subtract(at).multiply(1, 0, 1);
            near.push((away.lengthSqr() < 0.01 ? Vec3.ZERO : away.normalize().scale(0.8 * close)).add(0, 0.45 * close, 0));
            near.syncVelocity = true;
        }
        leaveDust(level, at);
        if (!ground)
            Swing.shake(level, at.y, hard());
        discard();
    }

    /** Larger ones sound deeper. */
    public float pitch() {
        return 1.2f - 0.17f * size();
    }

    private void burst(ServerLevel level, Vec3 at) {
        int colour = ARGB.opaque(crystal().colour);
        level.sendParticles(ColorParticleOption.create(DepthsParticles.COMET_BURST, colour), true, true, at.x, at.y, at.z, 0, size(), 0, 0, 1);
        level.sendParticles(ColorParticleOption.create(DepthsParticles.COMET_TRAIL, colour), true, true, at.x, at.y, at.z, 34, 0.2 * size(), 0.2 * size(), 0.2 * size(), 0.24 + 0.1 * size());
        level.sendParticles(new BlockParticleOption(DepthsParticles.COMET_SHARD, crystal().block()), true, true, at.x, at.y, at.z, 14 + (int) (8 * size()), 0.2 * size(), 0.2 * size(), 0.2 * size(), 0.2 + 0.06 * size());
        if (size() >= GREAT)
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.EXPLOSION, true, true, at.x, at.y, at.z, 2 + (int) (3 * size()), 0.5 * size(), 0.4 * size(), 0.5 * size(), 0);
    }

    private void leaveDust(ServerLevel level, Vec3 at) {
        LootParams found = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at).withParameter(LootContextParams.THIS_ENTITY, this)
            .create(LootContextParamSets.GIFT);
        level.getServer().reloadableRegistries().getLootTable(crystal().leaves).getRandomItems(found, stack -> {
            ItemEntity dust = new ItemEntity(level, at.x, at.y + 0.5, at.z, stack);
            dust.setDefaultPickUpDelay();
            level.addFreshEntity(dust);
        });
    }

    private void end(ServerLevel level, Vec3 at) {
        if (!passes) {
            level.broadcastEntityEvent(this, BURSTS);
            level.playSound(null, at.x, at.y, at.z, ElsewhereSounds.COMET_BURST, SoundSource.WEATHER, 5 + 2 * size(), pitch());
            burst(level, at);
        }
        discard();
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == STRIKES || event == BURSTS)
            onImpact.accept(position(), (event == STRIKES ? 1 : 0.3f) * hard());
        else
            super.handleEntityEvent(event);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
