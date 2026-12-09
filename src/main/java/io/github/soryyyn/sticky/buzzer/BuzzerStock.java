package io.github.soryyyn.sticky.buzzer;

import com.zurrtum.create.content.logistics.BigItemStack;
import io.github.soryyyn.sticky.ticker.HiveEta;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What a Buzzer's hives have in stock together, and which hives an order comes from: the same on the server (which
 * sends the order) and in the screen (which shows the stock and how long the order takes).
 * <p>
 * The stock is one: you order items, not hives. Two hives on one network count its stock once. An order is taken from
 * the hives that can fly to the player, nearest first: hives in the player's world by distance, then the others as
 * they were linked; if one has too little, the next adds the rest.
 */
public final class BuzzerStock {
    private BuzzerStock() {
    }

    /**
     * An item in stock: {@code total} of it over all the hives' networks, {@code orderable} of those at hives whose
     * bees can fly to the player; {@code blocked} is a hive that has it but can't, for the reason why.
     */
    public record Entry(ItemStack stack, int total, int orderable, BuzzerNetwork.@Nullable Hive blocked) {
        public boolean greyed() {
            return orderable <= 0;
        }
    }

    /** Whether the hive's bees can bring the player an order: it has a network and can make the trip. */
    public static boolean reaches(BuzzerNetwork.Hive hive) {
        // without honey it waits for some: it still takes the order
        return hive.network() >= 0
            && (hive.problem() == HiveEta.Problem.NONE || hive.problem() == HiveEta.Problem.NO_HONEY);
    }

    /** The hives in the order an order is taken from them: in the player's world nearest first, then the rest. */
    public static List<BuzzerNetwork.Hive> preferred(List<BuzzerNetwork.Hive> hives) {
        List<BuzzerNetwork.Hive> sorted = new ArrayList<>(hives);
        sorted.sort(Comparator.comparingInt((BuzzerNetwork.Hive hive) -> hive.distance() < 0 ? 1 : 0)
            .thenComparingInt(hive -> Math.max(0, hive.distance())));
        return sorted;
    }

    /** The stock of all the networks together, most first. */
    public static List<Entry> combined(BuzzerNetwork.State state) {
        int networks = state.stocks().size();
        boolean[] reachable = new boolean[networks];
        BuzzerNetwork.Hive[] blocker = new BuzzerNetwork.Hive[networks];
        for (BuzzerNetwork.Hive hive : preferred(state.hives())) {
            if (hive.network() < 0 || hive.network() >= networks)
                continue;
            if (reaches(hive))
                reachable[hive.network()] = true;
            else if (blocker[hive.network()] == null)
                blocker[hive.network()] = hive;
        }
        // by the item and its components, to add up what several networks have of it
        Map<Integer, List<int[]>> byHash = new HashMap<>();
        List<ItemStack> stacks = new ArrayList<>();
        List<int[]> counts = new ArrayList<>();
        List<BuzzerNetwork.Hive> blocked = new ArrayList<>();
        for (int n = 0; n < networks; n++)
            for (BigItemStack have : state.stocks().get(n)) {
                int index = indexOf(byHash, stacks, have.stack);
                if (index < 0) {
                    index = stacks.size();
                    stacks.add(have.stack);
                    counts.add(new int[2]);
                    blocked.add(null);
                    byHash.computeIfAbsent(ItemStack.hashItemAndComponents(have.stack), k -> new ArrayList<>())
                        .add(new int[] {index});
                }
                counts.get(index)[0] += have.count;
                if (reachable[n])
                    counts.get(index)[1] += have.count;
                else if (blocked.get(index) == null)
                    blocked.set(index, blocker[n]);
            }
        List<Entry> out = new ArrayList<>(stacks.size());
        for (int i = 0; i < stacks.size(); i++)
            out.add(new Entry(stacks.get(i), counts.get(i)[0], counts.get(i)[1],
                counts.get(i)[1] < counts.get(i)[0] ? blocked.get(i) : null));
        // what can be ordered first, then by how much there is
        out.sort(Comparator.comparing(Entry::greyed).thenComparing(Comparator.comparingInt(Entry::total).reversed()));
        return out;
    }

    private static int indexOf(Map<Integer, List<int[]>> byHash, List<ItemStack> stacks, ItemStack stack) {
        for (int[] index : byHash.getOrDefault(ItemStack.hashItemAndComponents(stack), List.of()))
            if (ItemStack.isSameItemSameComponents(stacks.get(index[0]), stack))
                return index[0];
        return -1;
    }

    /**
     * Shares {@code wanted} out over the networks of the hives that can reach the player, nearest hive first: what to
     * order from each network (by its index in the state's stocks). What none has is left out.
     */
    public static Map<Integer, List<BigItemStack>> split(BuzzerNetwork.State state, List<BigItemStack> wanted) {
        Map<Integer, List<BigItemStack>> parts = new LinkedHashMap<>();
        Map<Integer, Map<BigItemStack, Integer>> taken = new HashMap<>();
        List<BuzzerNetwork.Hive> hives = preferred(state.hives());
        for (BigItemStack want : wanted) {
            if (want.stack.isEmpty() || want.count <= 0)
                continue;
            int remaining = want.count;
            for (BuzzerNetwork.Hive hive : hives) {
                if (remaining <= 0)
                    break;
                int n = hive.network();
                if (!reaches(hive) || n >= state.stocks().size())
                    continue;
                BigItemStack have = find(state.stocks().get(n), want.stack);
                if (have == null)
                    continue;
                Map<BigItemStack, Integer> used = taken.computeIfAbsent(n, k -> new HashMap<>());
                int take = Math.min(remaining, have.count - used.getOrDefault(have, 0));
                if (take <= 0)
                    continue;
                used.merge(have, take, Integer::sum);
                parts.computeIfAbsent(n, k -> new ArrayList<>()).add(new BigItemStack(have.stack.copyWithCount(1), take));
                remaining -= take;
            }
        }
        return parts;
    }

    /**
     * How long, in seconds, until all of {@code parts} (from {@link #split}) are brought: the slowest network's
     * nearest hive that can reach the player. Without parts: the quickest hive that can.
     */
    public static int seconds(BuzzerNetwork.State state, Map<Integer, List<BigItemStack>> parts) {
        int slowest = 0, quickest = Integer.MAX_VALUE;
        for (BuzzerNetwork.Hive hive : preferred(state.hives())) {
            if (!reaches(hive))
                continue;
            quickest = Math.min(quickest, hive.seconds());
            if (parts.containsKey(hive.network()))
                slowest = Math.max(slowest, hive.seconds());
        }
        if (parts.isEmpty())
            return quickest == Integer.MAX_VALUE ? 0 : quickest;
        return slowest;
    }

    /** Whether any linked hive can bring the player an order. */
    public static boolean anyReaches(BuzzerNetwork.State state) {
        return state.hives().stream().anyMatch(BuzzerStock::reaches);
    }

    private static @Nullable BigItemStack find(List<BigItemStack> stock, ItemStack stack) {
        for (BigItemStack have : stock)
            if (ItemStack.isSameItemSameComponents(have.stack, stack))
                return have;
        return null;
    }
}
