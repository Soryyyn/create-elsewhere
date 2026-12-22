package io.github.soryyyn.elsewhere.unstablematter;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Grows unstable copies of one mob from Unstable Matter ({@link #COST_MB} each, piped in from the top), like a spawner
 * that needs no darkness: a batch of {@link #MIN_BATCH} to {@link #MAX_BATCH} copies takes
 * {@link ElsewhereConfig#CHAMBER_BATCH_TICKS} ticks, then the Unstable Matter bubbles for {@link #BUBBLE_TICKS} ticks and the copies
 * climb out within {@link #RANGE} blocks. As a spawner, it waits while {@link #MAX_NEARBY} copies of its
 * mob are around, and stops letting a batch out once there are that many. A redstone signal pauses it.
 */
public class CloningChamberBlockEntity extends SmartBlockEntity {
    public static final int CAPACITY_MB = 2000;
    public static final int COST_MB = 250;
    /** How many copies a batch grows, picked at random for each. */
    public static final int MIN_BATCH = 3;
    public static final int MAX_BATCH = 6;
    public static final int MAX_NEARBY = 6;
    public static final int RANGE = 4;
    /**
     * Where the Unstable Matter inside sits, in blocks: it falls upward, so it hangs from its top ({@code UNSTABLE_MATTER_TOP}) and its
     * surface goes down to {@code UNSTABLE_MATTER_TOP - UNSTABLE_MATTER_DEPTH} when full, just above the glass floor at 1/16.
     */
    public static final float UNSTABLE_MATTER_TOP = 15 / 16f;
    public static final float UNSTABLE_MATTER_DEPTH = 13.9f / 16f;
    public static final int BUBBLE_TICKS = 40;
    /** The burst sound starts this long before the copies come out, so that its hit lands with them. */
    private static final int BURST_SOUND_LEAD = 10;
    /** Puffs rising out of the Unstable Matter and blobs of it, one of each for every colour of the Unstable Matter palette. */
    private static final ColorParticleOption[] PUFFS = Arrays.stream(Cloning.UNSTABLE_MATTER_PALETTE)
        .mapToObj(color -> ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | color))
        .toArray(ColorParticleOption[]::new);
    private static final DustParticleOptions[] BLOBS = Arrays.stream(Cloning.UNSTABLE_MATTER_PALETTE)
        .mapToObj(color -> new DustParticleOptions(color, 1.6f)).toArray(DustParticleOptions[]::new);
    /** Sends the Unstable Matter level at most this often while it is piped in. */
    private static final int SYNC_TICKS = 8;

    /** What it is doing, for the goggles and the client's bubbling unstable_matter. */
    public enum Status {
        NO_MOB, NO_UNSTABLE_MATTER, GROWING, CROWDED, NO_ROOM, BUBBLING, POWERED
    }

    private final UnstableMatterTank tank = new UnstableMatterTank(CAPACITY_MB * UnstableMatterTank.MB, this::tankChanged);
    private @Nullable EntityType<?> mob;
    private float progress;
    /** Copies in the batch growing now (0: not picked yet). */
    private int batch;
    private Status status = Status.NO_MOB;
    private int nextTry;
    /** Ticks left until the bubbling Unstable Matter lets the copy out (0: not bubbling). */
    private int bubbling;
    private boolean unstableMatterChanged;
    private int syncCooldown;
    /** Client: the Unstable Matter level drawn (0..1), last tick's and this tick's, easing after the synced amount. */
    private float shownBefore;
    private float shown;
    /** Client: whether the level was drawn before: the first time it is there at once. */
    private boolean levelSeen;

    public CloningChamberBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.CLONING_CHAMBER, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    public UnstableMatterTank tank() {
        return tank;
    }

    public @Nullable EntityType<?> mob() {
        return mob;
    }

    public float progress() {
        return progress;
    }

    /** Copies in the batch growing now (0: none picked yet). */
    public int batch() {
        return batch;
    }

    /** The Unstable Matter the batch growing now needs, in mB. */
    public int unstableMatterNeeded() {
        return Math.max(1, batch) * COST_MB;
    }

    public Status status() {
        return status;
    }

    /** Client: the Unstable Matter level to draw, 0 (empty) to 1 (full). */
    public float unstableMatterLevel(float partialTick) {
        return shownBefore + (shown - shownBefore) * partialTick;
    }

    /** Seconds until the growing batch is grown. */
    public int secondsLeft() {
        return (int) Math.ceil((1 - progress) * ElsewhereConfig.CHAMBER_BATCH_TICKS / 20);
    }

    /** Comparator output: how full of Unstable Matter it is, like a tank. */
    public int comparatorOutput() {
        int mb = tank.millibuckets();
        return mb <= 0 ? 0 : 1 + mb * 14 / CAPACITY_MB;
    }

    /** A full Sampling Syringe sets the mob and is emptied. */
    public InteractionResult inject(Player player, ItemStack syringe) {
        CloneSamples samples = SamplingSyringeItem.samples(syringe);
        if (samples == null || !samples.full()) {
            if (level != null && !level.isClientSide())
                player.sendOverlayMessage(Component.translatable("create_elsewhere.cloning.not_enough",
                    samples == null ? 0 : samples.count(), Cloning.SAMPLES));
            return InteractionResult.FAIL;
        }
        if (level == null || level.isClientSide())
            return InteractionResult.SUCCESS;
        mob = samples.type();
        progress = 0;
        batch = 0;
        syringe.remove(ElsewhereDataComponents.CLONE_SAMPLES);
        level.playSound(null, worldPosition, ElsewhereSounds.SAMPLING_SYRINGE_EMPTY, SoundSource.BLOCKS, 1, 1);
        setChanged();
        sendData();
        return InteractionResult.SUCCESS;
    }

    private void tankChanged() {
        setChanged();
        unstableMatterChanged = true;
        if (level != null && !level.isClientSide())
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    private void grow() {
        progress = Math.min(1, progress + 1f / ElsewhereConfig.CHAMBER_BATCH_TICKS);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        if (level.isClientSide()) {
            clientTick();
            return;
        }
        if (syncCooldown > 0)
            syncCooldown--;
        if (unstableMatterChanged && syncCooldown == 0) {
            unstableMatterChanged = false;
            syncCooldown = SYNC_TICKS;
            sendData();
        }
        if (mob == null)
            return;
        if (level.hasNeighborSignal(worldPosition)) {
            setStatus(Status.POWERED);
            return;
        }
        if (batch == 0) {
            batch = MIN_BATCH + level.getRandom().nextInt(MAX_BATCH - MIN_BATCH + 1);
            setChanged();
            sendData();
        }
        if (tank.millibuckets() < unstableMatterNeeded()) {
            setStatus(Status.NO_UNSTABLE_MATTER);
            return;
        }
        if (progress < 1) {
            setStatus(Status.GROWING);
            grow();
            return;
        }
        if (bubbling > 0) {
            setStatus(Status.BUBBLING);
            if (bubbling == BURST_SOUND_LEAD)
                level.playSound(null, worldPosition, ElsewhereSounds.CLONING_CHAMBER_BURST, SoundSource.BLOCKS, 1, 1);
            if (--bubbling > 0)
                return;
            if (letOut((ServerLevel) level) == 0) {
                nextTry = 20;
                setStatus(Status.NO_ROOM);
                return;
            }
            progress = 0;
            batch = 0;
            nextTry = 0;
            setStatus(Status.GROWING);
            sendData();
            return;
        }
        if (--nextTry > 0)
            return;
        nextTry = 20;
        if (nearby() >= MAX_NEARBY) {
            setStatus(Status.CROWDED);
            return;
        }
        if (spot((ServerLevel) level) == null) {
            setStatus(Status.NO_ROOM);
            return;
        }
        bubbling = BUBBLE_TICKS;
        setStatus(Status.BUBBLING);
        level.playSound(null, worldPosition, ElsewhereSounds.CLONING_CHAMBER_BUBBLE, SoundSource.BLOCKS, 1, 1);
    }

    private void clientTick() {
        float target = (float) tank.millibuckets() / CAPACITY_MB;
        if (!levelSeen)
            shown = target;
        levelSeen = true;
        shownBefore = shown;
        shown += (target - shown) * 0.25f;
        if (Math.abs(target - shown) < 0.001f)
            shown = target;
        if (mob == null)
            return;
        if (status == Status.GROWING)
            grow();
        if (status == Status.BUBBLING)
            bubble();
    }

    /**
     * Client: the Unstable Matter bubbling while the copy comes out: blobs and pops at its surface (underneath, as it hangs from
     * the top), now and then a puff.
     */
    private void bubble() {
        RandomSource random = level.getRandom();
        double x = worldPosition.getX();
        double z = worldPosition.getZ();
        double surface = worldPosition.getY() + UNSTABLE_MATTER_TOP - shown * UNSTABLE_MATTER_DEPTH;
        level.addParticle(any(BLOBS, random), x + 0.2 + random.nextDouble() * 0.6, surface, z + 0.2 + random.nextDouble() * 0.6, 0,
            -0.05, 0);
        if (random.nextInt(2) == 0)
            level.addParticle(any(PUFFS, random), x + 0.25 + random.nextDouble() * 0.5, worldPosition.getY() + 1,
                z + 0.25 + random.nextDouble() * 0.5, 0, 0, 0);
        if (random.nextInt(3) == 0)
            level.addParticle(ParticleTypes.BUBBLE_POP, x + 0.2 + random.nextDouble() * 0.6, surface,
                z + 0.2 + random.nextDouble() * 0.6, 0, -0.03, 0);
        if (random.nextInt(3) == 0)
            level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_BIT, x + 0.3 + random.nextDouble() * 0.4, surface,
                z + 0.3 + random.nextDouble() * 0.4, 0, 0, 0);
        if (random.nextInt(4) == 0)
            level.playLocalSound(worldPosition, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.6f,
                0.8f + random.nextFloat() * 0.4f, false);
    }

    private void setStatus(Status next) {
        if (status == next)
            return;
        status = next;
        setChanged();
        sendData();
    }

    private int nearby() {
        EntityType<?> kind = mob;
        return level == null ? 0 : level.getEntitiesOfClass(Entity.class, new AABB(worldPosition).inflate(RANGE),
            entity -> entity.getType() == kind && Cloning.isCopy(entity)).size();
    }

    /** Somewhere free around it for a copy, as a spawner looks (light does not matter), or null. */
    private @Nullable Vec3 spot(ServerLevel level) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 8; attempt++) {
            double x = worldPosition.getX() + (random.nextDouble() - random.nextDouble()) * RANGE + 0.5;
            double y = worldPosition.getY() + random.nextInt(3) - 1;
            double z = worldPosition.getZ() + (random.nextDouble() - random.nextDouble()) * RANGE + 0.5;
            if (level.noCollision(mob.getSpawnAABB(x, y, z)))
                return new Vec3(x, y, z);
        }
        return null;
    }

    /**
     * Lets the grown batch out as a spawner does: each copy somewhere free around it (one with no room is skipped),
     * until {@link #MAX_NEARBY} are around. Returns how many came out.
     */
    private int letOut(ServerLevel level) {
        int out = 0;
        for (int i = 0; i < batch && tank.millibuckets() >= COST_MB && nearby() < MAX_NEARBY; i++)
            if (spawn(level)) {
                tank.drain(COST_MB);
                out++;
            }
        if (out > 0)
            burst(level);
        return out;
    }

    /** The chamber bursting open: Unstable Matter puffing and splashing out all round it, and a ring of Unstable Matter on the ground. */
    private void burst(ServerLevel level) {
        RandomSource random = level.getRandom();
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY();
        double z = worldPosition.getZ() + 0.5;
        puff(level, x, y + 1, z, 24, 0.3, 0.2);
        puff(level, x, y + 0.6, z, 40, 1.4, 0.4);
        level.sendParticles(ElsewhereParticleTypes.UNSTABLE_MATTER_BIT, x, y + 0.8, z, 80, 1.2, 0.4, 1.2, 0.15);
        for (int i = 0; i < 36; i++) {
            double angle = i * Math.PI * 2 / 36 + random.nextDouble() * 0.15;
            double radius = 1.6 + random.nextDouble() * 1.2;
            level.sendParticles(any(BLOBS, random), x + Math.cos(angle) * radius, y + 0.15,
                z + Math.sin(angle) * radius, 1, 0.05, 0.05, 0.05, 0);
        }
    }

    /** Lets one copy out somewhere free around it. */
    private boolean spawn(ServerLevel level) {
        Vec3 spot = spot(level);
        if (spot == null || !(mob.create(level, EntitySpawnReason.SPAWNER) instanceof Mob copy))
            return false;
        copy.snapTo(spot.x, spot.y, spot.z, level.getRandom().nextFloat() * 360, 0);
        copy.finalizeSpawn(level, level.getCurrentDifficultyAt(copy.blockPosition()), EntitySpawnReason.SPAWNER, null);
        copy.setBaby(false);
        copy.setPersistenceRequired();
        Cloning.markGrown(copy);
        copy.getIndirectPassengers().forEach(Cloning::markCopy);
        level.addFreshEntityWithPassengers(copy);
        float width = copy.getBbWidth();
        float height = copy.getBbHeight();
        level.sendParticles(ElsewhereParticleTypes.UNSTABLE_MATTER_BIT, copy.getX(), copy.getY(0.5), copy.getZ(), 40, width * 0.4,
            height * 0.4, width * 0.4, 0.1);
        puff(level, copy.getX(), copy.getY(0.5), copy.getZ(), 16, width * 0.4, height * 0.4);
        return true;
    }

    /** {@code count} puffs of Unstable Matter around a spot, each a random colour of the Unstable Matter palette. */
    private static void puff(ServerLevel level, double x, double y, double z, int count, double spread, double rise) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < count; i++)
            level.sendParticles(any(PUFFS, random), x, y, z, 1, spread, rise, spread, 0);
    }

    private static <T> T any(T[] options, RandomSource random) {
        return options[random.nextInt(options.length)];
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (mob != null)
            view.store("Mob", EntityType.CODEC, mob);
        tank.write(view.child("Unstable Matter"));
        view.putFloat("Progress", progress);
        view.putInt("Batch", batch);
        view.putInt("Status", status.ordinal());
        view.putInt("Bubbling", bubbling);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        mob = view.read("Mob", EntityType.CODEC).orElse(null);
        view.child("Unstable Matter").ifPresent(tank::read);
        progress = view.getFloatOr("Progress", 0);
        batch = Math.clamp(view.getIntOr("Batch", 0), 0, MAX_BATCH);
        status = Status.values()[Math.clamp(view.getIntOr("Status", 0), 0, Status.values().length - 1)];
        bubbling = view.getIntOr("Bubbling", 0);
        if (mob == null)
            status = Status.NO_MOB;
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        mob = components.get(ElsewhereDataComponents.CLONED_MOB);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (mob != null)
            components.set(ElsewhereDataComponents.CLONED_MOB, mob);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("Mob");
    }
}
