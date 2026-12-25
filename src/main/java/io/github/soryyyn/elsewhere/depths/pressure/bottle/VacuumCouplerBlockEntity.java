package io.github.soryyyn.elsewhere.depths.pressure.bottle;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.zurrtum.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Grips a Vacuum Bottle on the belt or Depot two blocks below, and is that bottle for as long as it does: lines, pumps and engines on
 * top of it fill or empty it as if it stood there. It fills bottles when something pumps into its line, else it empties them. It lets
 * go of one that won't get any fuller, or that is empty. Of a stack it takes one after the other in.
 */
public class VacuumCouplerBlockEntity extends SmartBlockEntity implements PressureHolder {
    /** What it does with bottles, by what its line leads to. */
    public enum Work {
        NOTHING, FILLS, EMPTIES;

        private static final List<Work> ALL = List.of(values());
    }

    /** Ticks its arm takes down to a bottle, and how long a bottle waits for it to be out of the way again. */
    public static final int FALLS = 6;
    private static final int LEAVES = 4;
    /** Ticks without anything going in or out after which nothing more will. */
    private static final int QUIET = 20;
    /** So little is no flow, but rounding. */
    private static final double TRICKLE = 1E-5;
    private static final float SLACK = 1E-3F;
    private static final String INSIDE = "Inside", WORK = "Work", GRIPS = "Grips", PRESSURE = "Pressure";
    private final Held none = new Held();
    private LineRun run = LineRun.NONE;
    private long looked;
    private boolean stale = true;
    private Work work = Work.NOTHING;
    /** Taken off a stack of empty ones, until it is full. */
    private ItemStack inside = ItemStack.EMPTY;
    private @Nullable Gripped gripped;
    /** The last one it let go of: a Depot offers it again and again. */
    private @Nullable TransportedItemStack released;
    /** On the client: whether its arm is down on a bottle, and what is in that. */
    private boolean grips;
    private final Held seen = new Held();
    private double told;

