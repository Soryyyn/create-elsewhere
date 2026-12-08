package io.github.soryyyn.sticky.hive;

import org.jspecify.annotations.Nullable;
import net.minecraft.server.level.ServerLevel;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.sticky.CreateSticky;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import io.github.soryyyn.sticky.bee.BeeVariant;
import java.util.UUID;
import io.github.soryyyn.sticky.flight.Caves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every hive controller in every dimension with its address, so bees find hives that aren't loaded. Hives keep their
 * own entry up to date while loaded and take it out when they're broken or merged into another hive. Hives carried
 * away (with Carry On) leave a {@link Moved} note behind.
 */
public class HiveDirectory extends SavedData {
    /**
     * What is known of a hive, kept while it is unloaded too: where it is, its address, the logistics network of the
     * packager next to it, and its bees at home (by {@link BeeVariant} ordinal) and honey when it last ticked, and
     * whether it is in a cave ({@link Caves}).
     */
    public record Entry(GlobalPos pos, String address, boolean accepts, Optional<UUID> network, List<Integer> bees,
                        int honeyMb, int capacityMb, Vec3 launchPoint, int waiting, List<GlobalPos> links,
                        boolean royal, boolean cave) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
            Codec.STRING.fieldOf("address").forGetter(Entry::address),
            Codec.BOOL.fieldOf("accepts").forGetter(Entry::accepts),
            UUIDUtil.CODEC.optionalFieldOf("network").forGetter(Entry::network),
            Codec.INT.listOf().optionalFieldOf("bees", List.of()).forGetter(Entry::bees),
            Codec.INT.optionalFieldOf("honey", 0).forGetter(Entry::honeyMb),
            Codec.INT.optionalFieldOf("capacity", 0).forGetter(Entry::capacityMb),
            Vec3.CODEC.optionalFieldOf("launch", Vec3.ZERO).forGetter(Entry::launchPoint),
            Codec.INT.optionalFieldOf("waiting", 0).forGetter(Entry::waiting),
            GlobalPos.CODEC.listOf().optionalFieldOf("links", List.of()).forGetter(Entry::links),
            Codec.BOOL.optionalFieldOf("royal", false).forGetter(Entry::royal),
            Codec.BOOL.optionalFieldOf("cave", false).forGetter(Entry::cave)
        ).apply(i, Entry::new));

        public int bees(BeeVariant variant) {
            return variant.ordinal() < bees.size() ? bees.get(variant.ordinal()) : 0;
        }

        static Entry of(ApiaryBlockEntity hive, @Nullable Entry before) {
            List<Integer> bees = new ArrayList<>();
            for (BeeVariant variant : BeeVariant.values())
                bees.add(hive.bees(variant));
            return new Entry(hive.globalPos(), hive.ownAddress(), hive.acceptsPackages(),
                Optional.ofNullable(hive.network()), List.copyOf(bees), hive.honey().millibuckets(),
                hive.honey().capacityMillibuckets(), hive.launchPoint(), hive.packagesWaiting(),
                links(hive, before), hive.honey().royalJelly(),
                hive.getLevel() instanceof ServerLevel level && Caves.isCave(level, BlockPos.containing(hive.launchPoint())));
        }

        /**
         * Where the blocks on the hive's network are (stock links, tickers): the ones loaded now, and the ones seen
         * before that are unloaded now, so the Hive Link can load them.
         */
        private static List<GlobalPos> links(ApiaryBlockEntity hive, @Nullable Entry before) {
            UUID network = hive.network();
            if (network == null)
                return List.of();
            Set<GlobalPos> links = new LinkedHashSet<>();
            for (LogisticallyLinkedBehaviour link : LogisticallyLinkedBehaviour.getAllPresent(network, false))
                if (link.blockEntity.getLevel() != null)
                    links.add(GlobalPos.of(link.blockEntity.getLevel().dimension(), link.getPos()));
            if (before != null && network.equals(before.network().orElse(null)) && hive.getLevel() != null)
                for (GlobalPos pos : before.links()) {
                    ServerLevel level = hive.getLevel().getServer().getLevel(pos.dimension());
                    if (level != null && !level.isLoaded(pos.pos()))
                        links.add(pos);
                }
            return links.stream().limit(MAX_LINKS).toList();
        }
    }

    /**
     * A hive picked up and carried away (by Carry On): {@code to} is where it was put down again, empty while it is
     * still carried. Kept so bees out flying and Hive Links find it at its new place.
     */
    public record Moved(GlobalPos from, Optional<GlobalPos> to, long since) {
        static final Codec<Moved> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("from").forGetter(Moved::from),
            GlobalPos.CODEC.optionalFieldOf("to").forGetter(Moved::to),
            Codec.LONG.fieldOf("since").forGetter(Moved::since)
        ).apply(i, Moved::new));
    }

    private static final Codec<HiveDirectory> CODEC = Codec.withAlternative(
        RecordCodecBuilder.create(i -> i.group(
            Entry.CODEC.listOf().fieldOf("hives").forGetter(d -> List.copyOf(d.entries.values())),
            Moved.CODEC.listOf().optionalFieldOf("moved", List.of()).forGetter(d -> List.copyOf(d.moved.values()))
        ).apply(i, HiveDirectory::new)),
        // saved by 0.3.0 and before: just the hives
        Entry.CODEC.listOf().xmap(entries -> new HiveDirectory(entries, List.of()), d -> List.copyOf(d.entries.values())));
    private static final SavedDataType<HiveDirectory> TYPE =
        new SavedDataType<>(CreateSticky.asResource("hives"), HiveDirectory::new, CODEC, null);

    private static final int MAX_LINKS = 64;
    /** How many moved hives are remembered; the oldest are forgotten first. */
    private static final int MAX_MOVED = 256;
    /** How many moves in a row are followed (a hive carried on and on). */
    private static final int MAX_HOPS = 16;

    private final Map<GlobalPos, Entry> entries = new LinkedHashMap<>();
    private final Map<GlobalPos, Moved> moved = new LinkedHashMap<>();

    public HiveDirectory() {
    }

    private HiveDirectory(List<Entry> entries, List<Moved> moved) {
        entries.forEach(entry -> this.entries.put(entry.pos(), entry));
        moved.forEach(m -> this.moved.put(m.from(), m));
    }

    public static HiveDirectory get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    /** Records the hive (a controller) as it is now. */
    public void update(ApiaryBlockEntity hive) {
        Entry entry = Entry.of(hive, entries.get(hive.globalPos()));
        if (!entry.equals(entries.put(entry.pos(), entry)))
            setDirty();
    }

    public void remove(GlobalPos pos) {
        if (entries.remove(pos) != null)
            setDirty();
    }

    public Optional<Entry> get(GlobalPos pos) {
        return Optional.ofNullable(entries.get(pos));
    }

    /** Whether a hive within a few blocks of {@code pos} was in a cave when it last ticked. */
    public boolean caveNear(ResourceKey<Level> dimension, Vec3 pos) {
        for (Entry entry : entries.values())
            if (entry.cave() && entry.pos().dimension().equals(dimension)
                && (entry.launchPoint().distanceToSqr(pos) < 16 || Vec3.atCenterOf(entry.pos().pos()).distanceToSqr(pos) < 16))
                return true;
        return false;
    }

    /** The hive at {@code from} was picked up and is carried: out of the directory until it's put down. */
    public void carried(GlobalPos from, long now) {
        entries.remove(from);
        remember(new Moved(from, Optional.empty(), now));
    }

    /** The hive carried from {@code from} was put down at {@code to}. */
    public void moved(GlobalPos from, GlobalPos to, long now) {
        moved.remove(to);
        if (from.equals(to)) {
            moved.remove(from);
            setDirty();
            return;
        }
        // hives moved to `from` before (a hive carried twice) now lead straight to `to`
        moved.replaceAll((key, m) -> m.to().filter(from::equals).isPresent() ? new Moved(key, Optional.of(to), m.since()) : m);
        remember(new Moved(from, Optional.of(to), now));
    }

    private void remember(Moved m) {
        moved.remove(m.from());
        moved.put(m.from(), m);
        while (moved.size() > MAX_MOVED)
            moved.remove(moved.keySet().iterator().next());
        setDirty();
    }

    /** Where the hive last seen at {@code pos} is now: {@code pos} if it wasn't moved. */
    public GlobalPos current(GlobalPos pos) {
        GlobalPos at = pos;
        for (int hop = 0; hop < MAX_HOPS; hop++) {
            Moved m = moved.get(at);
            if (m == null || m.to().isEmpty() || entries.containsKey(at))
                return at;
            at = m.to().get();
        }
        return at;
    }

    /** When the hive last seen at {@code pos} was picked up, if it is carried right now. */
    public Optional<Long> carriedSince(GlobalPos pos) {
        GlobalPos at = current(pos);
        Moved m = moved.get(at);
        return m != null && m.to().isEmpty() && !entries.containsKey(at) ? Optional.of(m.since()) : Optional.empty();
    }

    /**
     * The hive a package addressed to {@code boxAddress} goes to from {@code from}: one taking packages whose address
     * matches, preferring the nearest in the same dimension.
     */
    public Optional<GlobalPos> find(String boxAddress, GlobalPos from) {
        return find(boxAddress, from, hive -> true);
    }

    /** Like {@link #find(String, GlobalPos)}, preferring hives that are {@code reachable}. */
    public Optional<GlobalPos> find(String boxAddress, GlobalPos from, Predicate<GlobalPos> reachable) {
        if (boxAddress == null || boxAddress.isBlank())
            return Optional.empty();
        List<GlobalPos> matches = new ArrayList<>();
        for (Entry entry : entries.values())
            if (entry.accepts() && !entry.pos().equals(from) && !entry.address().isBlank()
                && PackageItem.matchAddress(boxAddress, entry.address()))
                matches.add(entry.pos());
        return matches.stream().min(Comparator
            .comparing((GlobalPos pos) -> !reachable.test(pos))
            .thenComparing((GlobalPos pos) -> !pos.dimension().equals(from.dimension()))
            .thenComparingDouble(pos -> pos.pos().distSqr(from.pos())));
    }
}
