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
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every hive controller in every dimension with its address, so bees find hives that aren't loaded. Hives keep their
 * own entry up to date while loaded and take it out when they're broken or merged into another hive.
 */
public class HiveDirectory extends SavedData {
    /**
     * What is known of a hive, kept while it is unloaded too: where it is, its address, the logistics network of the
     * packager next to it, and its bees at home (by {@link BeeVariant} ordinal) and honey when it last ticked.
     */
    public record Entry(GlobalPos pos, String address, boolean accepts, Optional<UUID> network, List<Integer> bees,
                        int honeyMb, int capacityMb, Vec3 launchPoint, int waiting, List<GlobalPos> links) {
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
            GlobalPos.CODEC.listOf().optionalFieldOf("links", List.of()).forGetter(Entry::links)
        ).apply(i, Entry::new));

        public int bees(BeeVariant variant) {
            return variant.ordinal() < bees.size() ? bees.get(variant.ordinal()) : 0;
        }

        static Entry of(MechanicalHiveBlockEntity hive, @Nullable Entry before) {
            List<Integer> bees = new ArrayList<>();
            for (BeeVariant variant : BeeVariant.values())
                bees.add(hive.bees(variant));
            return new Entry(hive.globalPos(), hive.ownAddress(), hive.acceptsPackages(),
                Optional.ofNullable(hive.network()), List.copyOf(bees), hive.honey().millibuckets(),
                hive.honey().capacityMillibuckets(), hive.launchPoint(), hive.packagesWaiting(),
                links(hive, before));
        }

        /**
         * Where the blocks on the hive's network are (stock links, tickers): the ones loaded now, and the ones seen
         * before that are unloaded now, so the Hive Link can load them.
         */
        private static List<GlobalPos> links(MechanicalHiveBlockEntity hive, @Nullable Entry before) {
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

    private static final Codec<HiveDirectory> CODEC =
        Entry.CODEC.listOf().xmap(HiveDirectory::new, directory -> List.copyOf(directory.entries.values()));
    private static final SavedDataType<HiveDirectory> TYPE =
        new SavedDataType<>(CreateSticky.asResource("hives"), HiveDirectory::new, CODEC, null);

    private static final int MAX_LINKS = 64;

    private final Map<GlobalPos, Entry> entries = new LinkedHashMap<>();

    public HiveDirectory() {
    }

    private HiveDirectory(List<Entry> entries) {
        entries.forEach(entry -> this.entries.put(entry.pos(), entry));
    }

    public static HiveDirectory get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    /** Records the hive (a controller) as it is now. */
    public void update(MechanicalHiveBlockEntity hive) {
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
