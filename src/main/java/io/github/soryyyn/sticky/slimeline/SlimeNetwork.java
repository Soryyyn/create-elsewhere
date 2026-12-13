package io.github.soryyyn.sticky.slimeline;

import io.github.soryyyn.sticky.StickyConfig;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Slime Accumulators and Slimeline Pylons joined up: a pylon joins every accumulator it touches, and a hose joins two
 * pylons once it is full of ooze. Squeezers and Ooze Engines join the accumulator or pylon they sit on.
 * <p>
 * With accumulators on it, each Squeezer presses into its nearest accumulators that have room, and each Engine draws
 * from its nearest that hold charge. Without, what the Squeezers press goes straight to the Engines, and what they do
 * not use is lost. Either way the ooze loses {@link StickyConfig#SLIMELINE_LOSS} per
 * {@link StickyConfig#SLIMELINE_LOSS_BLOCKS} blocks of hose it travels.
 * <p>
 * Built by {@link SlimeNetworks}; the members keep what they did each tick, the network settles it at the end of the
 * tick (so a network built again mid-tick loses nothing).
 */
public class SlimeNetwork {
    private static final int REPORT_TICKS = 10;

    private final Map<BlockPos, List<Link>> links = new HashMap<>();
    private final List<SlimeAccumulatorBlockEntity> accumulators = new ArrayList<>();
    private final List<SlimelinePylonBlockEntity> pylons = new ArrayList<>();
    private final List<Member<SqueezerBlockEntity>> squeezers = new ArrayList<>();
    private final List<Member<OozeEngineBlockEntity>> engines = new ArrayList<>();
    /** Hoses touching it that are not full yet: the Squeezers fill them. */
    private final List<HoseEnd> unfilled = new ArrayList<>();
    private double lineLength;

    private record Link(BlockPos to, double length) {
    }

    /** An accumulator a member reaches, and how much of the ooze arrives (1 = all). */
    private record Reach(SlimeAccumulatorBlockEntity accumulator, double keep) {
    }

    /** One end of a hose: the pylon and where the hose goes from it. */
    public record HoseEnd(SlimelinePylonBlockEntity pylon, BlockPos offset) {
    }

    private static final class Member<T> {
        final T be;
        final BlockPos node;
        /** With accumulators: those it reaches, nearest first. */
        List<Reach> reach = List.of();
        /** Without accumulators (Engines only): what arrives from the nearest Squeezer. */
        double keepFromSqueezer;

        Member(T be, BlockPos node) {
            this.be = be;
            this.node = node;
        }
    }

    private SlimeNetwork() {
    }

    /** What arrives of the ooze after {@code distance} blocks of hose (1 = all). */
    public static double keep(double distance) {
        return Math.pow(1 - StickyConfig.SLIMELINE_LOSS, distance / StickyConfig.SLIMELINE_LOSS_BLOCKS);
    }

    Collection<BlockPos> nodes() {
        Set<BlockPos> nodes = new HashSet<>(links.keySet());
        accumulators.forEach(accumulator -> nodes.add(accumulator.getBlockPos()));
        pylons.forEach(pylon -> nodes.add(pylon.getBlockPos()));
        return nodes;
    }

    public boolean hasAccumulators() {
        return !accumulators.isEmpty();
    }

    /** The first hose touching it that still takes ooze, or null. */
    public @Nullable HoseEnd unfilledHose() {
        for (HoseEnd end : unfilled)
            if (!end.pylon().isRemoved() && end.pylon().hose(end.offset()) != null)
                return end;
        return null;
    }

    // --- building

    static @Nullable SlimeNetwork build(Level level, BlockPos start) {
        if (!start.equals(SlimeNetworks.nodeAt(level, start)))
            return null;
        SlimeNetwork network = new SlimeNetwork();
        Set<BlockPos> seen = new HashSet<>();
        Set<List<BlockPos>> unfilledSeen = new HashSet<>();
        Deque<BlockPos> todo = new ArrayDeque<>();
        seen.add(start);
        todo.add(start);
        while (!todo.isEmpty()) {
            BlockPos node = todo.poll();
            BlockEntity be = level.getBlockEntity(node);
            List<BlockPos> blocks;
            if (be instanceof SlimeAccumulatorBlockEntity accumulator) {
                network.accumulators.add(accumulator);
                blocks = accumulator.blocks();
            } else if (be instanceof SlimelinePylonBlockEntity pylon) {
                network.pylons.add(pylon);
                blocks = List.of(node);
                for (SlimelinePylonBlockEntity.Hose hose : pylon.hoses()) {
                    BlockPos other = node.offset(hose.offset());
                    if (!level.isLoaded(other) || !(level.getBlockEntity(other) instanceof SlimelinePylonBlockEntity far)
                        || far.hose(node.subtract(other)) == null)
                        continue;
                    if (!hose.full()) {
                        if (unfilledSeen.add(node.compareTo(other) < 0 ? List.of(node, other) : List.of(other, node)))
                            network.unfilled.add(new HoseEnd(pylon, hose.offset()));
                        continue;
                    }
                    network.link(node, other, hose.length());
                    if (node.compareTo(other) < 0)
                        network.lineLength += hose.length();
                    if (seen.add(other))
                        todo.add(other);
                }
            } else {
                continue;
            }
            for (BlockPos block : blocks)
                for (Direction side : Direction.values()) {
                    BlockPos next = block.relative(side);
                    if (!level.isLoaded(next))
                        continue;
                    BlockState state = level.getBlockState(next);
                    BlockEntity nextBe = level.getBlockEntity(next);
                    if (state.getBlock() instanceof SlimelinePartBlock) {
                        if (state.getValue(SlimelinePartBlock.FACING) != side)
                            continue;
                        if (nextBe instanceof SqueezerBlockEntity squeezer)
                            network.squeezers.add(new Member<>(squeezer, node));
                        else if (nextBe instanceof OozeEngineBlockEntity engine)
                            network.engines.add(new Member<>(engine, node));
                        continue;
                    }
                    // a pylon joins every accumulator it touches
                    BlockPos other = null;
                    if (be instanceof SlimeAccumulatorBlockEntity && nextBe instanceof SlimelinePylonBlockEntity)
                        other = next;
                    else if (be instanceof SlimelinePylonBlockEntity && nextBe instanceof SlimeAccumulatorBlockEntity)
                        other = SlimeNetworks.nodeAt(level, next);
                    if (other == null || other.equals(node))
                        continue;
                    network.link(node, other, 0);
                    if (seen.add(other))
                        todo.add(other);
                }
        }
        network.measure();
        return network;
    }

    private void link(BlockPos a, BlockPos b, double length) {
        links.computeIfAbsent(a, k -> new ArrayList<>()).add(new Link(b, length));
        links.computeIfAbsent(b, k -> new ArrayList<>()).add(new Link(a, length));
    }

    /** Hose distances from {@code sources} to every node (shortest way). */
    private Map<BlockPos, Double> distances(Collection<BlockPos> sources) {
        Map<BlockPos, Double> distance = new HashMap<>();
        PriorityQueue<Map.Entry<BlockPos, Double>> queue = new PriorityQueue<>(Map.Entry.comparingByValue());
        for (BlockPos source : sources) {
            distance.put(source, 0.0);
            queue.add(Map.entry(source, 0.0));
        }
        while (!queue.isEmpty()) {
            Map.Entry<BlockPos, Double> next = queue.poll();
            if (next.getValue() > distance.getOrDefault(next.getKey(), Double.MAX_VALUE))
                continue;
            for (Link link : links.getOrDefault(next.getKey(), List.of())) {
                double d = next.getValue() + link.length();
                if (d < distance.getOrDefault(link.to(), Double.MAX_VALUE)) {
                    distance.put(link.to(), d);
                    queue.add(Map.entry(link.to(), d));
                }
            }
        }
        return distance;
    }

    private void measure() {
        Map<SlimeAccumulatorBlockEntity, Map<BlockPos, Double>> fromAccumulator = new HashMap<>();
        for (SlimeAccumulatorBlockEntity accumulator : accumulators)
            fromAccumulator.put(accumulator, distances(List.of(accumulator.getBlockPos())));
        List<Member<?>> members = new ArrayList<>(squeezers);
        members.addAll(engines);
        for (Member<?> member : members) {
            List<Map.Entry<SlimeAccumulatorBlockEntity, Double>> reached = new ArrayList<>();
            for (SlimeAccumulatorBlockEntity accumulator : accumulators) {
                Double d = fromAccumulator.get(accumulator).get(member.node);
                if (d != null)
                    reached.add(Map.entry(accumulator, d));
            }
            reached.sort(Map.Entry.comparingByValue(Comparator.naturalOrder()));
            member.reach = reached.stream().map(entry -> new Reach(entry.getKey(), keep(entry.getValue()))).toList();
        }
        if (accumulators.isEmpty() && !squeezers.isEmpty()) {
            Map<BlockPos, Double> fromSqueezers = distances(squeezers.stream().map(squeezer -> squeezer.node).toList());
            for (Member<OozeEngineBlockEntity> engine : engines) {
                Double d = fromSqueezers.get(engine.node);
                engine.keepFromSqueezer = d == null ? 0 : keep(d);
            }
        }
    }

    // --- each tick

    void settle(long now) {
        double pressed = 0;
        double used = 0;
        double lost = 0;
        // what the Squeezers pressed goes into their nearest accumulators with room
        for (Member<SqueezerBlockEntity> squeezer : squeezers) {
            double su = squeezer.be.isRemoved() ? 0 : squeezer.be.pressedAt(now);
            if (su <= 0)
                continue;
            pressed += su;
            double left = su;
            for (Reach reach : squeezer.reach) {
                if (left <= 1e-6)
                    break;
                double fitted = reach.accumulator().charge(left * reach.keep());
                left -= fitted / reach.keep();
                lost += fitted / reach.keep() - fitted;
            }
        }
        // whether the Squeezers press next tick is up to the room left now, before the Engines draw: so a full
        // accumulator lets them go even while it is drawn from, until it is down to RESUME_BELOW
        boolean room = accumulators.stream().anyMatch(accumulator -> !accumulator.full());
        boolean low = accumulators.stream().anyMatch(accumulator -> accumulator.fill() < SqueezerBlockEntity.RESUME_BELOW);
        // what the Engines used comes from their nearest accumulators with charge (or straight from the Squeezers)
        for (Member<OozeEngineBlockEntity> engine : engines) {
            double su = engine.be.isRemoved() ? 0 : engine.be.usedAt(now);
            if (su <= 0)
                continue;
            used += su;
            if (accumulators.isEmpty()) {
                if (engine.keepFromSqueezer > 0)
                    lost += su / engine.keepFromSqueezer - su;
                continue;
            }
            double need = su;
            for (Reach reach : engine.reach) {
                if (need <= 1e-6)
                    break;
                double take = Math.min(need / reach.keep(), reach.accumulator().canGive());
                if (take <= 0)
                    continue;
                double taken = reach.accumulator().draw(take);
                need -= taken * reach.keep();
                lost += taken - taken * reach.keep();
            }
        }
        for (SlimeAccumulatorBlockEntity accumulator : accumulators)
            accumulator.endTick(now);

        // what each Engine may give next tick
        double offered = accumulators.isEmpty() ? pressed
            : accumulators.stream().mapToDouble(SlimeAccumulatorBlockEntity::offer).sum();
        int count = engines.size();
        for (Member<OozeEngineBlockEntity> engine : engines) {
            double keep = accumulators.isEmpty() ? engine.keepFromSqueezer
                : engine.reach.isEmpty() ? 0 : engine.reach.getFirst().keep();
            engine.be.offer(Math.min(StickyConfig.OOZE_ENGINE_MAX_SU, offered / count) * keep, count);
        }
        // whether each Squeezer presses next tick
        boolean fill = unfilledHose() != null;
        for (Member<SqueezerBlockEntity> squeezer : squeezers) {
            boolean press = accumulators.isEmpty() ? count > 0 : squeezer.be.pressing() ? room : low;
            squeezer.be.plan(press, fill);
        }

        if (now % REPORT_TICKS == 0)
            report(pressed, used, lost);
    }

    /** Tells the pylons what goes through, for their goggles and to make the ooze pulse. */
    private void report(double pressed, double used, double lost) {
        int toFill = 0;
        for (HoseEnd end : unfilled) {
            SlimelinePylonBlockEntity.Hose hose = end.pylon().hose(end.offset());
            if (hose != null)
                toFill += hose.needed() - hose.ooze();
        }
        boolean ooze = squeezers.stream().anyMatch(squeezer -> squeezer.be.tank().millibuckets() > 0);
        SlimelinePylonBlockEntity.Report report = new SlimelinePylonBlockEntity.Report(pylons.size(), lineLength,
            pressed, used, lost, toFill, ooze, squeezers.size(), engines.size(), accumulators.size());
        for (SlimelinePylonBlockEntity pylon : pylons)
            if (!pylon.isRemoved())
                pylon.report(report);
    }
}
