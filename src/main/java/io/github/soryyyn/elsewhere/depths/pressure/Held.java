package io.github.soryyyn.elsewhere.depths.pressure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What a holder holds, by how hard its source pulled: 1 atm from a condenser, 10 from a lung at the bottom of the void. A pump puts each
 * part only where it pulls harder than what is there ({@link PressureHolder#fill}), so pumps gather weak pressure but never make it
 * stronger. Whatever uses pressure up takes the weakest first.
 */
public final class Held {
    /** So much of it, from a source that pulled so many tenths of an atm. */
    public record Part(int strength, double amount) {
        public static final Codec<Part> CODEC = RecordCodecBuilder.create(part -> part.group(
            Codec.intRange(1, BOTTOM).fieldOf("strength").forGetter(Part::strength),
            Codec.DOUBLE.fieldOf("amount").forGetter(Part::amount)).apply(part, Part::new));
        public static final StreamCodec<ByteBuf, Part> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Part::strength, ByteBufCodecs.DOUBLE, Part::amount, Part::new);
    }

    /** Strengths are whole tenths of an atm, what goggles show. */
    private static final int PER_ATM = 10;
    public static final int BOTTOM = (int) Pressure.DEEPEST * PER_ATM;
    private static final Codec<List<Part>> PARTS = Part.CODEC.listOf();
    private static final String FROM = "From";
    /** What adding and taking tick by tick leaves over. */
    private static final double DREGS = 1E-6;
    /** Floats are too coarse for a big tank: what a slow pump moves a tick would be rounded away beside the thousands it holds. */
    private final NavigableMap<Integer, Double> parts = new TreeMap<>();

    /** How strong what a source makes is that pulls so many atm. Where gauges already show -10, it is the bottom of the void. */
    public static int strength(float pull) {
        return PressureHolder.needle(-pull) == (int) Pressure.DEEPEST ? BOTTOM : Math.max(1, Math.round(pull * PER_ATM));
    }

    /** The hardest that something so strong can make a holder pull, in atm. */
    static float pull(int strength) {
        return strength / (float) PER_ATM;
    }

    public double total() {
        double total = 0;
        for (double amount : parts.values())
            total += amount;
        return total;
    }

    public double of(int strength) {
        return parts.getOrDefault(strength, 0D);
    }

    /** How strong its parts are, the weakest first. */
    public List<Integer> strengths() {
        return List.copyOf(parts.keySet());
    }

    public void add(int strength, double amount) {
        if (amount > 0)
            parts.merge(strength, amount, Double::sum);
    }

    void take(int strength, double amount) {
        parts.computeIfPresent(strength, (same, there) -> there - amount > DREGS ? there - amount : null);
    }

    /** Uses up so much of it, the weakest first. */
    public void take(double amount) {
        for (int strength : strengths()) {
            double part = Math.min(amount, of(strength));
            take(strength, part);
            amount -= part;
            if (amount <= 0)
                return;
        }
    }

    /** The void pulls on all of it at least so hard. */
    void deepen(int strength) {
        Map<Integer, Double> weaker = parts.headMap(strength);
        if (weaker.isEmpty())
            return;
        double amount = 0;
        for (double part : weaker.values())
            amount += part;
        weaker.clear();
        add(strength, amount);
    }

    public void addAll(Held other) {
        other.parts.forEach(this::add);
    }

    public void clear() {
        parts.clear();
    }

    public Held times(double factor) {
        Held some = new Held();
        parts.forEach((strength, amount) -> some.add(strength, amount * factor));
        return some;
    }

    private List<Part> parts() {
        List<Part> list = new ArrayList<>();
        parts.forEach((strength, amount) -> list.add(new Part(strength, amount)));
        return List.copyOf(list);
    }

    /** From what was saved. What was saved before pressure remembered its source is taken to be this strong. */
    private void read(double total, Optional<List<Part>> from, int before) {
        parts.clear();
        from.ifPresentOrElse(list -> list.forEach(part -> add(part.strength, part.amount)), () -> add(before, total));
    }

    public void write(ValueOutput view, String key) {
        view.putDouble(key, total());
        view.store(key + FROM, PARTS, parts());
    }

    public void read(ValueInput view, String key, int before) {
        read(view.getDoubleOr(key, 0), view.read(key + FROM, PARTS), before);
    }

    public static void discard(ValueOutput view, String key) {
        view.discard(key);
        view.discard(key + FROM);
    }

    void write(CompoundTag saved, String key) {
        saved.putDouble(key, total());
        saved.store(key + FROM, PARTS, parts());
    }

    void read(CompoundTag saved, String key) {
        read(saved.getDoubleOr(key, 0), saved.read(key + FROM, PARTS), BOTTOM);
    }

    /** Onto an item, with the total as the component that its tooltip shows. */
    public void write(DataComponentMap.Builder components, DataComponentType<Float> total) {
        if (parts.isEmpty())
            return;
        components.set(total, (float) total());
        components.set(ElsewhereDataComponents.PRESSURE_FROM, parts());
    }

    public void read(DataComponentGetter components, DataComponentType<Float> total, int before) {
        read(components.getOrDefault(total, 0F), Optional.ofNullable(components.get(ElsewhereDataComponents.PRESSURE_FROM)), before);
    }
}
