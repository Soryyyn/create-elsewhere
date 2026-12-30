package io.github.soryyyn.elsewhere.depths.pressure.machine;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.fluids.potion.PotionFluidHandler;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.recipe.HeatCondition;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.fluid.FluidTank;
import com.zurrtum.create.infrastructure.fluids.BottleFluidInventory;
import com.zurrtum.create.infrastructure.fluids.BucketFluidInventory;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import com.zurrtum.create.infrastructure.fluids.SidedFluidInventory;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import io.github.soryyyn.elsewhere.unstablematter.UnstableMatterTank;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Cooks a {@link Liquid} over heat until nothing is left in the pot but thin air, a minute a bottle, twice as fast seething. The liquid
 * sets how strong the vacuum is. Two bottles fill it with vacuum, and pumps and engines take that out.
 */
public class CondenserBlockEntity extends SmartBlockEntity implements PressureHolder {
    public static final float SIZE = 2;
    /** What one bottle makes: half of what it holds. */
    public static final float BOTTLE_MAKES = SIZE * PER_SIZE / 2;
    /** Ticks a bottle takes over kindled heat. */
    public static final int COOKS = 1200;
    /** How much has to be drawn before a full one cooks on. Else one that a slow pump draws from would start and stop all the time. */
    private static final float SLACK = 0.8F;
    /** So little of another strength goes when a new liquid cooks: an engine does not start on it, so it would stay for good. */
    private static final float DREGS = 0.5F;
    /** Kindled heat needs two ticks for a sip, seething one: half a tick's worth is no whole number of droplets. */
    private static final int SIP_HEAT = 2, SIP = BottleFluidInventory.CAPACITY * SIP_HEAT / COOKS;
    private static final double DROPLET_MAKES = (double) BOTTLE_MAKES / BottleFluidInventory.CAPACITY;
    /** Puffs of steam a tick for each step of strength. */
    private static final float STEAM = 0.25F;
    /** Of the only vacuum it made in worlds that did not save the strength. */
    private static final int BEFORE = 1;
    public static final int POTION = 0, BOTTLES = 1;
    private static final String PRESSURE = "Pressure";
    private static final int[] SLOTS = {POTION, BOTTLES};
    private final Pot pot = new Pot();
    private final Tank tank = new Tank();
    private final Held held = new Held();
    private int warmth;
    private boolean cooking, full;

