package io.github.soryyyn.elsewhere.ruins;

import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The current on an Upwell. It carries players, mobs and items up to its top, where they float, and lets who sneaks sink.
 * It ends below the first block in its way.
 */
public class UpwellBlockEntity extends BlockEntity {
    /** How long between two looks for a block in the way. */
    private static final int LOOK_TICKS = 10;
    /** As long as the sound is. */
    private static final int HUM_TICKS = 150;

    private int height = -1;

    public UpwellBlockEntity(BlockPos pos, BlockState state) {
        super(RuinsBlocks.UPWELL_ENTITY, pos, state);
    }

    /** How many blocks the current goes up from the top of the Upwell. */
    public int height() {
        return Math.max(0, height);
    }

    void tick() {
        if (height < 0 || (level.getGameTime() + worldPosition.hashCode()) % LOOK_TICKS == 0)
            height = freeBlocks(level, worldPosition);
        if (height == 0)
            return;
        double floor = worldPosition.getY() + 1, top = floor + height;
        AABB current = new AABB(worldPosition).inflate(ElsewhereConfig.UPWELL_RADIUS - 0.5, 0, ElsewhereConfig.UPWELL_RADIUS - 0.5)
            .setMinY(floor).setMaxY(top);
        for (Entity entity : level.getEntities((Entity) null, current, UpwellBlockEntity::isCarried))
            carry(entity, top);
        if (level.isClientSide()) {
            showSpecks();
            if ((level.getGameTime() + worldPosition.hashCode()) % HUM_TICKS == 0)
                level.playLocalSound(worldPosition, ElsewhereSounds.UPWELL_AMBIENT, SoundSource.BLOCKS, 0.5F, 1, false);
        }
    }

    private static int freeBlocks(Level level, BlockPos from) {
        BlockPos.MutableBlockPos pos = from.mutable();
        for (int up = 0; up < ElsewhereConfig.UPWELL_BLOCKS; up++) {
            pos.move(0, 1, 0);
            if (!level.isInsideBuildHeight(pos.getY())
                || !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty())
                return up;
        }
        return ElsewhereConfig.UPWELL_BLOCKS;
    }

    private static boolean isCarried(Entity entity) {
        return (entity instanceof LivingEntity || entity instanceof ItemEntity) && !entity.isSpectator()
            && !entity.isPassenger() && !entity.isNoGravity()
            && !(entity instanceof Player player && player.getAbilities().flying);
    }

    private void carry(Entity entity, double top) {
        entity.resetFallDistance();
        // a player floats here without flying, also on a mount
        if (entity instanceof ServerPlayer player)
            player.connection.resetFlyingTicks();
        else if (entity.getControllingPassenger() instanceof ServerPlayer rider)
            rider.connection.resetFlyingTicks();
        if (!entity.isLocalInstanceAuthoritative())
            return;
        double speed = entity.isShiftKeyDown() ? -ElsewhereConfig.UPWELL_SINK_SPEED
            : Mth.clamp((top - 0.5 - entity.getY()) * 0.2, -0.1, ElsewhereConfig.UPWELL_SPEED);
        Vec3 moving = entity.getDeltaMovement();
        entity.setDeltaMovement(moving.x, Mth.approach((float) moving.y, (float) speed, 0.16F), moving.z);
        entity.needsSync = true;
    }

    private void showSpecks() {
        var random = level.getRandom();
        double turn = random.nextDouble() * Mth.TWO_PI, out = ElsewhereConfig.UPWELL_RADIUS * (0.7 + random.nextDouble());
        level.addAlwaysVisibleParticle(ElsewhereParticleTypes.FLICKER_MOTE,
            worldPosition.getX() + 0.5 + Math.cos(turn) * out, worldPosition.getY() + 1 + random.nextDouble() * height,
            worldPosition.getZ() + 0.5 + Math.sin(turn) * out, 0, 0.12 + random.nextDouble() * 0.1, 0);
    }
}
