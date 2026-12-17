package io.github.soryyyn.elsewhere.gloam;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.gel.GelCubes;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import java.util.Arrays;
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
 * Grows gloam copies of one mob from Gloam ({@link #COST_MB} each, piped in from the top), like a spawner
 * that needs no darkness: a batch of {@link #MIN_BATCH} to {@link #MAX_BATCH} copies takes {@link #FAST_TICKS} ticks
 * at {@link #FAST_RPM} RPM and longer the slower it turns, then the gloam bubbles for {@link #BUBBLE_TICKS} ticks and
 * the copies climb out within {@link #RANGE} blocks. As a spawner, it waits while {@link #MAX_NEARBY} copies of its
 * mob are around, and stops letting a batch out once there are that many. A redstone signal pauses it.
 */
public class CloningChamberBlockEntity extends KineticBlockEntity {
    public static final int CAPACITY_MB = 2000;
    public static final int COST_MB = 250;
    /** How many copies a batch grows, picked at random for each. */
    public static final int MIN_BATCH = 3;
    public static final int MAX_BATCH = 6;
    public static final int MAX_NEARBY = 6;
    public static final int RANGE = 4;
    /**
     * Where the gloam inside sits, in blocks: it falls upward, so it hangs from its top ({@code GLOAM_TOP}) and its
     * surface goes down to {@code GLOAM_TOP - GLOAM_DEPTH} when full.
     */
    public static final float GLOAM_TOP = 15 / 16f;
    public static final float GLOAM_DEPTH = 14 / 16f;
    public static final float FAST_RPM = 256;
    public static final float FAST_TICKS = 200;
    public static final int BUBBLE_TICKS = 40;
    /** Puffs rising out of the gloam and blobs of it, one of each for every colour of the gloam palette. */
    private static final ColorParticleOption[] PUFFS = Arrays.stream(Cloning.GLOAM_PALETTE)
        .mapToObj(color -> ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0xFF000000 | color))
        .toArray(ColorParticleOption[]::new);
    private static final DustParticleOptions[] BLOBS = Arrays.stream(Cloning.GLOAM_PALETTE)
        .mapToObj(color -> new DustParticleOptions(color, 1.6f)).toArray(DustParticleOptions[]::new);
    /** Sends the gloam level at most this often while it is piped in. */
    private static final int SYNC_TICKS = 8;
    /** How long the client keeps the pouring stream after the gloam last rose. */
    private static final int POUR_TICKS = SYNC_TICKS + 4;

    /** What it is doing, for the goggles and the client's bubbling gloam. */
    public enum Status {
        NO_MOB, NO_SPEED, NO_GLOAM, GROWING, CROWDED, NO_ROOM, BUBBLING, POWERED
    }

    private final GloamTank tank = new GloamTank(CAPACITY_MB * GloamTank.MB, this::tankChanged);
    /** A Gloam Gel Cube put in from the top, and the copper sheets of the ones it emptied. */
    private final ChamberCubes cubes = new ChamberCubes(this::setChanged);
    private @Nullable EntityType<?> mob;
    private float progress;
    /** Copies in the batch growing now (0: not picked yet). */
    private int batch;
    private Status status = Status.NO_MOB;
    private int nextTry;
    /** Ticks left until the bubbling gloam lets the copy out (0: not bubbling). */
    private int bubbling;
    private boolean gloamChanged;
    private int syncCooldown;
    /** Client: the gloam level drawn (0..1), last tick's and this tick's, easing after the synced amount. */
    private float shownBefore;
    private float shown;
    private int pouring;
    /** Client: the gloam last tick, to see it rise (-1: not seen yet). */
    private int lastMillibuckets = -1;

    public CloningChamberBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.CLONING_CHAMBER, pos, state);
    }

    public ChamberCubes cubes() {
        return cubes;
    }

    public GloamTank tank() {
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

    /** The gloam the batch growing now needs, in mB. */
    public int gloamNeeded() {
        return Math.max(1, batch) * COST_MB;
    }

    public Status status() {
        return status;
    }

    /** Client: the gloam level to draw, 0 (empty) to 1 (full). */
    public float gloamLevel(float partialTick) {
        return shownBefore + (shown - shownBefore) * partialTick;
    }

    /** Seconds until the growing copy is grown at the current speed, or -1 when it does not grow. */
    public int secondsLeft() {
        float step = step(getSpeed());
        return step <= 0 ? -1 : (int) Math.ceil((1 - progress) / step / 20);
    }

    /** Comparator output: how full of gloam it is, like a tank. */
    public int comparatorOutput() {
        int mb = tank.millibuckets();
        return mb <= 0 ? 0 : 1 + mb * 14 / CAPACITY_MB;
    }

    /** Client: whether gloam is rising in from below right now. */
    public boolean pouring() {
        return pouring > 0;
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
        level.playSound(null, worldPosition, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 1, 0.8f);
        setChanged();
        sendData();
        return InteractionResult.SUCCESS;
    }

    private void tankChanged() {
        setChanged();
        gloamChanged = true;
        if (level != null && !level.isClientSide())
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    private static float step(float speed) {
        return Math.abs(speed) / FAST_RPM / FAST_TICKS;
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
        if (gloamChanged && syncCooldown == 0) {
            gloamChanged = false;
            syncCooldown = SYNC_TICKS;
            sendData();
        }
        if (level.getGameTime() % 10 == 0)
            drainCube();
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
        if (getSpeed() == 0) {
            setStatus(Status.NO_SPEED);
            return;
        }
        if (tank.millibuckets() < gloamNeeded()) {
            setStatus(Status.NO_GLOAM);
            return;
        }
        if (progress < 1) {
            setStatus(Status.GROWING);
            progress = Math.min(1, progress + step(getSpeed()));
            return;
        }
        if (bubbling > 0) {
            setStatus(Status.BUBBLING);
            if (bubbling == BUBBLE_TICKS / 2)
                level.playSound(null, worldPosition, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS,
                    1f, 0.9f);
            if (--bubbling > 0)
                return;
            if (letOut((ServerLevel) level) == 0) {
                nextTry = 20;
                setStatus(Status.NO_ROOM);
                return;
            }
            progress = 0;
            batch = 0;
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
        level.playSound(null, worldPosition, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.8f,
            0.7f);
    }

    private void clientTick() {
        int mb = tank.millibuckets();
        float target = (float) mb / CAPACITY_MB;
        if (lastMillibuckets < 0)
            shown = target;
        else if (mb > lastMillibuckets)
            pouring = POUR_TICKS;
        else if (pouring > 0)
            pouring--;
        lastMillibuckets = mb;
        shownBefore = shown;
        shown += (target - shown) * 0.25f;
        if (Math.abs(target - shown) < 0.001f)
            shown = target;
        if (mob == null)
            return;
        if (status == Status.GROWING)
            progress = Math.min(1, progress + step(getSpeed()));
        if (status == Status.BUBBLING)
            bubble();
    }

    /**
     * Client: the gloam bubbling while the copy comes out: blobs and pops at its surface (underneath, as it hangs from
     * the top), now and then a puff.
     */
    private void bubble() {
        RandomSource random = level.getRandom();
        double x = worldPosition.getX();
        double z = worldPosition.getZ();
        double surface = worldPosition.getY() + GLOAM_TOP - shown * GLOAM_DEPTH;
        level.addParticle(any(BLOBS, random), x + 0.2 + random.nextDouble() * 0.6, surface, z + 0.2 + random.nextDouble() * 0.6, 0,
            -0.05, 0);
        if (random.nextInt(2) == 0)
            level.addParticle(any(PUFFS, random), x + 0.25 + random.nextDouble() * 0.5, worldPosition.getY() + 1,
                z + 0.25 + random.nextDouble() * 0.5, 0, 0, 0);
        if (random.nextInt(3) == 0)
            level.addParticle(ParticleTypes.BUBBLE_POP, x + 0.2 + random.nextDouble() * 0.6, surface,
                z + 0.2 + random.nextDouble() * 0.6, 0, -0.03, 0);
        if (random.nextInt(3) == 0)
            level.addParticle(ElsewhereParticleTypes.GLOAM_BIT, x + 0.3 + random.nextDouble() * 0.4, surface,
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

    /** The chamber bursting open: gloam puffing and splashing out all round it, and a ring of gloam on the ground. */
    private void burst(ServerLevel level) {
        RandomSource random = level.getRandom();
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY();
        double z = worldPosition.getZ() + 0.5;
        puff(level, x, y + 1, z, 24, 0.3, 0.2);
        puff(level, x, y + 0.6, z, 40, 1.4, 0.4);
        level.sendParticles(ElsewhereParticleTypes.GLOAM_BIT, x, y + 0.8, z, 80, 1.2, 0.4, 1.2, 0.15);
        for (int i = 0; i < 36; i++) {
            double angle = i * Math.PI * 2 / 36 + random.nextDouble() * 0.15;
            double radius = 1.6 + random.nextDouble() * 1.2;
            level.sendParticles(any(BLOBS, random), x + Math.cos(angle) * radius, y + 0.15,
                z + Math.sin(angle) * radius, 1, 0.05, 0.05, 0.05, 0);
        }
        level.playSound(null, worldPosition, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, 1, 0.7f);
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
        Cloning.markCopy(copy);
        copy.getIndirectPassengers().forEach(Cloning::markCopy);
        level.addFreshEntityWithPassengers(copy);
        // the copy dripping gloam as it climbs out
        float width = copy.getBbWidth();
        float height = copy.getBbHeight();
        level.sendParticles(ElsewhereParticleTypes.GLOAM_BIT, copy.getX(), copy.getY(0.5), copy.getZ(), 40, width * 0.4,
            height * 0.4, width * 0.4, 0.1);
        puff(level, copy.getX(), copy.getY(0.5), copy.getZ(), 16, width * 0.4, height * 0.4);
        return true;
    }

    /** {@code count} puffs of gloam around a spot, each a random colour of the gloam palette. */
    private static void puff(ServerLevel level, double x, double y, double z, int count, double spread, double rise) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < count; i++)
            level.sendParticles(any(PUFFS, random), x, y, z, 1, spread, rise, spread, 0);
    }

    private static <T> T any(T[] options, RandomSource random) {
        return options[random.nextInt(options.length)];
    }

    /**
     * A bucket from its Gel Cube into the tank each half second while the tank has room. An emptied cube's copper
     * sheets go to their slot; while that slot is full, the last bucket waits.
     */
    private void drainCube() {
        ItemStack cube = cubes.getItem(ChamberCubes.CUBE);
        if (!GelCubes.holds(cube, ElsewhereFluids.GLOAM) || tank.capacityMillibuckets() - tank.millibuckets() < 1000)
            return;
        ItemStack rest = GelCubes.takeBucket(cube);
        if (rest.is(ElsewhereItems.GEL_CUBE)) {
            tank.fill(1000);
            cubes.setItem(ChamberCubes.CUBE, rest);
            return;
        }
        ItemStack sheets = cubes.getItem(ChamberCubes.SHEETS);
        if (!sheets.isEmpty() && (!ItemStack.isSameItemSameComponents(sheets, rest)
            || sheets.getCount() + rest.getCount() > sheets.getMaxStackSize()))
            return;
        tank.fill(1000);
        cubes.setItem(ChamberCubes.CUBE, ItemStack.EMPTY);
        cubes.setItem(ChamberCubes.SHEETS, rest.copyWithCount(sheets.getCount() + rest.getCount()));
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null)
            net.minecraft.world.Containers.dropContents(level, pos, cubes);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (mob != null)
            view.store("Mob", EntityType.CODEC, mob);
        tank.write(view.child("Gloam"));
        if (!clientPacket) {
            if (!cubes.getItem(ChamberCubes.CUBE).isEmpty())
                view.store("Cube", ItemStack.CODEC, cubes.getItem(ChamberCubes.CUBE));
            if (!cubes.getItem(ChamberCubes.SHEETS).isEmpty())
                view.store("Sheets", ItemStack.CODEC, cubes.getItem(ChamberCubes.SHEETS));
        }
        view.putFloat("Progress", progress);
        view.putInt("Batch", batch);
        view.putInt("Status", status.ordinal());
        view.putInt("Bubbling", bubbling);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        mob = view.read("Mob", EntityType.CODEC).orElse(null);
        view.child("Gloam").ifPresent(tank::read);
        if (!clientPacket) {
            cubes.setItem(ChamberCubes.CUBE, view.read("Cube", ItemStack.CODEC).orElse(ItemStack.EMPTY));
            cubes.setItem(ChamberCubes.SHEETS, view.read("Sheets", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        }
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
