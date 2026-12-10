package io.github.soryyyn.sticky.detonation;

import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyRecipes;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A Detonation Chamber: a sulfur cube lives in it (put in with a Sulfur Cube Bucket). Given TNT and a batch it can
 * blast, the cube swallows a TNT, the fuse runs, it blows: the cube takes the blast and lives, and the whole batch is
 * made into what its recipe says. Nothing outside is hurt.
 */
public class DetonationChamberBlockEntity extends SmartBlockEntity {
    /** Ticks from the cube swallowing a TNT to the blast. */
    public static final int FUSE = 80;
    /** Ticks the cube rests after a blast before it takes the next TNT. */
    public static final int REST = 20;

    /** Why it is or isn't blasting. */
    public enum Status {
        LIT, READY, NO_CUBE, NOTHING_TO_BLAST, NO_TNT, FULL
    }

    public final DetonationChamberInventory inventory = new DetonationChamberInventory(this::inventoryChanged,
        this::blastable);
    /** The cube, as the bucket it came in (so it goes back out the same). */
    private ItemStack cube = ItemStack.EMPTY;
    private int fuse = -1;
    private int rest;
    /** Blasts so far: clients see it go up and play the blast. */
    private int blasts;
    private boolean syncPending;
    /** On clients: the status as the server last saw it (clients can't look up recipes). */
    private Status synced = Status.NO_CUBE;
    /** On clients, for the renderer: the blasts it has played, and when the last one went off (render ticks). */
    public int seenBlasts = -1;
    public float blastAt = -1000;

    public DetonationChamberBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.DETONATION_CHAMBER, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    public ItemStack cube() {
        return cube;
    }

    public boolean hasCube() {
        return !cube.isEmpty();
    }

    public int fuse() {
        return fuse;
    }

    public int blasts() {
        return blasts;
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
        notifyUpdate();
        return true;
    }

    /** Takes the cube out as a bucket; empty if there is none or its fuse is lit. */
    public ItemStack takeCube() {
        if (!hasCube() || fuse >= 0)
            return ItemStack.EMPTY;
        ItemStack bucket = cube;
        cube = ItemStack.EMPTY;
        notifyUpdate();
        return bucket;
    }

    public Status status() {
        if (level != null && level.isClientSide())
            return fuse >= 0 ? Status.LIT : synced;
        if (fuse >= 0)
            return Status.LIT;
        if (!hasCube())
            return Status.NO_CUBE;
        ItemStack batch = inventory.getItem(DetonationChamberInventory.BATCH);
        Optional<DetonatingRecipe> recipe = recipe(batch);
        if (batch.isEmpty() || (level instanceof ServerLevel && recipe.isEmpty()))
            return Status.NOTHING_TO_BLAST;
        if (inventory.getItem(DetonationChamberInventory.TNT).isEmpty())
            return Status.NO_TNT;
        if (recipe.isPresent() && !DetonationChamberInventory.fit(inventory.outputs(), worstCase(recipe.get())))
            return Status.FULL;
        return Status.READY;
    }

    private boolean blastable(ItemStack stack) {
        return recipe(stack).isPresent();
    }

    private Optional<DetonatingRecipe> recipe(ItemStack stack) {
        if (stack.isEmpty() || !(level instanceof ServerLevel server))
            return Optional.empty();
        return server.recipeAccess().getRecipeFor(StickyRecipes.DETONATING, new SingleRecipeInput(stack.copyWithCount(1)),
            server).map(RecipeHolder::value);
    }

    /** Everything one item of the batch can make, every chance coming up. */
    private static List<ItemStack> worstCase(DetonatingRecipe recipe) {
        return recipe.results().stream().map(output -> output.create()).toList();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        if (fuse > 0)
            fuse--;
        if (level.isClientSide())
            return;
        if (fuse == 0)
            blast();
        else if (rest > 0)
            rest--;
        else if (status() == Status.READY)
            prime();
        if (syncPending) {
            syncPending = false;
            sendData();
        }
    }

    /** The cube swallows a TNT and the fuse is lit. */
    private void prime() {
        ItemStack tnt = inventory.getItem(DetonationChamberInventory.TNT);
        inventory.setItem(DetonationChamberInventory.TNT, tnt.copyWithCount(tnt.getCount() - 1));
        fuse = FUSE;
        level.playSound(null, worldPosition, SoundEvents.SULFUR_CUBE_ABSORB, SoundSource.BLOCKS, 1, 1);
        level.playSound(null, worldPosition, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
        syncPending = true;
    }

    /** It blows: the batch is made into its results, as much of it as fits, and the cube lives. */
    private void blast() {
        fuse = -1;
        rest = REST;
        blasts++;
        ItemStack batch = inventory.getItem(DetonationChamberInventory.BATCH);
        Optional<DetonatingRecipe> recipe = recipe(batch);
        if (recipe.isPresent()) {
            List<ItemStack> outputs = inventory.outputs();
            int done = 0;
            while (done < batch.getCount()) {
                List<ItemStack> made = recipe.get().assemble(new SingleRecipeInput(batch.copyWithCount(1)),
                    level.getRandom());
                if (!DetonationChamberInventory.fit(outputs, made))
                    break;
                done++;
            }
            inventory.setOutputs(outputs);
            inventory.setItem(DetonationChamberInventory.BATCH, batch.copyWithCount(batch.getCount() - done));
        }
        Vec3 centre = Vec3.atCenterOf(worldPosition);
        level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.2f,
            0.6f + level.getRandom().nextFloat() * 0.2f);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION, centre.x, centre.y, centre.z, 1, 0, 0, 0, 0);
            // smoke out of the vents in the roof
            server.sendParticles(ParticleTypes.LARGE_SMOKE, centre.x, worldPosition.getY() + 1.05, centre.z, 12, 0.2,
                0.05, 0.2, 0.03);
        }
        syncPending = true;
    }

    private void inventoryChanged() {
        setChanged();
        syncPending = true;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server) {
            Containers.dropContents(level, pos, inventory);
            // the cube hops out, alive
            if (hasCube()) {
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
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        inventory.write(view);
        if (!cube.isEmpty())
            view.store("Cube", ItemStack.CODEC, cube);
        view.putInt("Fuse", fuse);
        view.putInt("Blasts", blasts);
        if (clientPacket)
            view.putInt("Status", status().ordinal());
        else
            view.putInt("Rest", rest);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        inventory.read(view);
        cube = view.read("Cube", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        fuse = view.getIntOr("Fuse", -1);
        blasts = view.getIntOr("Blasts", 0);
        if (clientPacket)
            synced = Status.values()[Math.max(0, Math.min(Status.values().length - 1, view.getIntOr("Status", 0)))];
        else
            rest = view.getIntOr("Rest", 0);
    }
}
