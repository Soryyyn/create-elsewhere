package io.github.soryyyn.elsewhere.depths.pressure.canister;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Brought;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * The lower half of a Canister Pump, where a canister stands. While something pumps into its lines the hood comes down on that, and what is pumped goes into
 * it. Nothing draws it out again there. The hood lets go of one that is full, and leaves one alone that holds vacuum of another strength
 * than what is pumped. Only then can machines take it out.
 */
public class CanisterPumpBlockEntity extends SmartBlockEntity implements PressureHolder {
    /** Ticks the hood takes down onto a canister. */
    public static final int FALLS = 4;
    /** Ticks a new canister stands there first, for the claw of a Mechanical Arm to get out of the way, and ticks the hood takes back up. */
    private static final int CLEARS = 7, LIFTS = 8;
    private static final float SLACK = 1E-3F;
    private static final String CANISTER = "Canister", FED = "Fed", GRIPS = "Grips", REFUSES = "Refuses";
    private final Held none = new Held();
    final CanisterSeat seat = new Seat();
    /** The canister that stood there when it last looked. */
    private ItemStack stands = ItemStack.EMPTY;
    private @Nullable Gripped gripped;
    private final Brought brought = new Brought();
    /** Whether the canister there holds vacuum of another strength than what was last pumped to it. */
    private boolean refuses;
    /** The tick from which on the hood can go down, or the canister out. */
    private long clear;
    private boolean fed;
    private long looked;
    private boolean stale = true;
    private double told;

    public CanisterPumpBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.CANISTER_PUMP_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this));
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return super.createRenderBoundingBox().expandTowards(0, 1, 0);
    }

    void lookAgain() {
        stale = true;
    }

    /** Whether something pumps into its lines. */
    public boolean isFed() {
        return fed;
    }

    /** Whether its hood is on the way down to the canister, or on it. */
    public boolean grips() {
        return gripped != null;
    }

    /** Whether the canister there holds vacuum of another strength than what is pumped, so nothing goes in. */
    public boolean refuses() {
        return refuses;
    }

    /** The canister that stands there. */
    public ItemStack canister() {
        return seat.canister();
    }

    public Container seat() {
        return seat;
    }

    @Override
    public Held held() {
        return vessel() == this ? none : vessel().held();
    }

    @Override
    public float size() {
        return vessel() == this ? 0 : VacuumCanisterItem.SIZE;
    }

    /** The canister its hood is down on. */
    @Override
    public PressureHolder vessel() {
        return gripped != null && gripped.joined() ? gripped : this;
    }

    @Override
    public boolean gives() {
        return false;
    }

    /** While its hood is up it wants to know all that is pumped. */
    @Override
    public boolean takesAny() {
        return false;
    }

    @Override
    public void brought(int strength) {
        if (level != null)
            brought.bring(strength, level.getGameTime());
    }

    @Override
    public boolean opensAt(Direction side) {
        return side == getBlockState().getValue(CanisterPumpBlock.FACING).getOpposite();
    }

    /** Whether it could fill that canister. */
    private boolean wants(ItemStack stack) {
        if (!fed || level == null || !(stack.getItem() instanceof VacuumCanisterItem))
            return false;
        VacuumCanisterItem.Carried canister = new VacuumCanisterItem.Carried(stack);
        return !(stack == canister() && refuses) && !isFull(canister) && !isOther(canister.strength());
    }

    private static boolean isFull(PressureHolder canister) {
        return canister.amount() >= canister.capacity() - SLACK;
    }

    /** Whether what is pumped has another strength than that. */
    private boolean isOther(int strength) {
        long now = level.getGameTime();
        return strength != 0 && !brought.lately(strength, now) && brought.otherThan(strength, now) != 0;
    }

    /** Remembers it while nothing is pumped, or the hood would come down again each time a pump stops. */
    private void compare() {
        int strength = new VacuumCanisterItem.Carried(canister()).strength();
        boolean now = strength != 0 && !brought.lately(strength, level.getGameTime()) && (refuses || isOther(strength));
        if (now == refuses)
            return;
        refuses = now;
        sendData();
    }

    private boolean isClear() {
        return level != null && gripped == null && level.getGameTime() >= clear;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        look();
        compare();
        if (isClear() && wants(canister())) {
            gripped = new Gripped(canister());
            tell(ElsewhereSounds.CANISTER_PUMP_GRIP);
        } else if (gripped != null && gripped.joined() && (!fed || refuses || isFull(gripped)))
            letGo();
        if (level.getGameTime() % 10 == 0 && held().amount() != told) {
            told = held().amount();
            sendData();
        }
    }

    private void letGo() {
        gripped = null;
        clear = level.getGameTime() + LIFTS;
        tell(ElsewhereSounds.CANISTER_PUMP_RELEASE);
    }

    private void look() {
        if (!stale && level.getGameTime() - looked < 20)
            return;
        stale = false;
        looked = level.getGameTime();
        boolean now = !LineRun.reach(level, worldPosition, getBlockState().getValue(CanisterPumpBlock.FACING).getOpposite()).feeds().isEmpty()
            || !LineRun.reach(level, worldPosition.above(), Direction.UP).feeds().isEmpty();
        if (now != fed) {
            fed = now;
            sendData();
        }
    }

    private void tell(SoundEvent sound) {
        sendData();
        level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.5F, 0.95F + level.getRandom().nextFloat() * 0.1F);
    }

    /** Something was put in or taken out. */
    private void moved() {
        ItemStack canister = canister().isEmpty() ? ItemStack.EMPTY : canister();
        if (level == null || level.isClientSide() || canister == stands)
            return;
        stands = canister;
        refuses = false;
        if (gripped != null)
            letGo();
        clear = level.getGameTime() + CLEARS;
        setChanged();
        sendData();
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level != null && !canister().isEmpty())
            Block.popResource(level, worldPosition, seat.take());
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (!canister().isEmpty())
            view.store(CANISTER, ItemStack.CODEC, canister());
        if (!clientPacket)
            return;
        view.putBoolean(FED, fed);
        view.putBoolean(GRIPS, grips());
        view.putBoolean(REFUSES, refuses);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        stands = view.read(CANISTER, ItemStack.CODEC).orElse(ItemStack.EMPTY);
        seat.setItem(0, stands);
        gripped = null;
        if (!clientPacket)
            return;
        fed = view.getBooleanOr(FED, false);
        refuses = view.getBooleanOr(REFUSES, false);
        if (view.getBooleanOr(GRIPS, false) && !stands.isEmpty())
            gripped = new Gripped(stands);
    }

    /** Machines put in what can get fuller, and take out what is done. */
    private class Seat extends CanisterSeat {
        @Override
        boolean accepts(ItemStack stack) {
            return wants(stack);
        }

        @Override
        boolean gives() {
            return !stale && isClear() && !wants(canister());
        }

        @Override
        void moved() {
            CanisterPumpBlockEntity.this.moved();
        }
    }

    /** The canister under its hood. */
    private class Gripped extends VacuumCanisterItem.Carried {
        private final long since = now();

        private Gripped(ItemStack canister) {
            super(canister);
        }

        private long now() {
            return level == null ? 0 : level.getGameTime();
        }

        private boolean joined() {
            return level != null && (level.isClientSide() || now() - since >= FALLS);
        }

        @Override
        public boolean gives() {
            return false;
        }

        @Override
        public void brought(int strength) {
            CanisterPumpBlockEntity.this.brought(strength);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            CanisterPumpBlockEntity.this.setChanged();
        }
    }
}
