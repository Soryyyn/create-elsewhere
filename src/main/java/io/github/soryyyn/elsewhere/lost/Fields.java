package io.github.soryyyn.elsewhere.lost;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToDoubleFunction;
import java.util.function.UnaryOperator;
import net.minecraft.world.level.Level;

/**
 * What the machines of a level do to the space round them, on each side by itself. A machine says so again every tick: one
 * that is broken, unloaded or carried off is forgotten on its own.
 */
public final class Fields<F> {
    private static final int FORGOTTEN_AFTER = 5;
    private final Map<Level, Told<F>> levels = Collections.synchronizedMap(new WeakHashMap<>());

    private record Entry<F>(F field, long told) {
    }

    /** The list is kept for a tick: a bubble with a place in it is asked about for every block that is drawn. */
    private static final class Told<F> {
        private final Map<Object, Entry<F>> machines = new ConcurrentHashMap<>();
        private volatile List<F> list;
        private volatile long listed;
    }

    public void tell(Level level, Object machine, F field) {
        Told<F> told = levels.computeIfAbsent(level, key -> new Told<>());
        told.machines.put(machine, new Entry<>(field, level.getGameTime()));
        told.list = null;
    }

    public F last(Level level, Object machine) {
        Told<F> told = levels.get(level);
        Entry<F> entry = told == null ? null : told.machines.get(machine);
        return entry == null ? null : entry.field;
    }

    /** Changes the one that is least by that measure, until its machine tells again. */
    void change(Level level, ToDoubleFunction<F> measure, UnaryOperator<F> change) {
        Told<F> told = levels.get(level);
        if (told == null)
            return;
        told.machines.entrySet().stream().min(Comparator.comparingDouble(entry -> measure.applyAsDouble(entry.getValue().field)))
            .ifPresent(entry -> entry.setValue(new Entry<>(change.apply(entry.getValue().field), entry.getValue().told)));
        told.list = null;
    }

    public Collection<F> in(Level level) {
        Told<F> told = levels.isEmpty() ? null : levels.get(level);
        if (told == null || told.machines.isEmpty())
            return List.of();
        long now = level.getGameTime();
        List<F> list = told.list;
        if (list == null || told.listed != now) {
            told.machines.values().removeIf(entry -> Math.abs(now - entry.told) > FORGOTTEN_AFTER);
            list = told.machines.values().stream().map(Entry::field).toList();
            told.listed = now;
            told.list = list;
        }
        return list;
    }
}
