package io.github.soryyyn.sticky.hive;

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
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every hive controller in every dimension with its address, so bees find hives that aren't loaded. Hives keep their
 * own entry up to date while loaded and take it out when they're broken or merged into another hive.
 */
public class HiveDirectory extends SavedData {
    public record Entry(GlobalPos pos, String address, boolean accepts) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
            Codec.STRING.fieldOf("address").forGetter(Entry::address),
            Codec.BOOL.fieldOf("accepts").forGetter(Entry::accepts)
        ).apply(i, Entry::new));
    }

    private static final Codec<HiveDirectory> CODEC =
        Entry.CODEC.listOf().xmap(HiveDirectory::new, directory -> List.copyOf(directory.entries.values()));
    private static final SavedDataType<HiveDirectory> TYPE =
        new SavedDataType<>(CreateSticky.asResource("hives"), HiveDirectory::new, CODEC, null);

    private final Map<GlobalPos, Entry> entries = new LinkedHashMap<>();

    public HiveDirectory() {
    }

    private HiveDirectory(List<Entry> entries) {
        entries.forEach(entry -> this.entries.put(entry.pos(), entry));
    }

    public static HiveDirectory get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public void put(GlobalPos pos, String address, boolean accepts) {
        Entry entry = new Entry(pos, address == null ? "" : address, accepts);
        if (!entry.equals(entries.put(pos, entry)))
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
        if (boxAddress == null || boxAddress.isBlank())
            return Optional.empty();
        List<GlobalPos> matches = new ArrayList<>();
        for (Entry entry : entries.values())
            if (entry.accepts() && !entry.pos().equals(from) && !entry.address().isBlank()
                && PackageItem.matchAddress(boxAddress, entry.address()))
                matches.add(entry.pos());
        return matches.stream().min(Comparator
            .comparing((GlobalPos pos) -> !pos.dimension().equals(from.dimension()))
            .thenComparingDouble(pos -> pos.pos().distSqr(from.pos())));
    }
}
