package io.github.soryyyn.elsewhere.depths.pressure.canister;

import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** The upper half of a Canister Pump: what joins it on top joins the canister below. */
public class CanisterPumpHeadBlockEntity extends BlockEntity implements PressureHolder {
    private final Held none = new Held();

    public CanisterPumpHeadBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.CANISTER_PUMP_HEAD_ENTITY, pos, state);
    }

    private @Nullable CanisterPumpBlockEntity pump() {
        return level != null && level.getBlockEntity(worldPosition.below()) instanceof CanisterPumpBlockEntity pump ? pump : null;
    }

    @Override
    public Held held() {
        return pump() instanceof CanisterPumpBlockEntity pump ? pump.held() : none;
    }

    @Override
    public float size() {
        return pump() instanceof CanisterPumpBlockEntity pump ? pump.size() : 0;
    }

    @Override
    public PressureHolder vessel() {
        return pump() instanceof CanisterPumpBlockEntity pump ? pump.vessel() : this;
    }

    @Override
    public boolean opensAt(Direction side) {
        return side == Direction.UP;
    }
}
