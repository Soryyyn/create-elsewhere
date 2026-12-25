package io.github.soryyyn.elsewhere.depths.pressure.canister;

import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Canister Racks that touch, whatever shape they make: one tank, as big as the canisters in them. Nothing fills it. What is drawn from it comes out of
 * one canister after another, so the empty ones can go while the others still give.
 */
final class RackWall implements PressureHolder {
    /** The lowest first. */
    private final List<CanisterRackBlockEntity> racks;
    private final Held held = new Held();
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
        canisters = left = 0;
        for (CanisterRackBlockEntity rack : racks) {
            if (rack.canister().isEmpty())
                continue;
            canisters++;
            if (rack.holds().total() > 0)
                left++;
            held.addAll(rack.holds());
        }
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

    /** Out of the emptiest canister with any of that, then the next. */
    @Override
    public float drain(int strength, float most, boolean simulate) {
        float given = Math.min(most, (float) held().of(strength));
        if (simulate)
            return given;
        float due = given;
        while (due > 0 && racks.stream().filter(rack -> rack.holds().of(strength) > 0)
            .min(Comparator.comparingDouble(rack -> rack.holds().total())).orElse(null) instanceof CanisterRackBlockEntity rack)
            due -= rack.give(strength, due);
        return given - due;
    }

    @Override
    public float drain(float most) {
        float given = 0;
        for (int strength : held().strengths())
            given += drain(strength, most - given, false);
        return given;
    }
}
