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
import org.jspecify.annotations.Nullable;

/**
 * A package a Gloam Rift brought to a player: a round rift opens on the floor in front of them, the package rises out of
 * it and floats over it until they click it, and the rift closes. Only how it looks: {@link RiftDeliveries} has the package.
 */
public class RiftDelivery extends Entity {
    /** How high the middle of the floating package is over the floor. */
    public static final float HEIGHT = 0.95f;
    public static final float POOL_RADIUS = 0.95f;
    /** How wide the pool stays open under the floating package. */
    private static final float WAITING = 0.7f;
    private static final int OPEN_TICKS = 14, NARROW_TICKS = 24, CLOSE_TICKS = 14;
    /** The way out takes as long as the client's RiftPackage.OUT_TICKS. */
    private static final int RISE_AT = 14, RISEN_AT = RISE_AT + 31;
    public static final int TAKE_TICKS = 8;
    private static final int PULL_UNTIL = 24, SPECKS_EVERY = 9, JETS = 12;

    private static final EntityDataAccessor<ItemStack> BOX =
        SynchedEntityData.defineId(RiftDelivery.class, EntityDataSerializers.ITEM_STACK);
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
        entityData.set(PLAYER, player.getId());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BOX, ItemStack.EMPTY);
        builder.define(PLAYER, -1);
        builder.define(TAKEN, false);
    }

    public ItemStack box() {
        return entityData.get(BOX);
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

    /** How wide the pool is open: 1 while the package comes through, a little more as it opens. */
    public float poolOpen(float partialTick) {
        float now = tickCount + partialTick;
        float left = 1 - Mth.clamp(now / OPEN_TICKS, 0, 1);
        float opened = 1 - 2.7f * left * left * left + 1.7f * left * left;
        float narrow = Mth.smoothstep(Mth.clamp((now - RISEN_AT) / NARROW_TICKS, 0, 1));
        float closing = takenAt < 0 ? 0 : Mth.clamp((now - takenAt) / CLOSE_TICKS, 0, 1);
        return opened * Mth.lerp(narrow, 1, WAITING) * (1 - closing * closing);
    }

    /** How many ticks the package has been on its way out of the pool. */
    public float rising(float partialTick) {
        return tickCount + partialTick - RISE_AT;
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
        else if (takenAt >= 0 && tickCount - takenAt > CLOSE_TICKS)
            discard();
    }

    private void addSpecks() {
        if (takenAt >= 0)
            return;
        if (tickCount < PULL_UNTIL)
            addFromRim(ElsewhereParticleTypes.GLOAM_COMET, 1);
        if (tickCount > RISEN_AT && tickCount % SPECKS_EVERY == 0)
            addFromRim(ElsewhereParticleTypes.GLOAM_PULL, WAITING);
        if (tickCount == RISE_AT + 2)
            for (int i = 0; i < JETS; i++) {
                double angle = (i + level().getRandom().nextDouble()) / JETS * Mth.TWO_PI;
                double out = POOL_RADIUS * (0.8 + level().getRandom().nextDouble() * 0.4);
                add(ElsewhereParticleTypes.GLOAM_JET, position(),
                    new Vec3(Math.cos(angle) * out, 0.04, Math.sin(angle) * out));
            }
    }

    /** A particle that circles into the middle from near the rim, low over the pool. */
    private void addFromRim(ParticleOptions speck, float open) {
        RandomSource random = level().getRandom();
        double angle = random.nextDouble() * Mth.TWO_PI, out = POOL_RADIUS * open * (0.8 + random.nextDouble() * 0.3);
        Vec3 from = new Vec3(Math.cos(angle) * out, 0.05 + random.nextDouble() * 0.04, Math.sin(angle) * out);
        add(speck, position().add(from), from.scale(-1));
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
        return !entityData.get(TAKEN) && tickCount >= RISEN_AT;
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
