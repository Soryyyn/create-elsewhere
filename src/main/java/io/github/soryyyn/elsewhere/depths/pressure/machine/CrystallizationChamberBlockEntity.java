package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.depths.pressure.Brought;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.unstablematter.UnstableMatterTank;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereTriggers;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One layer of a Crystallization Chamber pillar. The bottom layer holds the whole pillar's water, dust and vacuum; the
 * layers above hand everything down to it. A cycle grows a shard in every layer from a dust each, while the water is
 * full and vacuum keeps coming, of exactly the strength that crystal needs.
 */
public class CrystallizationChamberBlockEntity extends SmartBlockEntity implements PressureHolder {
    public static final int MAX_HEIGHT = 5;
    /** Millibuckets of water each layer needs. */
    public static final int WATER = 1000;
    public static final float SIZE = 2;
    /** Vacuum a cycle uses for each layer: a twentieth of what a lung holds. */
    public static final float DRAWS = 0.5F;
    public static final int CYCLE = 2400;
    public static final int DUST = 0, SHARDS = 1;
    private static final String PRESSURE = "Pressure";
    private static final int[] SLOTS = {DUST, SHARDS};
    private final Hold hold = new Hold();
    private final ChamberWater water = new ChamberWater(WATER * UnstableMatterTank.MB, this::setChanged);
    private final Held held = new Held();
    private final Brought brought = new Brought();
    /** The strength of vacuum that comes and that it can't use, 0 if none does. */
    private int wrong;
    private int progress;
    /** The crystal growing and in how many layers, or null between cycles. */
    private @Nullable Seed growing;
    private int layers;
    private int height = 1;

