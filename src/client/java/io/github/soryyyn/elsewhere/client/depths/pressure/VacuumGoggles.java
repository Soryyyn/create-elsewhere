package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.catnip.lang.LangBuilder;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** The lines that goggles show of anything with vacuum: how strong it is, how much is left of it, and what is wrong with it. */
public final class VacuumGoggles {
    private VacuumGoggles() {
    }

    public static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    /** What stores vacuum: how strong it is, and how much is left. */
    public static void stored(List<Component> tooltip, List<Integer> strengths, float full) {
        strength(tooltip, strengths);
        int left = PressureHolder.percent(full);
        if (strengths.size() == 1 && left > 0)
            lang().translate("goggles.vacuum.left", left).forGoggles(tooltip, 1);
    }

    public static void stored(List<Component> tooltip, PressureHolder holder) {
        stored(tooltip, holder.strengths(), holder.full());
    }

    /** Only how strong it is: none is 0. */
    public static void strength(List<Component> tooltip, int strength) {
        strength(tooltip, strength == 0 ? List.of() : List.of(strength));
    }

    private static void strength(List<Component> tooltip, List<Integer> strengths) {
        if (strengths.isEmpty())
            lang().translate("goggles.vacuum.none").forGoggles(tooltip, 1);
        else
            lang().translate("goggles.vacuum.strength", strengths.stream().map(String::valueOf).collect(Collectors.joining(", "))).forGoggles(tooltip, 1);
    }

    /** What a machine holds: how much of it only while that is too little to run. */
    public static void held(List<Component> tooltip, PressureHolder machine, boolean runs) {
        if (runs)
            strength(tooltip, machine.strength());
        else if (machine.strength() != 0)
            stored(tooltip, machine);
    }

    /**
     * Why a machine that takes only vacuum of one strength gets none.
     *
     * @param wrong the strength of what comes instead, 0 if nothing does
     */
    public static void needs(List<Component> tooltip, PressureHolder machine, int wrong) {
        if (machine.strength() == 0)
            missing(tooltip, "goggles.vacuum.needs", machine.needs());
        if (wrong != 0)
            missing(tooltip, wrong < machine.needs() ? "goggles.vacuum.weak" : "goggles.vacuum.strong");
    }

    public static void missing(List<Component> tooltip, String what, Object... with) {
        lang().translate(what, with).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
    }
}
