package io.github.soryyyn.elsewhere.depths.life;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** The large, rare kin of the Driftbells. It comes with a swarm of them, its arms hang far down under it, and it tolls like a bell. */
public class Knell extends Driftbell {
    public static final double ARMS = 11;

    public Knell(EntityType<? extends Knell> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 60);
    }

    @Override
    protected double agility() {
        return 0.07;
    }

    @Override
    protected boolean flees() {
        return false;
    }

    @Override
    protected int rest() {
        return 64 + random.nextInt(24);
    }

    @Override
    protected AABB arms() {
        return getBoundingBox().expandTowards(0, -ARMS * getScale(), 0);
    }

    @Override
    protected float sting() {
        return 4;
    }

    @Override
    protected double size() {
        return 0.8 + random.nextFloat() * 0.4;
    }

    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason, @Nullable SpawnGroupData group) {
        for (int i = 4 + random.nextInt(4); i > 0; i--) {
            Driftbell small = DepthsLife.DRIFTBELL.create(level.getLevel(), reason);
            if (small == null)
                continue;
            small.snapTo(getX() + random.nextInt(17) - 8, getY() + random.nextInt(9) - 6, getZ() + random.nextInt(17) - 8, random.nextFloat() * 360, 0);
            small.finalizeSpawn(level, difficulty, reason, null);
            if (level.noCollision(small))
                level.addFreshEntityWithPassengers(small);
        }
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BELL_RESONATE;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F + random.nextFloat() * 0.08F;
    }

    @Override
    protected float getSoundVolume() {
        return 2;
    }
}
