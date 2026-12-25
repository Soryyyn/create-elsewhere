package io.github.soryyyn.elsewhere.depths.pressure.keg;

import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** The upper half of a Voidpress: what joins it on top joins the keg below. */
public class VoidpressHeadBlockEntity extends BlockEntity implements PressureHolder {
    private final Held none = new Held();

    public VoidpressHeadBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VOIDPRESS_HEAD_ENTITY, pos, state);
    }

    private @Nullable VoidpressBlockEntity press() {
        return level != null && level.getBlockEntity(worldPosition.below()) instanceof VoidpressBlockEntity press ? press : null;
    }

    @Override
    public Held held() {
        return press() instanceof VoidpressBlockEntity press ? press.held() : none;
    }

    @Override
    public float size() {
        return press() instanceof VoidpressBlockEntity press ? press.size() : 0;
    }

    @Override
    public PressureHolder vessel() {
        return press() instanceof VoidpressBlockEntity press ? press.vessel() : this;
    }

    @Override
    public boolean opensAt(Direction side) {
        return side == Direction.UP;
    }
}