    public VacuumCouplerBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_COUPLER_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(new BeltProcessingBehaviour(this).whenItemEnters(this::comes).whileItemHeld(this::stands));
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return super.createRenderBoundingBox().expandTowards(0, -1, 0);
    }

    void lookAgain() {
        stale = true;
    }

    public Work work() {
        return work;
    }

    /** Whether its arm is down on a bottle. */
    public boolean grips() {
        return level != null && level.isClientSide() ? grips : gripped != null && gripped.leaves == 0;
    }

    @Override
    public Held held() {
        return level != null && level.isClientSide() ? seen : vessel() == this ? none : vessel().held();
    }

    @Override
    public float size() {
        return level != null && level.isClientSide() ? grips ? VacuumBottleItem.SIZE : 0 : vessel() == this ? 0 : VacuumBottleItem.SIZE;
    }

    /** The bottle its arm is down on. */
    @Override
    public PressureHolder vessel() {
        return gripped != null && gripped.joined() ? gripped : this;
    }

    @Override
    public boolean opensAt(Direction side) {
        return side == Direction.UP;
    }

    private ProcessingResult comes(TransportedItemStack item, TransportedItemStackHandlerBehaviour below) {
        if (item == released || !(item.stack.getItem() instanceof VacuumBottleItem))
            return ProcessingResult.PASS;
        look();
        PressureHolder bottle = new VacuumBottleItem.Carried(item.stack);
        boolean wanted = work == Work.FILLS ? !bottle.reaches(Pressure.DEEPEST) : VacuumBottleItem.holds(bottle.held());
        return wanted || !inside.isEmpty() ? stands(item, below) : ProcessingResult.PASS;
    }

    private ProcessingResult stands(TransportedItemStack item, TransportedItemStackHandlerBehaviour below) {
        if (level == null || !(item.stack.getItem() instanceof VacuumBottleItem))
            return ProcessingResult.PASS;
        look();
        if (inside.isEmpty() && item.stack.getCount() > 1) {
            ItemStack rest = item.stack.copy();
            inside = rest.split(1);
            item.stack = rest;
            setChanged();
        }
        ItemStack bottle = inside.isEmpty() ? item.stack : inside;
        if (gripped == null || gripped.bottle != bottle) {
            gripped = new Gripped(bottle, level.getGameTime());
            tell(ElsewhereSounds.VACUUM_COUPLER_GRIP);
        }
        gripped.seen = level.getGameTime();
        if (gripped.leaves == 0) {
            if (!done(gripped))
                return ProcessingResult.HOLD;
            gripped.leaves = LEAVES;
            tell(ElsewhereSounds.VACUUM_COUPLER_RELEASE);
        }
        if (--gripped.leaves > 0)
            return ProcessingResult.HOLD;
        gripped = null;
        if (inside.isEmpty()) {
            released = item;
            return ProcessingResult.PASS;
        }
        TransportedItemStack out = item.copy();
        out.stack = inside;
        inside = ItemStack.EMPTY;
        setChanged();
        below.handleProcessingOnItem(item, TransportedResult.convertToAndLeaveHeld(List.of(out), item.copy()));
        return ProcessingResult.HOLD;
    }

    private boolean done(Gripped bottle) {
        boolean quiet = bottle.seen - bottle.moved >= QUIET;
        return switch (work) {
            case FILLS -> bottle.vu() >= Pressure.DEEPEST - SLACK || quiet && bottle.seen - bottle.sated <= 1;
            case EMPTIES -> !VacuumBottleItem.holds(bottle.held());
            case NOTHING -> quiet || !VacuumBottleItem.holds(bottle.held());
        };
    }

    private void look() {
        if (level == null || !stale && level.getGameTime() - looked < 20)
            return;
        stale = false;
        looked = level.getGameTime();
        run = LineRun.reach(level, worldPosition, Direction.UP);
        Work now = !run.feeds().isEmpty() ? Work.FILLS : !run.pumps().isEmpty() ? Work.EMPTIES : Work.NOTHING;
        if (now != work) {
            work = now;
            sendData();
        }
    }

    private void tell(SoundEvent sound) {
        sendData();
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.5F, 0.95F + level.getRandom().nextFloat() * 0.1F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        look();
        if (gripped != null && level.getGameTime() - gripped.seen > 1) {
            gripped = null;
            sendData();
        }
        if (gripped == null && !inside.isEmpty() && level.getGameTime() % QUIET == 0 && !waits()) {
            Block.popResource(level, worldPosition.below(), inside);
            inside = ItemStack.EMPTY;
            setChanged();
        }
        if (level.getGameTime() % 10 == 0 && held().total() != told) {
            told = held().total();
            sendData();
        }
    }

    /** Whether the stack it took a bottle from is still there, on a belt that stands. */
    private boolean waits() {
        TransportedItemStackHandlerBehaviour below = BlockEntityBehaviour.get(level, worldPosition.below(2), TransportedItemStackHandlerBehaviour.TYPE);
        boolean[] there = {false};
        if (below != null)
            below.handleProcessingOnAllItems(item -> {
                there[0] |= item.stack.getItem() instanceof VacuumBottleItem;
                return TransportedResult.doNothing();
            });
        return there[0];
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level != null && !inside.isEmpty())
            Block.popResource(level, worldPosition, inside);
        inside = ItemStack.EMPTY;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (!clientPacket) {
            if (!inside.isEmpty())
                view.store(INSIDE, ItemStack.CODEC, inside);
            return;
        }
        view.putInt(WORK, work.ordinal());
        view.putBoolean(GRIPS, grips());
        held().write(view, PRESSURE);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        if (!clientPacket) {
            inside = view.read(INSIDE, ItemStack.CODEC).orElse(ItemStack.EMPTY);
            return;
        }
        work = Work.ALL.get(view.getIntOr(WORK, 0));
        grips = view.getBooleanOr(GRIPS, false);
        seen.read(view, PRESSURE, Held.BOTTOM);
    }

    /** The bottle under its arm. */
    private class Gripped extends VacuumBottleItem.Carried {
        private final long since;
        /** When the belt last said it is there, when something last went in or out, and when something last could not fill it. */
        private long seen, moved, sated = Long.MIN_VALUE / 2;
        private double before = held().total();
        private int leaves;

        private Gripped(ItemStack bottle, long now) {
            super(bottle);
            since = seen = moved = now;
        }

        /** Whether the arm is down on it, and it has not been taken away since. */
        private boolean joined() {
            return leaves == 0 && !bottle.isEmpty() && level.getGameTime() - seen <= 1 && level.getGameTime() - since >= FALLS;
        }

        @Override
        public void sated() {
            sated = level.getGameTime();
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (Math.abs(held().total() - before) > TRICKLE) {
                before = held().total();
                moved = level.getGameTime();
            }
            VacuumCouplerBlockEntity.this.setChanged();
            if (level.getBlockEntity(worldPosition.below(2)) instanceof SmartBlockEntity below)
                below.setChanged();
        }
    }
}
