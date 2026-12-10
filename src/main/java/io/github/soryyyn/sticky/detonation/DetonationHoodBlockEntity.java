package io.github.soryyyn.sticky.detonation;

import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinInput;
import com.zurrtum.create.content.processing.basin.BasinOperatingBlockEntity;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyRecipes;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * A Detonation Hood over a basin, like a press or mixer: a sulfur cube lives in its glass bell (put in with a Sulfur
 * Cube Bucket). When the basin holds something a blast makes into something else, and TNT, the shaft lowers the bell
 * onto the basin, the cube swallows one TNT from it, the fuse runs and it blows: the cube takes the blast and lives,
 * and what is in the basin goes through its recipe as often as it can, up to {@link #GOES_PER_BLAST} times. Then the
 * bell rises again. Nothing outside is hurt.
 */
public class DetonationHoodBlockEntity extends BasinOperatingBlockEntity {
    /** Ticks from the cube swallowing a TNT to the blast. */
    public static final int FUSE = 80;
    /** How often one blast does its recipe: a stack's worth. */
    public static final int GOES_PER_BLAST = 64;
    private static final Object DETONATING_KEY = new Object();

    /** What the hood is doing. */
    public enum Phase {
        IDLE, LOWERING, LIT, RISING
    }

    /** Why it is or isn't blasting, for goggles. */
    public enum Status {
        WORKING, LIT, NO_BASIN, NO_CUBE, STOPPED, NOTHING_TO_BLAST, NO_TNT, READY
    }

    /** The cube, as the bucket it came in (so it goes back out the same). */
    private ItemStack cube = ItemStack.EMPTY;
    private Phase phase = Phase.IDLE;
    /** Where the bell is: 0 up in the hood, 1 down on the basin. */
    private float bell;
    private int fuse = -1;
    /** Blasts so far: clients see it go up and play the blast. */
    private int blasts;
    /** The status clients were last sent; on clients, the status as the server last saw it. */
    private Status synced = Status.NO_CUBE;
    /** On clients, for the renderer: the blasts it has played, and when the last one went off (render ticks). */
    public int seenBlasts = -1;
    public float blastAt = -1000;

    public DetonationHoodBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.DETONATION_HOOD, pos, state);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, -1.5, 0);
    }

    public ItemStack cube() {
        return cube;
    }

    public boolean hasCube() {
        return !cube.isEmpty();
    }

    public Phase phase() {
        return phase;
    }

    public int fuse() {
        return fuse;
    }

    public int blasts() {
        return blasts;
    }

    /** Where the bell is, a part of a tick on: 0 up in the hood, 1 down on the basin. */
    public float bell(float partialTick) {
        float step = turning() ? step() * partialTick : 0;
        return switch (phase) {
            case LOWERING -> Math.min(1, bell + step);
            case RISING -> Math.max(0, bell - step);
            default -> bell;
        };
    }

    /** Whether a sulfur cube bucket holds a grown cube: babies can't swallow anything. */
    public static boolean grown(ItemStack bucket) {
        return bucket.is(Items.SULFUR_CUBE_BUCKET)
            && bucket.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag().getIntOr("age", 0) >= 0;
    }

    /** Puts the cube from a bucket in; false if one lives here already or it is a baby. */
    public boolean putCube(ItemStack bucket) {
        if (hasCube() || !grown(bucket))
            return false;
        cube = bucket.copyWithCount(1);
        basinChecker.scheduleUpdate();
        notifyUpdate();
        return true;
    }

    /** Takes the cube out as a bucket; empty if there is none or the bell is down. */
    public ItemStack takeCube() {
        if (!hasCube() || phase != Phase.IDLE)
            return ItemStack.EMPTY;
        ItemStack bucket = cube;
        cube = ItemStack.EMPTY;
        notifyUpdate();
        return bucket;
    }

    private boolean turning() {
        return getSpeed() != 0 && isSpeedRequirementFulfilled();
    }

    /** How far the bell moves a tick: down in 2 s at 32 RPM, a quarter second at 256 RPM. */
    private float step() {
        return 1f / Mth.clamp(1280 / Math.abs(getSpeed()), 5, 40);
    }

    public Status status() {
        if (level != null && level.isClientSide())
            return synced;
        if (phase == Phase.LIT)
            return Status.LIT;
        if (phase != Phase.IDLE)
            return Status.WORKING;
        Optional<BasinBlockEntity> basin = getBasin();
        if (basin.isEmpty())
            return Status.NO_BASIN;
        if (!hasCube())
            return Status.NO_CUBE;
        if (!turning())
            return Status.STOPPED;
        if (getMatchingRecipes() == null)
            return Status.NOTHING_TO_BLAST;
        if (tntSlot(basin.get()) < 0)
            return Status.NO_TNT;
        return Status.READY;
    }

    @Override
    protected boolean updateBasin() {
        boolean done = super.updateBasin();
        if (level != null && !level.isClientSide() && status() != synced)
            sendData();
        return done;
    }

    @Override
    public void startProcessingBasin() {
        if (phase != Phase.IDLE || !hasCube() || getBasin().map(DetonationHoodBlockEntity::tntSlot).orElse(-1) < 0)
            return;
        super.startProcessingBasin();
        phase = Phase.LOWERING;
    }

    /** The first of the basin's input slots holding TNT, or -1. */
    private static int tntSlot(BasinBlockEntity basin) {
        for (int slot = 0; slot < 9; slot++)
            if (basin.itemCapability.getItem(slot).is(Items.TNT))
                return slot;
        return -1;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        boolean server = !level.isClientSide();
        switch (phase) {
            case LOWERING -> {
                if (turning())
                    bell = Math.min(1, bell + step());
                if (server && bell >= 1)
                    seal();
            }
            case LIT -> {
                if (fuse > 0)
                    fuse--;
                if (server && fuse == 0)
                    blast();
            }
            case RISING -> {
                if (turning())
                    bell = Math.max(0, bell - step());
                if (server && bell <= 0) {
                    phase = Phase.IDLE;
                    basinChecker.scheduleUpdate();
                    sendData();
                }
            }
            default -> {
            }
        }
    }

    /** The bell is down: the cube swallows a TNT from the basin and the fuse is lit (or, the TNT gone, it rises). */
    private void seal() {
        Optional<BasinBlockEntity> basin = getBasin();
        int slot = basin.map(DetonationHoodBlockEntity::tntSlot).orElse(-1);
        if (slot < 0) {
            phase = Phase.RISING;
        } else {
            BasinBlockEntity b = basin.get();
            ItemStack tnt = b.itemCapability.getItem(slot);
            b.itemCapability.setItem(slot, tnt.copyWithCount(tnt.getCount() - 1));
            b.itemCapability.setChanged();
            phase = Phase.LIT;
            fuse = FUSE;
            level.playSound(null, worldPosition.below(), SoundEvents.SULFUR_CUBE_ABSORB, SoundSource.BLOCKS, 1, 1);
            level.playSound(null, worldPosition.below(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
        }
        sendData();
    }

    /** It blows: what is in the basin goes through its recipe as often as it can, and the cube lives. */
    private void blast() {
        fuse = -1;
        blasts++;
        phase = Phase.RISING;
        Optional<BasinBlockEntity> basin = getBasin();
        if (basin.isPresent()) {
            BasinBlockEntity b = basin.get();
            Recipe<?> recipe = currentRecipe instanceof DetonatingRecipe ? currentRecipe : getMatchingRecipes();
            if (recipe instanceof DetonatingRecipe detonating) {
                int goes = 0;
                while (goes < GOES_PER_BLAST && detonating.apply(new BasinInput(b)))
                    goes++;
                if (goes > 0) {
                    b.inputTank.sendDataImmediately();
                    b.notifyChangeOfContents();
                }
            }
        }
        double x = worldPosition.getX() + 0.5, y = worldPosition.getY() - 1, z = worldPosition.getZ() + 0.5;
        level.playSound(null, worldPosition.below(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.2f,
            0.6f + level.getRandom().nextFloat() * 0.2f);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION, x, y + 0.4, z, 1, 0, 0, 0, 0);
            // smoke out from under the bell's rim
            server.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.05, z, 14, 0.35, 0.02, 0.35, 0.04);
        }
        currentRecipe = null;
        sendData();
    }

    @Override
    protected void onBasinRemoved() {
        if (phase == Phase.LOWERING)
            phase = Phase.RISING;
    }

    @Override
    protected boolean isRunning() {
        return phase != Phase.IDLE;
    }

    @Override
    protected boolean matchStaticFilters(RecipeHolder<? extends Recipe<?>> recipe) {
        return recipe.value().getType() == StickyRecipes.DETONATING;
    }

    @Override
    protected Object getRecipeCacheKey() {
        return DETONATING_KEY;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        // the cube hops out, alive
        if (level instanceof ServerLevel server && hasCube()) {
            SulfurCube released = EntityTypes.SULFUR_CUBE.create(server, EntityType.createDefaultStackConfig(server,
                cube, null), pos, EntitySpawnReason.BUCKET, true, false);
            if (released != null) {
                released.loadFromBucketTag(cube.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY)
                    .copyTag());
                released.setFromBucket(true);
                server.addFreshEntityWithPassengers(released);
            }
            cube = ItemStack.EMPTY;
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (!cube.isEmpty())
            view.store("Cube", ItemStack.CODEC, cube);
        view.putInt("Phase", phase.ordinal());
        view.putFloat("Bell", bell);
        view.putInt("Fuse", fuse);
        view.putInt("Blasts", blasts);
        if (clientPacket) {
            synced = status();
            view.putInt("Status", synced.ordinal());
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        cube = view.read("Cube", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        phase = Phase.values()[Mth.clamp(view.getIntOr("Phase", 0), 0, Phase.values().length - 1)];
        bell = view.getFloatOr("Bell", 0);
        fuse = view.getIntOr("Fuse", -1);
        blasts = view.getIntOr("Blasts", 0);
        if (clientPacket)
            synced = Status.values()[Mth.clamp(view.getIntOr("Status", 0), 0, Status.values().length - 1)];
    }
}
