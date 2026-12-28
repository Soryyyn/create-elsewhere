package io.github.soryyyn.elsewhere.depths.pressure.canister;

import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Canister Racks that touch, whatever shape they make: one holder, as big as the canisters in them. Nothing fills it. What is drawn from it comes out of
 * one canister after another, so the empty ones can go while the others still give. Canisters of different strength stay apart: each
 * gives only to what takes its strength.
 */
final class RackWall implements PressureHolder {
    /** The lowest first. */
    private final List<CanisterRackBlockEntity> racks;
    /** What an engine there runs on: the strength of the emptiest canister, and all there is of that. */
    private final Held held = new Held();
    private final NavigableMap<Integer, Double> amounts = new TreeMap<>();
    private int canisters, left;
    private boolean counted;

    private RackWall(List<CanisterRackBlockEntity> racks) {
        this.racks = racks;
        racks.forEach(rack -> rack.wall = this);
    }

    /** The one that rack is part of, as far as it is loaded. */
    static RackWall of(CanisterRackBlockEntity first) {
        Map<BlockPos, CanisterRackBlockEntity> found = new HashMap<>(Map.of(first.getBlockPos(), first));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(found.keySet());
        Level level = first.getLevel();
        while (level != null && !next.isEmpty()) {
            BlockPos at = next.poll();
            for (Direction side : Direction.values()) {
                BlockPos there = at.relative(side);
                if (!found.containsKey(there) && rack(level, there) instanceof CanisterRackBlockEntity rack) {
                    found.put(there, rack);
                    next.add(there);
                }
            }
        }
        return new RackWall(found.values().stream().sorted(Comparator.comparing(CanisterRackBlockEntity::getBlockPos)).toList());
    }

    static @Nullable CanisterRackBlockEntity rack(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof CanisterRackBlockEntity rack && !rack.isRemoved() ? rack : null;
    }

    /** A rack came or went: they find together anew when something next asks. */
    void scatter() {
        racks.forEach(rack -> rack.wall = null);
    }

    void recount() {
        counted = false;
    }

    private void count() {
        if (counted)
            return;
        counted = true;
        held.clear();
        amounts.clear();
        canisters = left = 0;
        for (CanisterRackBlockEntity rack : racks) {
            if (rack.canister().isEmpty())
                continue;
            canisters++;
            if (rack.holds().isEmpty())
                continue;
            left++;
            amounts.merge(rack.holds().strength(), rack.holds().amount(), Double::sum);
        }
        if (emptiest(0) instanceof CanisterRackBlockEntity rack)
            held.add(rack.holds().strength(), amounts.get(rack.holds().strength()));
    }

    /** The rack with the emptiest canister that still holds vacuum of that strength, or of any for 0. */
    private @Nullable CanisterRackBlockEntity emptiest(int strength) {
        return racks.stream().filter(rack -> !rack.holds().isEmpty() && (strength == 0 || rack.holds().strength() == strength))
            .min(Comparator.comparingDouble(rack -> rack.holds().amount())).orElse(null);
    }

    int canisters() {
        count();
        return canisters;
    }

    /** How many of them still hold something. */
    int left() {
        count();
        return left;
    }

    @Override
    public Held held() {
        count();
        return held;
    }

    @Override
    public List<Integer> strengths() {
        count();
        return List.copyOf(amounts.keySet());
    }

    @Override
    public float amount() {
        count();
        return (float) amounts.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    @Override
    public float size() {
        return canisters() * VacuumCanisterItem.SIZE;
    }

    @Override
    public boolean takes() {
        return false;
    }

    /** Each rack that gives something says so itself. */
    @Override
    public void setChanged() {
    }

    /** Out of the emptiest canister of that strength, then the next. */
    @Override
    public float drain(int strength, float most, boolean simulate) {
        count();
        float given = Math.min(most, amounts.getOrDefault(strength, 0D).floatValue());
        if (simulate)
            return given;
        float due = given;
        while (due > 0 && emptiest(strength) instanceof CanisterRackBlockEntity rack)
            due -= rack.give(strength, due);
        return given - due;
    }
}