    public CondenserBlockEntity(BlockPos pos, BlockState state) {
        super(PressureMachines.CONDENSER_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    public WorldlyContainer pot() {
        return pot;
    }

    public Tank tank() {
        return tank;
    }

    /** The tank as a pipe at that side finds it: only at the copper port. No side is a hand, which pours in from anywhere. */
    public @Nullable Tank tank(@Nullable Direction side) {
        return side == null || side == getBlockState().getValue(CondenserBlock.FACING).getOpposite() ? tank : null;
    }

    /** What is in it to cook, or null if nothing is. */
    public @Nullable Liquid liquid() {
        return Liquid.of(tank.getFluid());
    }

    /** Whether a bottle waits in it because no more empty ones fit. */
    public boolean bottlesFull() {
        return !pot.getItem(POTION).isEmpty() && pot.getItem(BOTTLES).getCount() >= Items.GLASS_BOTTLE.getDefaultMaxStackSize();
    }

    /** How fast the heat under it cooks: 0 for none or smouldering, 1 kindled, 2 seething. */
    public int heat() {
        if (level == null)
            return 0;
        HeatLevel heat = BasinBlockEntity.getHeatLevelOf(level.getBlockState(worldPosition.below()));
        return HeatCondition.SUPERHEATED.testBlazeBurner(heat) ? 2 : HeatCondition.HEATED.testBlazeBurner(heat) ? 1 : 0;
    }

    /** Pours what is in a bottle in, and says whether it fit. */
    public boolean pour(ItemStack bottle) {
        return Liquid.of(bottle) != null && tank.preciseInsert(PotionFluidHandler.getFluidFromPotionItem(bottle));
    }

    /** Takes the empty bottles out by hand. */
    public ItemStack takeBottles() {
        ItemStack bottles = pot.getItem(BOTTLES);
        pot.setItem(BOTTLES, ItemStack.EMPTY);
        return bottles;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null)
            return;
        if (level.isClientSide()) {
            steam();
            return;
        }
        emptyBottle();
        int heat = heat();
        Liquid liquid = liquid();
        full = amount() >= capacity() - (full ? SLACK : 0);
        boolean cooks = heat > 0 && liquid != null && !full && makesRoom(liquid);
        if (cooks) {
            warmth += heat;
            if (warmth >= SIP_HEAT) {
                warmth = 0;
                sip(liquid);
            }
            full = amount() >= capacity();
            if (level.getGameTime() % 80 == 0)
                level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5F, 0.6F);
            if (tank.isEmpty())
                level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 0.7F);
        }
        if (cooks != cooking) {
            cooking = cooks;
            sendData();
        }
        showState(liquid);
        setChanged();
        if (level.getGameTime() % 10 == 0)
            sendData();
    }

    /** A bottle that a hopper or funnel put in is poured in once all of it fits, and waits empty to be taken out. */
    private void emptyBottle() {
        ItemStack bottles = pot.getItem(BOTTLES);
        if (pot.getItem(POTION).isEmpty() || bottlesFull() || !pour(pot.getItem(POTION)))
            return;
        pot.setItem(POTION, ItemStack.EMPTY);
        pot.setItem(BOTTLES, bottles.isEmpty() ? new ItemStack(Items.GLASS_BOTTLE) : bottles.copyWithCount(bottles.getCount() + 1));
    }

    /** Whether the vacuum of a liquid can go in with what is there. */
    private boolean makesRoom(Liquid liquid) {
        if (!held.accepts(liquid.strength) && held.amount() < DREGS)
            held.clear();
        return held.accepts(liquid.strength);
    }

    private void sip(Liquid liquid) {
        double room = capacity() - held.amount();
        int droplets = Math.min(Math.min(SIP, tank.getFluid().getAmount()), Mth.ceil(room / DROPLET_MAKES));
        tank.use(droplets);
        held.add(liquid.strength, Math.min(droplets * DROPLET_MAKES, room));
    }

    /** Steam from under its lid in the colour of its liquid: a wisp over water, more and faster the stronger the vacuum. */
    private void steam() {
        BlockState state = getBlockState();
        if (!state.getValue(CondenserBlock.COOKING))
            return;
        Liquid liquid = state.getValue(CondenserBlock.LIQUID);
        RandomSource random = level.getRandom();
        for (float puffs = liquid.strength * STEAM; random.nextFloat() < puffs; puffs--)
            level.addParticle(ColorParticleOption.create(ElsewhereParticleTypes.STEAM, liquid.steam), worldPosition.getX() + 0.3 + 0.4 * random.nextFloat(),
                worldPosition.getY() + 0.95, worldPosition.getZ() + 0.3 + 0.4 * random.nextFloat(), 0, 0.02 + 0.01 * liquid.strength, 0);
    }

    private void showState(@Nullable Liquid liquid) {
        BlockState state = getBlockState();
        BlockState shows = state.setValue(CondenserBlock.COOKING, cooking);
        if (cooking)
            shows = shows.setValue(CondenserBlock.LIQUID, liquid);
        if (state != shows)
            level.setBlockAndUpdate(worldPosition, shows);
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
    public boolean takes() {
        return false;
    }

    @Override
    public boolean opensAt(Direction side) {
        return side == getBlockState().getValue(CondenserBlock.FACING);
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level instanceof ServerLevel)
            Containers.dropContents(level, worldPosition, pot);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, PRESSURE);
        tank.write(view.child("Tank"));
        ContainerHelper.saveAllItems(view.child("Pot"), pot.getItems());
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, PRESSURE, BEFORE, capacity());
        view.child("Tank").ifPresentOrElse(tank::read, () -> tank.setFluid(FluidStack.EMPTY));
        pot.getItems().replaceAll(stack -> ItemStack.EMPTY);
        view.child("Pot").ifPresent(items -> ContainerHelper.loadAllItems(items, pot.getItems()));
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        held.read(components, ElsewhereDataComponents.STORED_PRESSURE, BEFORE, capacity());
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

    /** One liquid at a time, a bucket of it. It never comes out again. Amounts are in droplets. */
    public class Tank extends FluidTank implements SidedFluidInventory {
        private static final int[] SLOTS = {0};

        Tank() {
            super(BucketFluidInventory.CAPACITY);
        }

        public int millibuckets() {
            return isEmpty() ? 0 : Math.max(1, getFluid().getAmount() / UnstableMatterTank.MB);
        }

        private boolean takes(FluidStack stack) {
            return isValid(0, stack) && (isEmpty() || matches(getFluid(), stack));
        }

        private void use(int droplets) {
            int left = getFluid().getAmount() - droplets;
            setFluid(left == 0 ? FluidStack.EMPTY : getFluid().copyWithAmount(left));
        }

        @Override
        public int[] getAvailableSlots(@Nullable Direction side) {
            return SLOTS;
        }

        @Override
        public boolean canInsert(int slot, FluidStack stack, @Nullable Direction side) {
            return isValid(slot, stack);
        }

        @Override
        public boolean canExtract(int slot, FluidStack stack, @Nullable Direction side) {
            return false;
        }

        @Override
        public boolean isValid(int slot, FluidStack stack) {
            return !stack.isEmpty() && Liquid.of(stack) != null;
        }

        @Override
        public void markDirty() {
            CondenserBlockEntity.this.setChanged();
        }
    }

    /** A full bottle goes in, the empty ones come out. */
    private class Pot extends SimpleContainer implements WorldlyContainer {
        Pot() {
            super(2);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return slot == POTION && Liquid.of(stack) != null && tank.takes(PotionFluidHandler.getFluidFromPotionItem(stack));
        }

        @Override
        public int getMaxStackSize() {
            return Items.GLASS_BOTTLE.getDefaultMaxStackSize();
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
            return getItem(POTION).isEmpty() && canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return slot == BOTTLES;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            CondenserBlockEntity.this.setChanged();
        }
    }
}
