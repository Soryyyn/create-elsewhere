package io.github.soryyyn.elsewhere.fluid;

import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A whole source block of Gloam with nothing above it, floating away: it lifts off slowly, speeds up and shrinks to
 * nothing. Only for show. The entity stays where the block was and its age says how high it is drawn, so it needs no
 * movement packets; it is never saved.
 */
public class FloatingGloam extends Entity {
    public static final int LIFETIME = 80;
    private static final int SHRINK_TICKS = 40;
    /** Blocks per tick squared: 12 blocks up by the end. */
    private static final float LIFT = 12f / (LIFETIME * LIFETIME);

    public FloatingGloam(EntityType<? extends FloatingGloam> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Lets go of a source block at {@code pos}, which the caller takes out of the world. */
    static void release(ServerLevel level, BlockPos pos) {
        FloatingGloam gloam = new FloatingGloam(ElsewhereEntityTypes.FLOATING_GLOAM, level);
        gloam.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        level.addFreshEntity(gloam);
    }

    /** How far above its block it is, in blocks. */
    public float rise(float partialTick) {
        float age = tickCount + partialTick;
        return LIFT * age * age;
    }

    /** How big it is drawn: 1 until it shrinks away. */
    public float size(float partialTick) {
        return Math.clamp((LIFETIME - tickCount - partialTick) / SHRINK_TICKS, 0, 1);
    }

    @Override
    public void tick() {
        if (!level().isClientSide()) {
            if (tickCount >= LIFETIME)
                discard();
            return;
        }
        if (tickCount % 3 == 0 && tickCount < LIFETIME)
            level().addParticle(ElsewhereParticleTypes.GLOAM_RISE, getX() + (random.nextFloat() - 0.5f) * 0.8f,
                getY() + rise(0), getZ() + (random.nextFloat() - 0.5f) * 0.8f, 0, 0, 0);
    }

    @Override
    public Vec3 getLightProbePosition(float partialTick) {
        return position().add(0, rise(partialTick) + 0.5, 0);
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE_ENTITY;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
