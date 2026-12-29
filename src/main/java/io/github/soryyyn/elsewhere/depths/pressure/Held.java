package io.github.soryyyn.elsewhere.depths.pressure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.netty.buffer.ByteBuf;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What a holder holds: vacuum of one strength, 1 just under the islands to 10 from the bottom of the void, and so much of it. As with a
 * battery, using it up lowers only the amount. Vacuum of another strength goes in only once it is empty.
 */
public final class Held {
    /** So much of that strength, as an item keeps it. */
    public record Stored(int strength, double amount) {
        public static final Codec<Stored> CODEC = RecordCodecBuilder.create(stored -> stored.group(
            Codec.intRange(1, BOTTOM).fieldOf("strength").forGetter(Stored::strength),
            Codec.DOUBLE.fieldOf("amount").forGetter(Stored::amount)).apply(stored, Stored::new));
        public static final StreamCodec<ByteBuf, Stored> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Stored::strength, ByteBufCodecs.DOUBLE, Stored::amount, Stored::new);
    }

    /** How worlds from before 0.27 saved it: some of each strength, in tenths, that added up to the pull. */
    public record Part(int strength, double amount) {
        public static final Codec<Part> CODEC = RecordCodecBuilder.create(part -> part.group(
            Codec.intRange(1, BOTTOM * PART_STEPS).fieldOf("strength").forGetter(Part::strength),
            Codec.DOUBLE.fieldOf("amount").forGetter(Part::amount)).apply(part, Part::new));
        public static final StreamCodec<ByteBuf, Part> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Part::strength, ByteBufCodecs.DOUBLE, Part::amount, Part::new);
    }

    /** The strength of what the bottom of the void gives. Nothing is stronger. */
    public static final int BOTTOM = 10;
    private static final int PART_STEPS = 10;
    private static final Codec<List<Part>> PARTS = Part.CODEC.listOf();
    private static final String STRENGTH = "Strength", AMOUNT = "Amount", FROM = "From";
    /** What adding and taking tick by tick leaves over. */
    private static final double DREGS = 1E-6;
    private int strength;
    /** A float is too coarse for a big tank: what a slow pump moves a tick would be rounded away beside the thousands it holds. */
    private double amount;

    /** From 1 to 10, 0 when it is empty. */
    public int strength() {
        return strength;
    }

    public double amount() {
        return amount;
    }

    public boolean isEmpty() {
        return amount == 0;
    }

    /** Whether vacuum of that strength can go in with what is there. */
    public boolean accepts(int strength) {
        return isEmpty() || this.strength == strength;
    }

    public void add(int strength, double amount) {
        if (amount > 0 && accepts(strength))
            set(strength, this.amount + amount);
    }

    public void take(double amount) {
        set(strength, this.amount - amount);
    }

    private void set(int strength, double amount) {
        this.amount = amount > DREGS ? amount : 0;
        this.strength = this.amount == 0 ? 0 : strength;
    }

    /** The void pulls on it at least so hard: what is weaker shrinks as it gets stronger, so nothing is gained. */
    void deepen(int strength) {
        if (!isEmpty() && this.strength < strength)
            set(strength, amount * this.strength / strength);
    }

    public void addAll(Held other) {
        add(other.strength, other.amount);
    }

    public void clear() {
        set(0, 0);
    }

    public Held times(double factor) {
        Held some = new Held();
        some.add(strength, amount * factor);
        return some;
    }

    /** From what an older world saved. What it saved without its parts is taken to be of that strength. */
    private void convert(double total, Optional<List<Part>> parts, int before, float capacity) {
        int largest = parts.flatMap(list -> list.stream().max(Comparator.comparingDouble(Part::amount)))
            .map(part -> Math.max(1, Math.round(part.strength / (float) PART_STEPS))).orElse(before);
        clear();
        add(largest, Math.min(capacity, total * BOTTOM / largest));
    }

    public void write(ValueOutput view, String key) {
        view.putInt(key + STRENGTH, strength);
        view.putDouble(key + AMOUNT, amount);
    }

    /**
     * @param before   the strength of what was saved before it was known
     * @param capacity the most its holder can hold
     */
    public void read(ValueInput view, String key, int before, float capacity) {
        Optional<Integer> saved = view.getInt(key + STRENGTH);
        if (saved.isPresent())
            set(saved.get(), view.getDoubleOr(key + AMOUNT, 0));
        else
            convert(view.getDoubleOr(key, 0), view.read(key + FROM, PARTS), before, capacity);
    }

    public static void discard(ValueOutput view, String key) {
        view.discard(key + STRENGTH);
        view.discard(key + AMOUNT);
    }

    public void write(CompoundTag saved, String key) {
        saved.putInt(key + STRENGTH, strength);
        saved.putDouble(key + AMOUNT, amount);
        saved.remove(key);
        saved.remove(key + FROM);
    }

    public void read(CompoundTag saved, String key, float capacity) {
        Optional<Integer> now = saved.getInt(key + STRENGTH);
        if (now.isPresent())
            set(now.get(), saved.getDoubleOr(key + AMOUNT, 0));
        else
            convert(saved.getDoubleOr(key, 0), saved.read(key + FROM, PARTS), BOTTOM, capacity);
    }

    /** Onto an item. */
    public void write(DataComponentMap.Builder components) {
        if (!isEmpty())
            components.set(ElsewhereDataComponents.STORED_VACUUM, new Stored(strength, amount));
    }

    /**
     * From an item.
     *
     * @param total how one from before 0.27 kept how much it held
     */
    public void read(DataComponentGetter components, DataComponentType<Float> total, int before, float capacity) {
        Stored stored = components.get(ElsewhereDataComponents.STORED_VACUUM);
        // all are read each time: what isn't stays on the block, and an emptied one would never stack again
        float old = components.getOrDefault(total, 0F);
        Optional<List<Part>> parts = Optional.ofNullable(components.get(ElsewhereDataComponents.PRESSURE_FROM));
        if (stored != null)
            set(stored.strength, stored.amount);
        else
            convert(old, parts, before, capacity);
    }
}
