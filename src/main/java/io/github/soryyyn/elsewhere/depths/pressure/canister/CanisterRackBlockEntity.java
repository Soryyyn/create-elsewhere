package io.github.soryyyn.elsewhere.depths.pressure.canister;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** One rack, and the canister in it. To lines, pumps and engines it is all the racks that touch it ({@link RackWall}). */
public class CanisterRackBlockEntity extends SmartBlockEntity implements PressureHolder {
    private static final String CANISTER = "Canister";
    private static final Held NOTHING = new Held();
    final CanisterSeat seat = new Seat();
    private VacuumCanisterItem.@Nullable Carried stands;
    /** None until something asks for it. */
    @Nullable RackWall wall;
    /** How much its canister held when it last told the players near it. */
    private double told;

    public CanisterRackBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.CANISTER_RACK_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this));
    }

    public Container seat() {
        return seat;
    }

    /** The canister that stands there. */
    public ItemStack canister() {
        return seat.canister();
    }

    /** What that holds. */
    Held holds() {
        return stands == null ? NOTHING : stands.held();
    }

    private RackWall wall() {
        return wall == null ? RackWall.of(this) : wall;
    }

    /** How many canisters stand in the racks that touch. */
    public int canisters() {
        return wall().canisters();
    }

    /** How many of those still hold something. */
    public int left() {
        return wall().left();
    }

    @Override
    public PressureHolder vessel() {
        return wall();
    }

    @Override
    public Held held() {
        return wall().held();
    }

    @Override
    public float size() {
        return wall().size();
    }

    @Override
    public boolean takes() {
        return false;
    }

    @Override
    public List<Integer> strengths() {
        return wall().strengths();
    }

    @Override
    public float amount() {
        return wall().amount();
    }

    @Override
    public float drain(int strength, float most, boolean simulate) {
        return wall().drain(strength, most, simulate);
    }

    @Override
    public boolean opensAt(Direction side) {
        return side.getAxis().isVertical();
    }

    /** Takes up to so much of that strength out of its canister, and says how much that was. */
    float give(int strength, float most) {
        if (stands == null)
            return 0;
        float given = stands.drain(strength, most, false);
        if (!VacuumCanisterItem.holds(stands.held())) {
            stands.held().clear();
            level.playSound(null, worldPosition, ElsewhereSounds.VACUUM_CANISTER_EMPTY, SoundSource.BLOCKS, 0.4F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        }
        if (wall != null)
            wall.recount();
        setChanged();
        return given;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (wall != null)
            return;
        for (Direction side : Direction.values())
            if (RackWall.rack(level, worldPosition.relative(side)) instanceof CanisterRackBlockEntity rack && rack.wall != null)
                rack.wall.scatter();
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (wall != null)
            wall.scatter();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        BlockState state = getBlockState(), shown = state.setValue(CanisterRackBlock.CANISTER, stands != null)
            .setValue(CanisterRackBlock.FILL, Math.round(VacuumCanisterItem.full(canister()) * VacuumCanisterBlock.FULL));
        if (shown != state)
            level.setBlock(worldPosition, shown, Block.UPDATE_CLIENTS);
        if (level.getGameTime() % 10 == 0 && holds().amount() != told) {
            told = holds().amount();
            sendData();
        }
    }

    private void stand(ItemStack canister) {
        stands = canister.isEmpty() ? null : new VacuumCanisterItem.Carried(canister);
        if (wall != null)
            wall.recount();
    }

    private void moved() {
        ItemStack canister = canister();
        if (stands == null ? canister.isEmpty() : canister == stands.canister)
            return;
        stand(canister);
        if (level == null || level.isClientSide())
            return;
        SoundType sound = PressureBlocks.VACUUM_CANISTER.defaultBlockState().getSoundType();
        level.playSound(null, worldPosition, stands == null ? sound.getHitSound() : sound.getPlaceSound(), SoundSource.BLOCKS, 0.6F, 1.2F);
        setChanged();
        sendData();
    }

    @Override
    public void destroy() {
        super.destroy();
        if (level != null && !canister().isEmpty())
            Block.popResource(level, worldPosition, seat.removeItemNoUpdate(0));
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (!canister().isEmpty())
            view.store(CANISTER, ItemStack.CODEC, canister());
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        ItemStack canister = view.read(CANISTER, ItemStack.CODEC).orElse(ItemStack.EMPTY);
        stand(canister);
        seat.setItem(0, canister);
    }

    /** Machines put in what still holds something, and take out what is empty. */
    private class Seat extends CanisterSeat {
        @Override
        boolean accepts(ItemStack stack) {
            return stack.getItem() instanceof VacuumCanisterItem && VacuumCanisterItem.holds(new VacuumCanisterItem.Carried(stack).held());
        }

        @Override
        boolean gives() {
            return !VacuumCanisterItem.holds(holds());
        }

        @Override
        void moved() {
            CanisterRackBlockEntity.this.moved();
        }
    }
}
