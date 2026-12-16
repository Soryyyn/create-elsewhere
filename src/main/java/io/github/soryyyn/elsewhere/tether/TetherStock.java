package io.github.soryyyn.elsewhere.tether;

import com.zurrtum.create.content.logistics.BigItemStack;
import io.github.soryyyn.elsewhere.ticker.GulletReach;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What is in stock behind the Gullets on an Tether's frequency, all together, and which networks an order comes from: the
 * same on the server, which sends the order, and in the screen, which shows the stock.
 */
public final class TetherStock {
    private TetherStock() {
    }

    /**
     * An item in stock: {@code total} of it over all networks, {@code orderable} of those behind Gullets that can send;
     * {@code blocked} is a Gullet that has it but can't, for the reason why.
     */
    public record Entry(ItemStack stack, int total, int orderable, TetherNetwork.@Nullable Gullet blocked) {
        public boolean greyed() {
            return orderable <= 0;
        }
    }

    public static boolean canOrder(TetherNetwork.Gullet gullet) {
        return !gullet.networks().isEmpty() && gullet.problem() == GulletReach.Problem.NONE;
    }

    public static boolean canOrder(TetherNetwork.State state) {
        return state.gullets().stream().anyMatch(TetherStock::canOrder);
    }

    private static boolean canOrder(TetherNetwork.State state, int network) {
        return state.gullets().stream().anyMatch(gullet -> canOrder(gullet) && gullet.networks().contains(network));
    }

    /** The stock of all the networks together: what can be ordered first, most first. */
    public static List<Entry> combined(TetherNetwork.State state) {
        Map<Integer, List<Integer>> byHash = new HashMap<>();
        List<Entry> found = new ArrayList<>();
        for (int n = 0; n < state.stocks().size(); n++) {
            int network = n;
            boolean orderable = canOrder(state, network);
            TetherNetwork.Gullet blocked = orderable ? null : state.gullets().stream()
                .filter(gullet -> gullet.networks().contains(network)).findFirst().orElse(null);
            for (BigItemStack have : state.stocks().get(network)) {
                List<Integer> same = byHash.computeIfAbsent(ItemStack.hashItemAndComponents(have.stack),
                    hash -> new ArrayList<>());
                Entry entry = new Entry(have.stack, have.count, orderable ? have.count : 0, blocked);
                int index = same.stream().filter(i -> ItemStack.isSameItemSameComponents(found.get(i).stack(), have.stack))
                    .findFirst().orElse(-1);
                if (index < 0) {
                    same.add(found.size());
                    found.add(entry);
                } else
                    found.set(index, add(found.get(index), entry));
            }
        }
        found.sort(Comparator.comparing(Entry::greyed).thenComparing(Comparator.comparingInt(Entry::total).reversed()));
        return found;
    }

    private static Entry add(Entry one, Entry other) {
        return new Entry(one.stack(), sum(one.total(), other.total()),
            sum(one.orderable(), other.orderable()), one.blocked() == null ? other.blocked() : one.blocked());
    }

    /** A creative crate counts as {@link BigItemStack#INF}, and three of those are more than an int holds. */
    private static int sum(int one, int other) {
        return (int) Math.min(BigItemStack.INF, (long) one + other);
    }

    /**
     * Shares {@code wanted} out over the networks that can be ordered from: what to order from each, by its index in
     * the state's stocks. What none has is left out.
     */
    public static Map<Integer, List<BigItemStack>> split(TetherNetwork.State state, List<BigItemStack> wanted) {
        Map<Integer, List<BigItemStack>> parts = new LinkedHashMap<>();
        for (int network = 0; network < state.stocks().size(); network++) {
            if (!canOrder(state, network))
                continue;
            for (BigItemStack have : state.stocks().get(network)) {
                long still = 0;
                for (BigItemStack want : wanted)
                    if (ItemStack.isSameItemSameComponents(want.stack, have.stack))
                        still += want.count;
                for (List<BigItemStack> part : parts.values())
                    for (BigItemStack taken : part)
                        if (ItemStack.isSameItemSameComponents(taken.stack, have.stack))
                            still -= taken.count;
                if (still > 0)
                    parts.computeIfAbsent(network, n -> new ArrayList<>())
                        .add(new BigItemStack(have.stack.copyWithCount(1), (int) Math.min(still, have.count)));
            }
        }
        return parts;
    }
}
