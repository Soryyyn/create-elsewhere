package io.github.soryyyn.sticky.flight;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A bee taking off from or landing at a hive or player, with the package hanging below it. Only for show: it has no
 * AI, can't be hurt, isn't saved, and {@link BeeFlights} moves it every tick. It goes away by itself as soon as
 * nothing moves it anymore.
 */
public class CourierBee extends Bee {
    private static final EntityDataAccessor<ItemStack> CARGO =
        SynchedEntityData.defineId(CourierBee.class, EntityDataSerializers.ITEM_STACK);
    private long drivenAt;

    public CourierBee(EntityType<? extends CourierBee> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setPermanentlyInvulnerable(true);
        setPersistenceRequired();
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CARGO, ItemStack.EMPTY);
    }

    public ItemStack cargo() {
        return entityData.get(CARGO);
    }

    public void setCargo(ItemStack cargo) {
        entityData.set(CARGO, cargo.copy());
    }

    /** Moves the bee to {@code pos}, facing where it's going. */
    public void driveTo(Vec3 pos, long gameTime) {
        Vec3 delta = pos.subtract(position());
        if (delta.horizontalDistanceSqr() > 1.0E-4) {
            float yaw = (float) (Mth.atan2(delta.z, delta.x) * Mth.RAD_TO_DEG) - 90;
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
        }
        setPos(pos);
        setDeltaMovement(Vec3.ZERO);
        drivenAt = gameTime;
    }

    @Override
    public void tick() {
        super.tick();
        noPhysics = true;
        if (!level().isClientSide() && level().getGameTime() - drivenAt > 5)
            discard();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
