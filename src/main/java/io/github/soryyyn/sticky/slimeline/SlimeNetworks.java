package io.github.soryyyn.sticky.slimeline;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * The Slimeline networks of each server level: built when a block asks for its own, dropped whenever anything about
 * them changes (cheap to build again), settled at the end of every level tick.
 */
public final class SlimeNetworks {
    /** Cleared when the server stops. */
    private static final Map<Level, SlimeNetworks> LEVELS = new HashMap<>();

    private final Map<BlockPos, SlimeNetwork> byNode = new HashMap<>();
    private final Set<SlimeNetwork> networks = new LinkedHashSet<>();
    private long settledAt = Long.MIN_VALUE;

    private SlimeNetworks() {
    }

    public static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            SlimeNetworks networks = LEVELS.get(level);
            if (networks != null)
                networks.settle(level);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> LEVELS.clear());
    }

    /** Something about the networks of {@code level} changed: they are built again when next asked for. */
    public static void changed(@Nullable Level level) {
        if (level == null || level.isClientSide())
            return;
        SlimeNetworks networks = LEVELS.get(level);
        if (networks != null) {
            networks.byNode.clear();
            networks.networks.clear();
        }
    }

    /** Server: the network of the node at {@code node} (an accumulator's controller or a pylon), or null. */
    public static @Nullable SlimeNetwork at(Level level, BlockPos node) {
        if (level.isClientSide())
            return null;
        SlimeNetworks networks = LEVELS.computeIfAbsent(level, l -> new SlimeNetworks());
        SlimeNetwork network = networks.byNode.get(node);
        if (network != null)
            return network;
        network = SlimeNetwork.build(level, node);
        if (network == null)
            return null;
        for (BlockPos pos : network.nodes())
            networks.byNode.put(pos, network);
        networks.networks.add(network);
        return network;
    }

    /**
     * The node a block at {@code pos} stands for: the controller of an accumulator, a pylon, or null (also when it is
     * not loaded).
     */
    public static @Nullable BlockPos nodeAt(Level level, BlockPos pos) {
        if (!level.isLoaded(pos))
            return null;
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof SlimelinePylonBlockEntity)
            return pos;
        if (be instanceof SlimeAccumulatorBlockEntity part) {
            SlimeAccumulatorBlockEntity controller = part.controllerAccumulator();
            return controller == null ? null : controller.getBlockPos();
        }
        return null;
    }

    private void settle(ServerLevel level) {
        long now = level.getGameTime();
        // under /tick freeze the level still ends its ticks, but no time passes and nothing turns
        if (now == settledAt)
            return;
        settledAt = now;
        for (SlimeNetwork network : new ArrayList<>(networks))
            network.settle(now);
    }
}
