package io.github.soryyyn.elsewhere.depths.pressure;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** How strong the vacuum is that pumps bring into a run with nothing on it that holds any, as they tell each piece. Only the server knows. */
public final class Flows {
    /** Ticks after which it forgets a pump it no longer hears from. */
    private static final int REMEMBERS = Frost.STEP * 3 / 2;
    private final BlockEntity piece;
    private final Map<BlockPos, Flow> flows = new HashMap<>();

    Flows(BlockEntity piece) {
        this.piece = piece;
    }

    /** How strong what the pump there brings is. */
    void hear(BlockPos pump, int strength) {
        Level level = piece.getLevel();
        if (level != null)
            flows.put(pump, new Flow(strength, level.getGameTime() + REMEMBERS));
    }

    List<Integer> strengths() {
        Level level = piece.getLevel();
        flows.values().removeIf(flow -> level == null || flow.until < level.getGameTime());
        return flows.values().stream().map(Flow::strength).toList();
    }

    private record Flow(int strength, long until) {
    }
}
