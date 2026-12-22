package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** A vacuum line. Goggles on it show what the run it is part of holds; the pumps on that run tell it what they move. */
public class VacuumLineBlockEntity extends SmartBlockEntity {
    /** Ticks after which it forgets a pump it no longer hears from. */
    private static final int REMEMBERS = Frost.STEP * 3 / 2;
    private final Map<BlockPos, Flow> flows = new HashMap<>();

    public VacuumLineBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_LINE_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    /** What the pump there moves into this run, or out of it, in atm a minute. */
    void flow(BlockPos pump, float perMinute, boolean into) {
        if (level == null)
            return;
        flows.put(pump, new Flow(perMinute, into, level.getGameTime() + REMEMBERS));
        if (perMinute > 0)
            level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    /** The atm a minute that go through it. What one pump brings another may take on, so in and out don't add up. */
    public float perMinute() {
        if (level == null)
            return 0;
        flows.values().removeIf(flow -> flow.until < level.getGameTime());
        float in = 0, out = 0;
        for (Flow flow : flows.values())
            if (flow.into)
                in += flow.perMinute;
            else
                out += flow.perMinute;
        return Math.max(in, out);
    }

    private record Flow(float perMinute, boolean into, long until) {
    }
}
