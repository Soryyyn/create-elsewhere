package io.github.soryyyn.elsewhere.depths.pressure;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import org.jspecify.annotations.Nullable;

/** Moves vacuum from holders to others: each strength apart, and only to those that take it. */
public final class Transfer {
    private Transfer() {
    }

    /**
     * Moves up to most, never more than both sides can, and says how much. Holders on one side share alike.
     *
     * @param passing what was on its way already, which goes first, and keeps what could not be passed on
     * @param turn    counts up: at 0 the strength there is most of goes first, then each tick another, so that none takes all of a pump's speed
     */
    public static float move(@Nullable Passing passing, List<PressureHolder> from, List<PressureHolder> to, float most, long turn) {
        NavigableMap<Integer, Float> there = new TreeMap<>();
        List<PressureHolder> sources = new ArrayList<>(from);
        if (passing != null)
            sources.add(passing);
        for (PressureHolder holder : sources)
            for (int strength : holder.strengths())
                there.merge(strength, holder.drain(strength, Float.MAX_VALUE, true), Float::sum);
        there.values().removeIf(amount -> amount <= 0);
        if (there.isEmpty() || most <= 0)
            return 0;
        int plenty = plenty(there);
        List<PressureHolder> open = to.stream().filter(PressureHolder::takesAny).toList();
        List<Integer> strengths = new ArrayList<>(there.keySet());
        Collections.rotate(strengths, -strengths.indexOf(plenty) - (int) (turn % strengths.size()));
        float left = most;
        for (int strength : strengths)
            if (left > 0)
                left -= move(passing, strength, there.get(strength), left, from, to.stream().filter(holder -> strength == plenty || !open.contains(holder)).toList());
        return most - left;
    }

    /**
     * What an empty holder gets where there is more than one strength: what there is most of, or the stronger where that is alike. Of a
     * strength that only trickles in it would run empty again and again.
     */
    private static int plenty(NavigableMap<Integer, Float> there) {
        int plenty = there.firstKey();
        for (int strength : there.keySet())
            if (there.get(strength) >= there.get(plenty))
                plenty = strength;
        return plenty;
    }

    private static float move(@Nullable Passing passing, int strength, float there, float most, List<PressureHolder> from, List<PressureHolder> to) {
        float room = 0;
        for (PressureHolder holder : to)
            room += holder.fill(strength, most, true);
        float moving = Math.min(most, Math.min(there, room));
        if (moving <= 0)
            return 0;
        float taken = passing == null ? 0 : passing.drain(strength, moving, false);
        taken += share(from, moving - taken, (holder, part) -> holder.drain(strength, part, false));
        float given = share(to, taken, (holder, part) -> holder.fill(strength, part, false));
        if (passing != null)
            passing.keep(strength, taken - given);
        return given;
    }

    /** Moves so much, the same through each holder that can, and what one cannot through the others. Says how much it moved. */
    static float share(List<PressureHolder> holders, float amount, Moves moves) {
        List<PressureHolder> open = new ArrayList<>(holders);
        float left = amount;
        while (left > 0 && !open.isEmpty()) {
            float each = left / open.size(), before = left;
            for (Iterator<PressureHolder> next = open.iterator(); next.hasNext();) {
                float part = moves.move(next.next(), Math.min(each, left));
                left -= part;
                if (part < each)
                    next.remove();
            }
            if (left == before)
                break;
        }
        return amount - Math.max(0, left);
    }

    /** Fills or drains a holder by up to so much, and says how much. */
    interface Moves {
        float move(PressureHolder holder, float most);
    }
}
