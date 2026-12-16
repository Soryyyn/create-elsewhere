package io.github.soryyyn.elsewhere.gullet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import net.minecraft.core.GlobalPos;
import org.jspecify.annotations.Nullable;

/** How a Gloam Gullet shares out what it sends when several Gullets can receive it. */
public enum GulletSplit {
    ROUND_ROBIN, RANDOM, NEAREST;

    /**
     * {@code receivers} in the order to try them for the next stack sent from {@code from}, {@code last} being the one
     * that got the stack before.
     */
    public List<GlobalPos> order(List<GlobalPos> receivers, GlobalPos from, @Nullable GlobalPos last, Random random) {
        List<GlobalPos> order = new ArrayList<>(receivers);
        switch (this) {
            case ROUND_ROBIN -> {
                order.sort(Comparator.comparing((GlobalPos pos) -> pos.dimension().identifier().toString())
                    .thenComparing(GlobalPos::pos));
                Collections.rotate(order, -(order.indexOf(last) + 1));
            }
            case RANDOM -> Collections.shuffle(order, random);
            case NEAREST -> order.sort(Comparator
                .comparing((GlobalPos pos) -> !pos.dimension().equals(from.dimension()))
                .thenComparingDouble(pos -> pos.pos().distSqr(from.pos())));
        }
        return order;
    }
}
