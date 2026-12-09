package io.github.soryyyn.sticky.heat;

import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A heat network as its pipes and burners see it: how many lit Magma Burners are on it, how many basins and boilers
 * it heats (its load), and how hot it is (its coldest lit burner).
 *
 * @param burners    lit Magma Burners on it, each heating up to {@link #TARGETS_PER_BURNER} targets
 * @param load       basins and boilers sitting on its pipes (and on its burners)
 * @param level      the coldest lit burner's heat: kindled, or seething when every burner is superheated
 */
public record HeatSummary(int burners, int load, HeatLevel level) {
    public static final int TARGETS_PER_BURNER = 4;
    public static final HeatSummary EMPTY = new HeatSummary(0, 0, HeatLevel.NONE);

    public int capacity() {
        return burners * TARGETS_PER_BURNER;
    }

    /** More targets than its burners can heat: the whole network goes cold and its burners pause. */
    public boolean overloaded() {
        return burners > 0 && load > capacity();
    }

    /** Whether its burners burn: lit, something to heat, not overloaded. */
    public boolean working() {
        return burners > 0 && load > 0 && load <= capacity();
    }

    /** The heat its pipes give the basins and boilers on them. */
    public HeatLevel pipeHeat() {
        return working() ? level : HeatLevel.NONE;
    }

    public void write(ValueOutput view) {
        view.putInt("Burners", burners);
        view.putInt("Load", load);
        view.putInt("Level", level.ordinal());
    }

    public static HeatSummary read(ValueInput view) {
        HeatLevel[] levels = HeatLevel.values();
        int level = view.getIntOr("Level", 0);
        return new HeatSummary(view.getIntOr("Burners", 0), view.getIntOr("Load", 0),
            levels[Math.clamp(level, 0, levels.length - 1)]);
    }
}
