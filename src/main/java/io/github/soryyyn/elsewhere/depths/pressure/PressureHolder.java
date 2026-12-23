package io.github.soryyyn.elsewhere.depths.pressure;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * A block entity that holds negative pressure: a Void Lung, a vacuum receiver, the condenser, the
 * Crystallization Chamber, a Decompressor. Players see it in atm, how hard it pulls: 0 is the air around it, -10 the bottom of the void. What it holds
 * is its atm times its size, so a lung (size 1) at -10 atm holds 10 and a receiver (size 8) at -10 holds 80. Pumps move
 * it from holder to holder through vacuum lines; engines and crystallization chambers use it up.
 */
public interface PressureHolder {
    /** How much it holds now: its atm times its size. */
    float pressure();

    /** How big it is: a Void Lung is 1. */
    float size();

    /** The most it can hold: its size at the bottom of the void. */
    default float capacity() {
        return size() * Pressure.DEEPEST;
    }

    /** Puts up to so much in, and says how much it took. Nothing changes when simulating. */
    float fill(float most, boolean simulate);

    /** Takes up to so much out, and says how much it gave. Nothing changes when simulating. */
    float drain(float most, boolean simulate);

    /** Whether pumps can ever put pressure in: not into a condenser. */
    default boolean takes() {
        return true;
    }

    /** Whether pumps and engines can ever take pressure out: not out of a Crystallization Chamber. */
    default boolean gives() {
        return true;
    }

    /** What really holds it: the whole tank for a block of a receiver tank, else itself. */
    default PressureHolder vessel() {
        return this;
    }

    /** How hard it pulls, in atm. */
    default float atm() {
        return atm(pressure(), size());
    }

    static float atm(float pressure, float size) {
        return size > 0 ? -pressure / size : 0;
    }

    /** Whether it pulls as hard as so many atm, as goggles show it: what adds up tick by tick ends a hair short. */
    default boolean reaches(float atm) {
        return -atm() >= atm - 0.05F;
    }

    /** An atm as goggles show it, with one decimal. */
    static String shown(float atm) {
        return String.format(Locale.ROOT, "%.1f", atm > -0.05F ? 0F : atm);
    }

    /** Where a gauge's needle stands for an atm: 0 to 10, a step for each whole atm. */
    static int needle(float atm) {
        return Mth.clamp(Math.round(-atm), 0, (int) Pressure.DEEPEST);
    }

    /** The vessel of the holder at that place, so every block of a tank is the same holder. None where nothing is loaded. */
    static @Nullable PressureHolder at(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof PressureHolder holder ? holder.vessel() : null;
    }
}
