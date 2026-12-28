package io.github.soryyyn.elsewhere.depths.pressure;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * What holds vacuum: a Void Lung, a Vacuum Tank, a Vacuum Canister or a rack of them, the condenser, the Crystallization Chamber, a
 * Destabilizer. Like a battery it has a strength, 1 to 10, which stays as long as anything is in it, and an amount, which goes down as
 * it is used. Pumps move it from holder to holder through vacuum lines, and vacuum of another strength goes in only once a holder is
 * empty; engines and machines use it up.
 */
public interface PressureHolder {
    /** How much a holder of size 1, a Void Lung, holds. */
    int PER_SIZE = 10;
    /** Steps of a dial, as many as it has marks. */
    int DIAL = 10;
    /** What a machine {@link #needs} that takes nothing now. */
    int NONE = -1;

    /** What it holds. */
    Held held();

    /** How big it is: a Void Lung is 1. */
    float size();

    void setChanged();

    /** From 1 to 10, 0 when it is empty. */
    default int strength() {
        return vessel().held().strength();
    }

    /** How much it holds now. */
    default float amount() {
        return (float) vessel().held().amount();
    }

    /** The most it can hold, the same at any strength. */
    default float capacity() {
        return size() * PER_SIZE;
    }

    /** How full it is, from 0 to 1. */
    default float full() {
        float capacity = vessel().capacity();
        return capacity > 0 ? Mth.clamp(amount() / capacity, 0, 1) : 0;
    }

    /** The strengths of what it holds: only racks and regulators can have more than one. */
    default List<Integer> strengths() {
        int strength = strength();
        return strength == 0 ? List.of() : List.of(strength);
    }

    /** The only strength it takes, 0 for any, {@link #NONE} for none now. */
    default int needs() {
        return 0;
    }

    /** Whether it would take any strength now. */
    default boolean takesAny() {
        return takes() && needs() == 0 && strength() == 0;
    }

    /** Told of each strength that something has for it, whether it takes that or not. 0 comes from a regulator that is shut. */
    default void brought(int strength) {
    }

    /** Puts up to so much of that strength in, and says how much it took. Nothing changes when simulating. */
    default float fill(int strength, float most, boolean simulate) {
        PressureHolder vessel = vessel();
        vessel.brought(strength);
        Held held = vessel.held();
        if (strength == 0 || !takes() || vessel.needs() != 0 && vessel.needs() != strength || !held.accepts(strength))
            return 0;
        float taken = Mth.clamp((float) (vessel.capacity() - held.amount()), 0, most);
        if (!simulate && taken > 0) {
            held.add(strength, taken);
            vessel.setChanged();
        }
        return taken;
    }

    /** Takes up to so much of that strength out, and says how much it gave. Nothing changes when simulating: then it says how much is there. */
    default float drain(int strength, float most, boolean simulate) {
        PressureHolder vessel = vessel();
        float given = gives() && strength != 0 && vessel.strength() == strength ? Math.min(most, vessel.amount()) : 0;
        if (!simulate && given > 0) {
            vessel.held().take(given);
            vessel.setChanged();
        }
        return given;
    }

    /** Takes up to so much of its {@link #strength} out, and says how much it gave. */
    default float drain(float most) {
        return drain(vessel().held().strength(), most, false);
    }

    /** Whether anything can ever put vacuum in: not into a condenser. */
    default boolean takes() {
        return true;
    }

    /** Whether pumps and engines can ever take vacuum out: not out of a Crystallization Chamber. */
    default boolean gives() {
        return true;
    }

    /** Whether lines, pumps and engines join this block on that side. Asked of the block itself, not of its vessel. */
    default boolean opensAt(Direction side) {
        return true;
    }

    /** What really holds it: the whole tank for a block of a Vacuum Tank, else itself. */
    default PressureHolder vessel() {
        return this;
    }

    /** The strongest that can be taken out of them, 0 if nothing can. */
    static int strongest(List<PressureHolder> holders) {
        return holders.stream().filter(PressureHolder::gives).flatMap(holder -> holder.strengths().stream()).max(Integer::compare).orElse(0);
    }

    /** So full as goggles show it: 0 only when it is empty. */
    static int percent(float full) {
        return full > 0 ? Math.max(1, Math.round(full * 100)) : 0;
    }

    /** Where the needle of a dial stands when a holder is so full. */
    static int dial(float full) {
        return Mth.clamp(Math.round(full * DIAL), 0, DIAL);
    }

    /** The vessel of the holder at that place, so every block of a tank is the same holder. None where nothing is loaded. */
    static @Nullable PressureHolder at(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof PressureHolder holder ? holder.vessel() : null;
    }

    /** The same, but only a holder that lines, pumps and engines join on that side of it. */
    static @Nullable PressureHolder at(Level level, BlockPos pos, Direction side) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof PressureHolder holder && holder.opensAt(side) ? holder.vessel() : null;
    }
}
