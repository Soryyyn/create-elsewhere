package io.github.soryyyn.elsewhere.depths.pressure.station;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.trains.station.StationBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Brought;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.MatterSlot;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A Train Station that sends a train to another one of its kind, in any dimension, when its schedule says so ({@link TeleportInstruction}).
 * The one that sends it pays: vacuum as strong as at the bottom of the void and a piece of Stabilized Matter, for each wagon.
 */
public class UnstableStationBlockEntity extends StationBlockEntity implements PressureHolder {
    /** Four times a Void Lung. */
    public static final float SIZE = 4;
    /** Vacuum for a wagon. A train of more wagons than that fills it for takes all it can hold. */
    public static final float DRAWS = 4;
    /** What drawing tick by tick may leave out. */
    private static final float SLACK = 1E-3F;
    private static final String PRESSURE = "Pressure";
    private final Held held = new Held();
    private final Brought brought = new Brought();
    private final MatterSlot matter = new MatterSlot(() -> {
        changed = true;
        setChanged();
    });
    private int wrong;
    private boolean changed;
    private int shown = -1;
    private Wait wait = Wait.NONE;
    /** How many wagons the train has that waits. */
    private int wagons;
    /** Its redstone signal, and the one it was told to give next. */
    private int signal, told;

    public UnstableStationBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public BlockEntityType<?> getType() {
        return PressureMachines.UNSTABLE_STATION_ENTITY;
    }

    @Override
    public Holder<BlockEntityType<?>> typeHolder() {
        return getType().builtInRegistryHolder();
    }

    @Override
    public boolean isValidBlockState(BlockState state) {
        return getType().isValid(state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        super.addBehaviours(behaviours);
        behaviours.replaceAll(behaviour -> behaviour instanceof DirectBeltInputBehaviour depot ? new BeltInput(depot) : behaviour);
    }

    public MatterSlot matter() {
        return matter;
    }

    /** Its matter, then the schedule that lies on it. */
    public Container stock() {
        return new Stock();
    }

    public Wait waits() {
        return wait;
    }

    public int wagons() {
        return wagons;
    }

    /** The strength of vacuum that comes and that it can't use, 0 if none does. */
    public int wrong() {
        return wrong;
    }

    /** Whether it holds enough vacuum to send so many wagons. */
    public boolean hasVacuum(int wagons) {
        return amount() >= vacuumFor(wagons) - SLACK;
    }

    private float vacuumFor(int wagons) {
        return Math.min(DRAWS * wagons, capacity());
    }

    /** Whether it has what sending so many wagons costs, or else what it lacks. */
    Wait lacks(int wagons) {
        return !hasVacuum(wagons) ? Wait.VACUUM : matter.pieces() < Math.min(wagons, matter.getMaxStackSize()) ? Wait.MATTER : Wait.NONE;
    }

    void pay(int wagons) {
        held.take(Math.min(vacuumFor(wagons), held.amount()));
        matter.removeItem(0, wagons);
        changed = true;
    }

    void waits(Wait why, int wagons) {
        if (wait == why && this.wagons == wagons)
            return;
        wait = why;
        this.wagons = wagons;
        changed = true;
    }

    /** Gives that much redstone signal for as long as it is told so every tick: the strongest, if more than one train has to do with it. */
    void signals(int strength) {
        told = Math.max(told, strength);
    }

    int signal() {
        return signal;
    }

    private GlobalPos here(ServerLevel level) {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level instanceof ServerLevel server)
            UnstableStations.of(server.getServer()).add(server.getServer(), here(server));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server))
            return;
        if (!held.accepts(needs()))
            held.clear();
        wrong = brought.wrongFor(needs(), server.getGameTime());
        if (signal != told) {
            signal = told;
            setChanged();
            server.updateNeighborsAt(worldPosition, getBlockState().getBlock(), null);
        }
        told = 0;
        if (wait != Wait.NONE && !trainPresent)
            waits(Wait.NONE, 0);
        int shows = Math.round(amount() * 10) * 100 + wrong;
        if (changed || shows != shown && server.getGameTime() % 10 == 0) {
            shown = shows;
            changed = false;
            notifyUpdate();
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        if (!(level instanceof ServerLevel server))
            return;
        UnstableStations.of(server.getServer()).forget(server.getServer(), here(server));
        Containers.dropContents(level, worldPosition, matter);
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
    public int needs() {
        return Held.BOTTOM;
    }

    @Override
    public void brought(int strength) {
        if (level != null)
            brought.bring(strength, level.getGameTime());
    }

    /** A schedule lies on top. */
    @Override
    public boolean opensAt(Direction side) {
        return side != Direction.UP;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, PRESSURE);
        view.store("Matter", ItemStack.OPTIONAL_CODEC, matter.getItem(0));
        if (!clientPacket) {
            view.putInt("Signal", signal);
            return;
        }
        view.store("Waits", Wait.CODEC, wait);
        view.putInt("Wagons", wagons);
        view.putInt("Wrong", wrong);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, PRESSURE, Held.BOTTOM, capacity());
        matter.getItems().set(0, view.read("Matter", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        wait = view.read("Waits", Wait.CODEC).orElse(Wait.NONE);
        wagons = view.getIntOr("Wagons", 0);
        wrong = view.getIntOr("Wrong", 0);
        signal = view.getIntOr("Signal", 0);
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

    private class Stock extends CompoundContainer implements WorldlyContainer {
        Stock() {
            super(matter, depotBehaviour.itemHandler);
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return IntStream.range(0, getContainerSize()).toArray();
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
            return canPlaceItem(slot, stack);
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return slot > 0;
        }
    }

    /** Belts bring matter as well as schedules. */
    private class BeltInput extends DirectBeltInputBehaviour {
        private final DirectBeltInputBehaviour depot;

        BeltInput(DirectBeltInputBehaviour depot) {
            super(UnstableStationBlockEntity.this);
            this.depot = depot;
            allowingBeltFunnels();
        }

        @Override
        public ItemStack handleInsertion(TransportedItemStack carried, Direction side, boolean simulate) {
            if (!carried.stack.is(ElsewhereItems.STABILIZED_MATTER))
                return depot.handleInsertion(carried, side, simulate);
            int fits = Math.min(carried.stack.getCount(), matter.getMaxStackSize() - matter.pieces());
            if (!simulate && fits > 0)
                matter.load(carried.stack.copyWithCount(fits));
            return carried.stack.copyWithCount(carried.stack.getCount() - Math.max(0, fits));
        }
    }
}
