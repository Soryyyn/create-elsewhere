package io.github.soryyyn.sticky.heat;

import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import io.github.soryyyn.sticky.magma.MagmaBurnerBlock;
import io.github.soryyyn.sticky.magma.MagmaBurnerBlockEntity;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Heat networks: Heat Pipes and the Magma Burners standing on them. Like Create's stress, worked out again whenever
 * something on a network changes (a pipe or burner placed or broken, a basin or boiler put on a pipe, a burner lit,
 * superheated or out of fuel), at the end of that tick: every pipe gets the network's heat in its
 * {@link BlazeBurnerBlock#HEAT_LEVEL} (what basins and boilers read) and every burner learns whether to burn.
 */
public final class HeatNetworks {
    /** The most pipes and burners one network is followed through, so a huge one can't stall a tick. */
    private static final int MAX_NODES = 4096;
    private static final Map<ServerLevel, Set<BlockPos>> DIRTY = new WeakHashMap<>();

    private HeatNetworks() {
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(HeatNetworks::tick);
    }

    /** Something at {@code pos} changed: its network (or the networks around it) is worked out again this tick. */
    public static void markDirty(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server)
            DIRTY.computeIfAbsent(server, key -> new HashSet<>()).add(pos.immutable());
    }

    private static void tick(ServerLevel level) {
        Set<BlockPos> dirty = DIRTY.remove(level);
        if (dirty == null)
            return;
        Set<BlockPos> done = new HashSet<>();
        for (BlockPos pos : dirty) {
            solve(level, pos, done);
            // a pipe or burner broken here may have split its network: each side is worked out on its own
            for (Direction direction : Direction.values())
                solve(level, pos.relative(direction), done);
        }
    }

    static boolean isPipe(BlockState state) {
        return state.getBlock() instanceof HeatPipeBlock;
    }

    static boolean isBurner(BlockState state) {
        return state.getBlock() instanceof MagmaBurnerBlock;
    }

    /** Follows the network at {@code start} through its pipes and works out its heat. */
    private static void solve(ServerLevel level, BlockPos start, Set<BlockPos> done) {
        if (done.contains(start) || !level.isLoaded(start))
            return;
        BlockState startState = level.getBlockState(start);
        if (!isPipe(startState) && !isBurner(startState))
            return;
        List<BlockPos> pipes = new ArrayList<>();
        List<BlockPos> burners = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            BlockState state = level.getBlockState(pos);
            boolean pipe = isPipe(state);
            if (pipe)
                pipes.add(pos);
            else
                burners.add(pos);
            for (Direction direction : Direction.values()) {
                // pipes lead along their openings; a burner only into the pipe it stands on
                if (pipe ? !HeatPipeBlock.open(state, direction) : direction != Direction.DOWN)
                    continue;
                BlockPos next = pos.relative(direction);
                if (seen.contains(next) || seen.size() >= MAX_NODES || !level.isLoaded(next))
                    continue;
                BlockState nextState = level.getBlockState(next);
                if (isPipe(nextState) || pipe && isBurner(nextState)) {
                    seen.add(next);
                    queue.add(next);
                }
            }
        }
        done.addAll(seen);

        // a burner with no pipe is on its own: it heats what is above it, as it always does
        if (pipes.isEmpty()) {
            for (BlockPos pos : burners)
                if (level.getBlockEntity(pos) instanceof MagmaBurnerBlockEntity burner)
                    burner.setNetwork(null);
            return;
        }
        Set<BlockPos> targets = new HashSet<>();
        for (BlockPos pos : pipes)
            if (HeatPipeBlock.heatsAbove(level.getBlockState(pos)))
                targets.add(pos.above());
        int lit = 0;
        HeatLevel coldest = HeatLevel.SEETHING;
        List<MagmaBurnerBlockEntity> burnerEntities = new ArrayList<>();
        for (BlockPos pos : burners) {
            if (!(level.getBlockEntity(pos) instanceof MagmaBurnerBlockEntity burner))
                continue;
            burnerEntities.add(burner);
            if (burner.heatsSomething())
                targets.add(pos.above());
            HeatLevel own = burner.contribution();
            if (own == HeatLevel.NONE)
                continue;
            lit++;
            if (own.ordinal() < coldest.ordinal())
                coldest = own;
        }
        HeatSummary summary = new HeatSummary(lit, targets.size(), lit > 0 ? coldest : HeatLevel.NONE);
        HeatLevel heat = summary.pipeHeat();
        for (BlockPos pos : pipes) {
            BlockState state = level.getBlockState(pos);
            if (state.getValue(BlazeBurnerBlock.HEAT_LEVEL) != heat)
                level.setBlock(pos, state.setValue(BlazeBurnerBlock.HEAT_LEVEL, heat), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof HeatPipeBlockEntity pipe)
                pipe.setSummary(summary);
        }
        for (MagmaBurnerBlockEntity burner : burnerEntities)
            burner.setNetwork(summary);
    }

    /** The network {@code pos} is on, as its pipe or burner last heard; null if neither or not on a network. */
    public static @Nullable HeatSummary at(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof HeatPipeBlockEntity pipe)
            return pipe.summary();
        if (level.getBlockEntity(pos) instanceof MagmaBurnerBlockEntity burner)
            return burner.network();
        return null;
    }
}
