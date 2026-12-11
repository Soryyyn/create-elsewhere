package io.github.soryyyn.sticky.ooze;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.hive.HoneyTank;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import net.minecraft.core.BlockPos;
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
import org.jspecify.annotations.Nullable;

/**
 * Grows ooze copies of one mob from Mysterious Ooze ({@link #COST_MB} each), like a spawner that needs no darkness: a
 * copy takes {@link #FAST_TICKS} ticks at {@link #FAST_RPM} RPM and longer the slower it turns, then climbs out within
 * {@link #RANGE} blocks. It waits while {@link #MAX_NEARBY} copies of its mob are around.
 */
public class CloningChamberBlockEntity extends KineticBlockEntity {
    public static final int CAPACITY_MB = 2000;
    public static final int COST_MB = 250;
    public static final int MAX_NEARBY = 6;
    public static final int RANGE = 4;
    public static final float FAST_RPM = 256;
    public static final float FAST_TICKS = 200;

    /** What it is doing, for the goggles and the client's growing copy. */
    public enum Status {
        NO_MOB, NO_SPEED, NO_OOZE, GROWING, CROWDED, NO_ROOM
    }

    private final OozeTank tank = new OozeTank(CAPACITY_MB * HoneyTank.MB, this::tankChanged);
    private @Nullable EntityType<?> mob;
    private float progress;
    private Status status = Status.NO_MOB;
    private int nextTry;
    /** Client: the copy drawn growing inside, never ticked. */
    private @Nullable Entity display;

    public CloningChamberBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.CLONING_CHAMBER, pos, state);
    }

    public OozeTank tank() {
        return tank;
    }

    public @Nullable EntityType<?> mob() {
        return mob;
    }

    public float progress() {
        return progress;
    }

    public Status status() {
        return status;
    }

    /** A full Ooze Syringe sets the mob and is emptied. */
    public InteractionResult inject(Player player, ItemStack syringe) {
        CloneSamples samples = OozeSyringeItem.samples(syringe);
        if (samples == null || !samples.full()) {
            if (level != null && !level.isClientSide())
                player.sendOverlayMessage(Component.translatable("create_sticky.cloning.not_enough",
                    samples == null ? 0 : samples.count(), Cloning.SAMPLES));
            return InteractionResult.FAIL;
        }
        if (level == null || level.isClientSide())
            return InteractionResult.SUCCESS;
        mob = samples.type();
        progress = 0;
        syringe.remove(StickyDataComponents.CLONE_SAMPLES);
        level.playSound(null, worldPosition, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 1, 0.8f);
        setChanged();
        sendData();
        return InteractionResult.SUCCESS;
    }

    private void tankChanged() {
        setChanged();
        if (level != null && !level.isClientSide())
            sendData();
    }

    private static float step(float speed) {
        return Math.abs(speed) / FAST_RPM / FAST_TICKS;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || mob == null)
            return;
        if (level.isClientSide()) {
            if (status == Status.GROWING)
                progress = Math.min(1, progress + step(getSpeed()));
            return;
        }
        if (getSpeed() == 0) {
            setStatus(Status.NO_SPEED);
            return;
        }
        if (tank.millibuckets() < COST_MB) {
            setStatus(Status.NO_OOZE);
            return;
        }
        if (progress < 1) {
            setStatus(Status.GROWING);
            progress = Math.min(1, progress + step(getSpeed()));
            return;
        }
        if (--nextTry > 0)
            return;
        nextTry = 20;
        if (nearby() >= MAX_NEARBY) {
            setStatus(Status.CROWDED);
            return;
        }
        if (!spawn((ServerLevel) level)) {
            setStatus(Status.NO_ROOM);
            return;
        }
        tank.drain(COST_MB);
        progress = 0;
        setStatus(Status.GROWING);
        sendData();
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

    /** Lets a grown copy out somewhere free around it, as a spawner does (light does not matter). */
    private boolean spawn(ServerLevel level) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 8; attempt++) {
            double x = worldPosition.getX() + (random.nextDouble() - random.nextDouble()) * RANGE + 0.5;
            double y = worldPosition.getY() + random.nextInt(3) - 1;
            double z = worldPosition.getZ() + (random.nextDouble() - random.nextDouble()) * RANGE + 0.5;
            if (!level.noCollision(mob.getSpawnAABB(x, y, z)))
                continue;
            if (!(mob.create(level, EntitySpawnReason.SPAWNER) instanceof Mob copy))
                return false;
            copy.snapTo(x, y, z, random.nextFloat() * 360, 0);
            copy.finalizeSpawn(level, level.getCurrentDifficultyAt(copy.blockPosition()), EntitySpawnReason.SPAWNER,
                null);
            copy.setBaby(false);
            copy.setPersistenceRequired();
            Cloning.markCopy(copy);
            copy.getIndirectPassengers().forEach(Cloning::markCopy);
            level.addFreshEntityWithPassengers(copy);
            level.levelEvent(2004, worldPosition, 0);
            copy.spawnAnim();
            level.playSound(null, worldPosition, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, 1, 0.7f);
            return true;
        }
        return false;
    }

    /** Client: the copy to draw inside, made once per mob. */
    public @Nullable Entity display() {
        if (mob == null || level == null)
            return null;
        if (display == null || display.getType() != mob) {
            display = mob.create(level, EntitySpawnReason.LOAD);
            if (display != null)
                display.setId(-1);
        }
        return display;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (mob != null)
            view.store("Mob", EntityType.CODEC, mob);
        tank.write(view.child("Ooze"));
        view.putFloat("Progress", progress);
        view.putInt("Status", status.ordinal());
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        mob = view.read("Mob", EntityType.CODEC).orElse(null);
        view.child("Ooze").ifPresent(tank::read);
        progress = view.getFloatOr("Progress", 0);
        status = Status.values()[Math.clamp(view.getIntOr("Status", 0), 0, Status.values().length - 1)];
        if (mob == null)
            status = Status.NO_MOB;
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        mob = components.get(StickyDataComponents.CLONED_MOB);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (mob != null)
            components.set(StickyDataComponents.CLONED_MOB, mob);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("Mob");
    }
}
