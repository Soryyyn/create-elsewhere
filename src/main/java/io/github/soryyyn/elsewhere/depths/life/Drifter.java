package io.github.soryyyn.elsewhere.depths.life;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Something that lives in the void: nothing pulls it down, and it glides from place to place. */
public abstract class Drifter extends Mob {
    private Vec3 heading = Vec3.ZERO;

    protected Drifter(EntityType<? extends Drifter> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    /** Where it wants to go, a step at a time. Longer is faster. */
    protected abstract Vec3 wish();

    /** How quickly it turns to where it wants to go, from 0 to 1. */
    protected abstract double agility();

    /** Which way it looks while it goes there. */
    protected Vec3 look(Vec3 heading) {
        return heading;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        heading = heading.lerp(wish(), agility());
        setDeltaMovement(heading);
        Vec3 look = look(heading);
        if (look.lengthSqr() < 1.0E-5)
            return;
        float yaw = (float) Math.toDegrees(Mth.atan2(-look.x, look.z));
        setYRot(Mth.rotLerp((float) agility() * 2, getYRot(), yaw));
        yBodyRot = yHeadRot = getYRot();
        setXRot((float) -Math.toDegrees(Mth.atan2(look.y, look.horizontalDistance())));
    }

    @Override
    public void travel(Vec3 input) {
        if (isEffectiveAi())
            move(MoverType.SELF, getDeltaMovement());
    }

    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    static boolean hasRoom(EntityType<? extends Drifter> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return pos.getY() < 0 && level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5).inflate(2));
    }
}
