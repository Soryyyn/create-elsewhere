package io.github.soryyyn.elsewhere.depths.pressure;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** What goes through one piece of a run, as the pumps and regulators on that run tell it. Only the server knows. */
public final class Flows {
    /** Ticks after which it forgets a pump it no longer hears from. */
    private static final int REMEMBERS = Frost.STEP * 3 / 2;
    private final BlockEntity piece;
    private final Map<BlockPos, Flow> flows = new HashMap<>();

    Flows(BlockEntity piece) {
        this.piece = piece;
    }

    /** What the pump there moves into this run, or out of it, a minute, and how strong that is. */
    void hear(BlockPos pump, int strength, float perMinute, boolean into) {
        Level level = piece.getLevel();
        if (level == null)
            return;
        flows.put(pump, new Flow(strength, perMinute, into, level.getGameTime() + REMEMBERS));
        if (perMinute > 0)
            level.scheduleTick(piece.getBlockPos(), piece.getBlockState().getBlock(), 1);
    }

    /** How much goes through it a minute. What one pump brings another may take on, so in and out don't add up. */
    float perMinute() {
        forget();
        float in = 0, out = 0;
        for (Flow flow : flows.values())
            if (flow.into)
                in += flow.perMinute;
            else
                out += flow.perMinute;
        return Math.max(in, out);
    }

    /** How strong what goes through it is. */
    List<Integer> strengths() {
        forget();
        return flows.values().stream().filter(flow -> flow.perMinute > 0 && flow.strength > 0).map(Flow::strength).toList();
    }

    private void forget() {
        Level level = piece.getLevel();
        flows.values().removeIf(flow -> level == null || flow.until < level.getGameTime());
    }

    private record Flow(int strength, float perMinute, boolean into, long until) {
    }
}