    public CrystallizationChamberBlockEntity(BlockPos pos, BlockState state) {
        super(PressureMachines.CRYSTALLIZATION_CHAMBER_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    public int storey() {
        BlockState state = getBlockState();
        return state.hasProperty(CrystallizationChamberBlock.STOREY) ? state.getValue(CrystallizationChamberBlock.STOREY) : 0;
    }

    public boolean isController() {
        return storey() == 0;
    }

    /** The bottom layer of this pillar, which holds everything. */
    public CrystallizationChamberBlockEntity controller() {
        if (level == null || isController())
            return this;
        return level.getBlockEntity(worldPosition.below(storey())) instanceof CrystallizationChamberBlockEntity bottom ? bottom : this;
    }

    /** How many layers the pillar has, counted from its bottom one. */
    public int height() {
        return controller().height;
    }

    private int measure() {
        int layers = 1;
        while (layers < MAX_HEIGHT && level.getBlockState(worldPosition.above(layers)).getBlock() instanceof CrystallizationChamberBlock
            && level.getBlockState(worldPosition.above(layers)).getValue(CrystallizationChamberBlock.STOREY) == layers)
            layers++;
        return layers;
    }

    public WorldlyContainer hold() {
        return controller().hold;
    }

    public ChamberWater water() {
        return controller().water;
    }

    public @Nullable Seed growing() {
        return controller().growing;
    }

    public int layers() {
        return controller().layers;
    }

    /** How far the crystal has grown this cycle, from 0 to 1. */
    public float progress() {
        return controller().progress / (float) CYCLE;
    }

    /** What the crystal in the glass is: the one growing, or else the one grown and not taken out yet. */
    public @Nullable Seed shown() {
        CrystallizationChamberBlockEntity bottom = controller();
        if (bottom.growing != null)
            return bottom.growing;
        ItemStack shards = bottom.hold.getItem(SHARDS);
        for (Seed seed : Seed.values())
            if (!shards.isEmpty() && seed.shard().filter(item -> shards.is(item)).isPresent())
                return seed;
        return null;
    }

    /** Puts dust in by hand, and says whether any went in. */
    public boolean add(ItemStack stack) {
        CrystallizationChamberBlockEntity bottom = controller();
        if (!bottom.hold.canPlaceItem(DUST, stack))
            return false;
        ItemStack in = bottom.hold.getItem(DUST);
        int moved = Math.min(stack.getCount(), stack.getMaxStackSize() - in.getCount());
        if (moved <= 0)
            return false;
        bottom.hold.setItem(DUST, stack.copyWithCount(in.getCount() + moved));
        stack.shrink(moved);
        return true;
    }

    public ItemStack takeShards() {
        CrystallizationChamberBlockEntity bottom = controller();
        ItemStack shards = bottom.hold.getItem(SHARDS);
        bottom.hold.setItem(SHARDS, ItemStack.EMPTY);
        return shards;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        if (!isController()) {
            handDown();
            return;
        }
        int measured = measure();
        if (measured != height) {
            height = measured;
            water.resize(WATER * height);
            if (growing != null && layers > height)
                loseLayers();
            sendData();
        }
        int needs = needs();
        if (needs != 0 && !held.accepts(needs))
            held.clear();
        wrong = brought.wrongFor(needs, level.getGameTime());
        grow();
        setChanged();
        if (level.getGameTime() % 10 == 0)
            sendData();
    }

    private void grow() {
        if (growing == null) {
            ItemStack dust = hold.getItem(DUST);
            Seed seed = Seed.of(dust);
            if (seed == null || dust.getCount() < height || !hasVacuum()
                || water.millibuckets() < WATER * height || !fits(seed, height))
                return;
            dust.shrink(height);
            growing = seed;
            layers = height;
            progress = 0;
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.6F, 0.6F);
            sendData();
            return;
        }
        if (progress < CYCLE) {
            float draw = DRAWS * layers / CYCLE;
            if (held.amount() < draw)
                return;
            held.take(draw);
            progress++;
            if (progress % 200 == 0)
                level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5F, 0.5F + progress / (float) CYCLE);
            return;
        }
        if (!fits(growing, layers))
            return;
        Item shard = growing.shard().orElse(null);
        if (shard != null) {
            ItemStack out = hold.getItem(SHARDS);
            hold.setItem(SHARDS, new ItemStack(shard, out.getCount() + layers));
        }
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 1, 0.8F);
        if (level instanceof ServerLevel server)
            ElsewhereTriggers.SHARD_GROWN.triggerNear(server, Vec3.atCenterOf(worldPosition), 16);
        growing = null;
        progress = 0;
        sendData();
    }

    /** Whether so many shards of this crystal fit with what is already waiting to be taken out. */
    private boolean fits(Seed seed, int count) {
        Item shard = seed.shard().orElse(null);
        if (shard == null)
            return true;
        ItemStack out = hold.getItem(SHARDS);
        return out.isEmpty() || out.is(shard) && out.getCount() + count <= out.getMaxStackSize();
    }

    /** A layer that was a bottom one and had a chamber put under it hands what it held to its new bottom layer. */
    private void handDown() {
        if (hold.isEmpty() && water.isEmpty() && held.isEmpty() && growing == null)
            return;
        CrystallizationChamberBlockEntity bottom = controller();
        if (bottom == this)
            return;
        for (int slot = 0; slot < hold.getContainerSize(); slot++) {
            ItemStack stack = hold.removeItemNoUpdate(slot);
            if (slot != SHARDS)
                bottom.add(stack);
            else if (!stack.isEmpty() && bottom.hold.getItem(SHARDS).isEmpty())
                bottom.hold.setItem(SHARDS, stack.copyAndClear());
            if (!stack.isEmpty())
                Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, stack);
        }
        bottom.water.insert(water.getFluid().copy());
        water.setFluid(FluidStack.EMPTY);
        if (bottom.held.accepts(held.strength()))
            bottom.held.add(held.strength(), Math.min(held.amount(), bottom.capacity() - bottom.held.amount()));
        held.clear();
        dropGrowingDust();
        progress = 0;
        setChanged();
    }

    /** Gives back the dust of a crystal that will not finish. */
    private void dropGrowingDust() {
        if (growing == null)
            return;
        dropDust(growing, layers);
        growing = null;
    }

    /** Its top was taken off while the crystal grew: it grows on in the layers left, and the others' dust comes back. */
    private void loseLayers() {
        dropDust(growing, layers - height);
        layers = height;
    }

    private void dropDust(Seed seed, int count) {
        ItemStack dust = seed.dust().map(item -> new ItemStack(item, count)).orElse(ItemStack.EMPTY);
        Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, dust);
    }

    /** Of the crystal that grows, or else of the dust in it. Without dust it takes nothing. */
    @Override
    public int needs() {
        CrystallizationChamberBlockEntity bottom = controller();
        Seed seed = bottom.growing == null ? Seed.of(bottom.hold.getItem(DUST)) : bottom.growing;
        return seed == null ? 0 : seed.strength;
    }

    @Override
    public boolean takes() {
        return needs() != 0;
    }

    @Override
    public void brought(int strength) {
        if (level != null)
            brought.bring(strength, level.getGameTime());
    }

    /** Whether it holds vacuum of the strength it needs. */
    public boolean hasVacuum() {
        return needs() != 0 && strength() == needs();
    }

    /** The strength of vacuum that comes and that it can't use, 0 if none does. */
    public int wrong() {
        return controller().wrong;
    }

    @Override
    public Held held() {
        return held;
    }

    @Override
    public float size() {
        return SIZE;
    }

    @Override
    public PressureHolder vessel() {
        return controller();
    }

    @Override
    public boolean gives() {
        return false;
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level instanceof ServerLevel) {
            Containers.dropContents(level, worldPosition, hold);
            dropGrowingDust();
        }
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, PRESSURE);
        view.putInt("Progress", progress);
        if (clientPacket)
            view.putInt("Wrong", wrong);
        view.putInt("Layers", layers);
        view.putInt("Height", height);
        if (growing != null)
            view.putString("Growing", growing.id());
        water.write(view.child("Water"));
        ContainerHelper.saveAllItems(view.child("Hold"), hold.getItems());
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, PRESSURE, Held.BOTTOM, capacity());
        wrong = view.getIntOr("Wrong", 0);
        progress = view.getIntOr("Progress", 0);
        layers = view.getIntOr("Layers", 0);
        height = view.getIntOr("Height", 1);
        growing = view.getString("Growing").map(Seed::byId).orElse(null);
        water.resize(WATER * height);
        view.child("Water").ifPresentOrElse(water::read, () -> water.setFluid(FluidStack.EMPTY));
        hold.getItems().replaceAll(stack -> ItemStack.EMPTY);
        view.child("Hold").ifPresent(items -> ContainerHelper.loadAllItems(items, hold.getItems()));
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        held.read(components, ElsewhereDataComponents.STORED_PRESSURE, Held.BOTTOM, capacity());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        held.write(components);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        Held.discard(output, PRESSURE);
    }

    /** Dust goes in, the shards come out. */
    private class Hold extends SimpleContainer implements WorldlyContainer {
        Hold() {
            super(2);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            ItemStack in = getItem(slot);
            return switch (slot) {
                case DUST -> Seed.of(stack) != null && (in.isEmpty() || ItemStack.isSameItemSameComponents(in, stack));
                default -> false;
            };
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
            return canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return slot == SHARDS;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            CrystallizationChamberBlockEntity.this.setChanged();
        }
    }
}
