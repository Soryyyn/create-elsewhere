package io.github.soryyyn.elsewhere.depths.pressure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * What holds negative pressure: a Void Lung, a Vacuum Tank, a Vacuum Canister or a rack of them, the condenser, the
 * Crystallization Chamber, a Decompressor. Players see it in VU, how hard it pulls: 0 is the air around it, -10 the bottom of the void. What it holds
 * is its VU times its size, so a lung (size 1) at 10 VU holds 10 and a tank (size 8) at 10 holds 80. Pumps move
 * it from holder to holder through vacuum lines, and never make it stronger than its source; engines and crystallization
 * chambers use it up.
 */
public interface PressureHolder {
    /** What it holds, and how strong the sources of it were. */
    Held held();

    /** How much it holds now: its VU times its size. */
    default float pressure() {
        return (float) vessel().held().total();
    }

    /** How big it is: a Void Lung is 1. */
    float size();

    /** The most it can hold: its size at the bottom of the void. */
    default float capacity() {
        return size() * Pressure.DEEPEST;
    }

    void setChanged();

    /**
     * Puts up to so much of that strength in, while it pulls less hard than that, and says how much it took. Nothing changes when
     * simulating.
     */
    default float fill(int strength, float most, boolean simulate) {
        PressureHolder vessel = vessel();
        double room = Held.pull(strength) * vessel.size() - vessel.held().total();
        if (!takes())
            return 0;
        if (room <= 0) {
            vessel.sated();
            return 0;
        }
        float taken = Math.min(most, (float) room);
        if (!simulate) {
            vessel.held().add(strength, taken);
            vessel.setChanged();
        }
        return taken;
    }

    /** Told whenever something would fill it that pulls no harder than it does itself by now. */
    default void sated() {
    }

    /** Takes up to so much of that strength out, and says how much it gave. Nothing changes when simulating. */
    default float drain(int strength, float most, boolean simulate) {
        PressureHolder vessel = vessel();
        float given = gives() ? Math.min(most, (float) vessel.held().of(strength)) : 0;
        if (!simulate && given > 0) {
            vessel.held().take(strength, given);
            vessel.setChanged();
        }
        return given;
    }

    /** Takes up to so much out, the weakest first, and says how much it gave. */
    default float drain(float most) {
        PressureHolder vessel = vessel();
        float given = gives() ? Math.min(most, pressure()) : 0;
        if (given > 0) {
            vessel.held().take(given);
            vessel.setChanged();
        }
        return given;
    }

    /** Whether pumps can ever put pressure in: not into a condenser. */
    default boolean takes() {
        return true;
    }

    /** Whether pumps and engines can ever take pressure out: not out of a Crystallization Chamber. */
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

    /** How hard it pulls, in VU. */
    default float vu() {
        return vu(pressure(), size());
    }

    static float vu(float pressure, float size) {
        return size > 0 ? pressure / size : 0;
    }

    /** Whether it pulls as hard as so many VU, as goggles show it: what adds up tick by tick ends a hair short. */
    default boolean reaches(float vu) {
        return vu() >= vu - 0.05F;
    }

    /** A VU as goggles show it, with one decimal. */
    static String shown(float vu) {
        return String.format(Locale.ROOT, "%.1f", vu);
    }

    /** Where a gauge's needle stands for a VU: 0 to 10, a step for each whole VU. */
    static int needle(float vu) {
        return Mth.clamp(Math.round(vu), 0, (int) Pressure.DEEPEST);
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
