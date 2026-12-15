package io.github.soryyyn.elsewhere.anchor;

import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * A package a Gloam Rift brought to a player: a round pool opens on the floor under the player, the package rises out of
 * it in front of them and floats until they click it. Only how it looks: {@link RiftDeliveries} has the package.
 */
public class RiftDelivery extends Entity {
    /** How high the middle of the floating package is over the floor. */
    public static final float HEIGHT = 0.95f;
    public static final float POOL_RADIUS = 1.75f;
    private static final int OPEN_TICKS = 12, CLOSE_AT = 76, CLOSED_AT = 90;
    private static final int RISE_AT = 22, RISEN_AT = 48;
    public static final int TAKE_TICKS = 8;
    private static final int PULL_UNTIL = 30, SPECKS_EVERY = 12;

    private static final EntityDataAccessor<ItemStack> BOX =
        SynchedEntityData.defineId(RiftDelivery.class, EntityDataSerializers.ITEM_STACK);
    /** The middle of the pool, from here. */
    private static final EntityDataAccessor<Vector3fc> POOL =
        SynchedEntityData.defineId(RiftDelivery.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> PLAYER =
        SynchedEntityData.defineId(RiftDelivery.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TAKEN =
        SynchedEntityData.defineId(RiftDelivery.class, EntityDataSerializers.BOOLEAN);

    private int takenAt = -1;

    public RiftDelivery(EntityType<? extends RiftDelivery> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    RiftDelivery(ServerPlayer player, Vec3 place, ItemStack box) {
        this(ElsewhereEntityTypes.RIFT_DELIVERY, player.level());
        setPos(place);
        entityData.set(BOX, box.copy());
        entityData.set(POOL, new Vector3f((float) (player.getX() - place.x), 0, (float) (player.getZ() - place.z)));
        entityData.set(PLAYER, player.getId());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BOX, ItemStack.EMPTY);
        builder.define(POOL, new Vector3f());
        builder.define(PLAYER, -1);
        builder.define(TAKEN, false);
    }

    public ItemStack box() {
        return entityData.get(BOX);
    }

    public Vec3 pool() {
        return position().add(new Vec3(entityData.get(POOL)));
    }

    private @Nullable Entity player() {
        return level().getEntity(entityData.get(PLAYER));
    }

    /** Where the package flies once it is taken, from here. */
    public Vec3 toPlayer(float partialTick) {
        Entity player = player();
        return player == null ? Vec3.ZERO
            : player.getPosition(partialTick).add(0, player.getBbHeight() * 0.6, 0).subtract(position());
    }

    /** How wide the pool is open, 0 to 1. */
    public float poolOpen(float partialTick) {
        float now = tickCount + partialTick;
        float opening = 1 - Mth.clamp(now / OPEN_TICKS, 0, 1), closing = Mth.clamp((now - CLOSE_AT) / (CLOSED_AT - CLOSE_AT), 0, 1);
        return (1 - opening * opening * opening) * (1 - closing * closing);
    }

    /** How far the package has risen out of the pool, 0 to 1. */
    public float risen(float partialTick) {
        return Mth.clamp((tickCount + partialTick - RISE_AT) / (RISEN_AT - RISE_AT), 0, 1);
    }

    /** How far the package is on its way to the player who took it, 0 to 1. */
    public float taken(float partialTick) {
        return takenAt < 0 ? 0 : Mth.clamp((tickCount + partialTick - takenAt) / TAKE_TICKS, 0, 1);
    }

    void take() {
        entityData.set(TAKEN, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (entityData.get(TAKEN) && takenAt < 0)
            takenAt = tickCount;
        if (level().isClientSide())
            addSpecks();
        else if (takenAt >= 0 && tickCount - takenAt > TAKE_TICKS && tickCount > CLOSED_AT)
            discard();
    }

    private void addSpecks() {
        RandomSource random = level().getRandom();
        Vec3 pool = pool();
        if (tickCount < PULL_UNTIL) {
            double angle = random.nextDouble() * Mth.TWO_PI, out = 1.2 + random.nextDouble() * 1.3;
            Vec3 from = new Vec3(Math.cos(angle) * out, 0.07 + random.nextDouble() * 0.05, Math.sin(angle) * out);
            add(tickCount % 3 == 0 ? ElsewhereParticleTypes.GLOAM_PULL : ElsewhereParticleTypes.GLOAM_COMET,
                pool.add(from), from.scale(-1));
        }
        boolean rising = tickCount > RISE_AT && tickCount <= RISEN_AT;
        if (takenAt < 0 && (rising || tickCount > RISEN_AT && tickCount % SPECKS_EVERY == 0)) {
            double angle = random.nextDouble() * Mth.TWO_PI, height = rising ? 0.1 : HEIGHT - 0.3;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            add(ElsewhereParticleTypes.GLOAM_RISE, position().add(out.scale(0.35)).add(0, height, 0),
                out.scale(0.015).add(0, rising ? 0.05 : 0, 0));
        }
    }

    private void add(ParticleOptions speck, Vec3 pos, Vec3 motion) {
        level().addParticle(speck, pos.x, pos.y, pos.z, motion.x, motion.y, motion.z);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (player instanceof ServerPlayer server)
            return RiftDeliveries.get(server.level().getServer()).take(server, this) ? InteractionResult.SUCCESS
                : InteractionResult.PASS;
        return player.getId() == entityData.get(PLAYER) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    public boolean isPickable() {
        return !entityData.get(TAKEN) && risen(0) >= 1;
    }

    @Override
    public boolean skipAttackInteraction(Entity source) {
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
