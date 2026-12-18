package io.github.soryyyn.elsewhere.tether;

import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.ElsewhereEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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
 * The pool that brings a player packages: it opens on the floor in front of them, and one package after the other rises
 * out of it and floats over it until they click it. Only how it looks: {@link TetherDeliveries} has the packages and says
 * when the next comes and when the pool closes.
 */
public class TetherDelivery extends Entity {
    /** How high the middle of the floating package is over the floor. */
    public static final float HEIGHT = 0.95f;
    public static final float POOL_RADIUS = 0.95f;
    /** How wide the pool stays open under the floating package. */
    private static final float WAITING = 0.7f;
    private static final int OPEN_TICKS = 14, NARROW_TICKS = 24, CLOSE_TICKS = 14;
    /** How long after the pool opened a package sets off, and how long after the one before it. */
    private static final int FIRST_AFTER = 14, NEXT_AFTER = 6;
    public static final int TAKE_TICKS = 8;
    private static final int PULL_UNTIL = 10, SPECKS_EVERY = 9, COMETS_EVERY = 6;

    private static final EntityDataAccessor<ItemStack> BOX =
        SynchedEntityData.defineId(TetherDelivery.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> PLAYER =
        SynchedEntityData.defineId(TetherDelivery.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> TAKEN =
        SynchedEntityData.defineId(TetherDelivery.class, EntityDataSerializers.BOOLEAN);
    /** Which package of this pool it is. */
    private static final EntityDataAccessor<Integer> NUMBER =
        SynchedEntityData.defineId(TetherDelivery.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> CLOSING =
        SynchedEntityData.defineId(TetherDelivery.class, EntityDataSerializers.BOOLEAN);

    private int number = -1;
    private int risesAt = FIRST_AFTER, takenAt = -1, closesAt = -1;
    /** How wide the pool was when the package now shown was next. */
    private float widthBefore = 1;

    public TetherDelivery(EntityType<? extends TetherDelivery> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    TetherDelivery(ServerPlayer player, Vec3 place, ItemStack box) {
        this(ElsewhereEntityTypes.TETHER_DELIVERY, player.level());
        setPos(onPixel(place.x), place.y, onPixel(place.z));
        entityData.set(BOX, box.copy());
        entityData.set(PLAYER, player.getId());
    }

    /** So that the pixels of the pool lie on those of the floor. */
    private static double onPixel(double at) {
        return Math.round(at * 16) / 16.0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BOX, ItemStack.EMPTY);
        builder.define(PLAYER, -1);
        builder.define(TAKEN, false);
        builder.define(NUMBER, 0);
        builder.define(CLOSING, false);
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
        float closing = closesAt < 0 ? 0 : Mth.clamp((now - closesAt) / CLOSE_TICKS, 0, 1);
        return opened * width(now) * (1 - closing * closing);
    }

    /** It is wide while a package comes through and narrower while one floats. */
    private float width(float now) {
        float widen = Mth.smoothstep(Mth.clamp(1 + (now - risesAt) / NEXT_AFTER, 0, 1));
        float narrow = Mth.smoothstep(Mth.clamp((now - risenAt()) / NARROW_TICKS, 0, 1));
        return Mth.lerp(narrow, Mth.lerp(widen, widthBefore, 1), WAITING);
    }

    private int risenAt() {
        return risesAt + ElsewhereConfig.GULLET_OUT_TICKS;
    }

    /** How many ticks the package has been on its way out of the pool. */
    public float rising(float partialTick) {
        return tickCount + partialTick - risesAt;
    }

    /** How far the package is on its way to the player who took it, 0 to 1. */
    public float taken(float partialTick) {
        return takenAt < 0 ? 0 : Mth.clamp((tickCount + partialTick - takenAt) / TAKE_TICKS, 0, 1);
    }

    void take() {
        entityData.set(TAKEN, true);
    }

    /** The next package comes. The one before has to be {@link #isEmpty gone}. */
    void bring(ItemStack box) {
        entityData.set(BOX, box.copy());
        entityData.set(TAKEN, false);
        entityData.set(NUMBER, entityData.get(NUMBER) + 1);
    }

    void close() {
        entityData.set(CLOSING, true);
        play(ElsewhereSounds.TETHER_DELIVERY_CLOSE, 0.6f);
    }

    void play(SoundEvent sound, float volume) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, 1);
    }

    boolean isTaken() {
        return entityData.get(TAKEN);
    }

    boolean isClosing() {
        return entityData.get(CLOSING);
    }

    /** Whether its last package was taken and has reached the player. */
    boolean isEmpty() {
        return entityData.get(TAKEN) && emptyFor() >= 0;
    }

    int emptyFor() {
        return takenAt < 0 ? -1 : tickCount - takenAt - TAKE_TICKS;
    }

    /** For how long its package has been floating. */
    int floatingFor() {
        return entityData.get(NUMBER) == number ? tickCount - risenAt() : -1;
    }

    @Override
    public void tick() {
        super.tick();
        int shown = entityData.get(NUMBER);
        if (shown != number) {
            if (number >= 0) {
                widthBefore = width(tickCount);
                risesAt = tickCount + NEXT_AFTER;
                takenAt = -1;
            }
            number = shown;
        }
        if (entityData.get(TAKEN) && takenAt < 0)
            takenAt = tickCount;
        if (isClosing() && closesAt < 0)
            closesAt = tickCount;
        if (level().isClientSide()) {
            addSpecks();
            return;
        }
        if (tickCount == risesAt)
            play(ElsewhereSounds.TETHER_DELIVERY_RECEIVE, 0.4f);
        if (closesAt >= 0 && tickCount - closesAt > CLOSE_TICKS)
            discard();
    }

    private void addSpecks() {
        if (closesAt >= 0)
            return;
        if (tickCount < risesAt + PULL_UNTIL && tickCount % COMETS_EVERY == 0)
            addFromRim(ElsewhereParticleTypes.GLOAM_COMET, 1);
        if (tickCount > risenAt() && tickCount % SPECKS_EVERY == 0)
            addFromRim(ElsewhereParticleTypes.GLOAM_PULL, WAITING);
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
            return TetherDeliveries.get(server.level().getServer()).take(server, this) ? InteractionResult.SUCCESS
                : InteractionResult.PASS;
        return player.getId() == entityData.get(PLAYER) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    @Override
    public boolean isPickable() {
        return !entityData.get(TAKEN) && floatingFor() >= 0;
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
