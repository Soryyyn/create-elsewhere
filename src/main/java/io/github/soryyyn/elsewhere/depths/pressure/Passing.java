package io.github.soryyyn.elsewhere.depths.pressure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.function.DoubleSupplier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What a pump or a regulator got at its back and has not passed on yet. It holds a little of each strength apart, so what its front does
 * not take never holds up the rest.
 */
public final class Passing implements PressureHolder {
    private record Part(int strength, double amount) {
        private static final Codec<List<Part>> LIST = RecordCodecBuilder.<Part>create(part -> part.group(
            Codec.intRange(1, Held.BOTTOM).fieldOf("strength").forGetter(Part::strength),
            Codec.DOUBLE.fieldOf("amount").forGetter(Part::amount)).apply(part, Part::new)).listOf();
    }

    private static final String KEY = "Passing";
    private final NavigableMap<Integer, Held> parts = new TreeMap<>();
    private final DoubleSupplier most;
    private final Runnable changed;

    /** @param most how much of each strength it takes */
    Passing(DoubleSupplier most, Runnable changed) {
        this.most = most;
        this.changed = changed;
    }

    private Held of(int strength) {
        return parts.computeIfAbsent(strength, s -> new Held());
    }

    @Override
    public Held held() {
        return parts.values().stream().filter(part -> !part.isEmpty()).reduce(new Held(), (weaker, stronger) -> stronger);
    }

    @Override
    public float amount() {
        return (float) parts.values().stream().mapToDouble(Held::amount).sum();
    }

    @Override
    public List<Integer> strengths() {
        return parts.entrySet().stream().filter(part -> !part.getValue().isEmpty()).map(NavigableMap.Entry::getKey).toList();
    }

    @Override
    public float size() {
        return (float) most.getAsDouble() / PER_SIZE;
    }

    @Override
    public boolean takesAny() {
        return false;
    }

    @Override
    public float fill(int strength, float most, boolean simulate) {
        float taken = strength == 0 ? 0 : Mth.clamp((float) (this.most.getAsDouble() - of(strength).amount()), 0, most);
        if (!simulate)
            keep(strength, taken);
        return taken;
    }

    /** Takes back what could not be passed on, if there is room or not. */
    void keep(int strength, float amount) {
        if (amount <= 0)
            return;
        of(strength).add(strength, amount);
        setChanged();
    }

    @Override
    public float drain(int strength, float most, boolean simulate) {
        float given = strength == 0 ? 0 : Math.min(most, (float) of(strength).amount());
        if (!simulate && given > 0) {
            of(strength).take(given);
            setChanged();
        }
        return given;
    }

    @Override
    public void setChanged() {
        changed.run();
    }

    void write(ValueOutput view) {
        List<Part> list = new ArrayList<>();
        for (int strength : strengths())
            list.add(new Part(strength, of(strength).amount()));
        view.store(KEY, Part.LIST, list);
    }

    void read(ValueInput view) {
        parts.clear();
        view.read(KEY, Part.LIST).ifPresent(list -> list.forEach(part -> of(part.strength).add(part.strength, part.amount)));
    }
}
