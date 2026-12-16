package io.github.soryyyn.elsewhere.droneport;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every Droneport in every dimension with its address, so drones find ports that aren't loaded. Ports keep their own entry
 * up to date while loaded and take it out when they're broken.
 */
public class PortDirectory extends SavedData {
    /**
     * What is known of a port, kept while it is unloaded too: where it is, its address, the logistics network of the
     * packager next to it, its Gloam Drones at home, Gloam and whether a block is on its hatch
     * when it last ticked.
     */
    public record Entry(GlobalPos pos, String address, boolean accepts, Optional<UUID> network, int drones,
                        int gloamMb, int capacityMb, Vec3 launchPoint, int waiting,
                        boolean hatchBlocked) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
            Codec.STRING.fieldOf("address").forGetter(Entry::address),
            Codec.BOOL.fieldOf("accepts").forGetter(Entry::accepts),
            UUIDUtil.CODEC.optionalFieldOf("network").forGetter(Entry::network),
            Codec.INT.optionalFieldOf("drones", 0).forGetter(Entry::drones),
            Codec.INT.optionalFieldOf("gloam", 0).forGetter(Entry::gloamMb),
            Codec.INT.optionalFieldOf("capacity", 0).forGetter(Entry::capacityMb),
            Vec3.CODEC.optionalFieldOf("launch", Vec3.ZERO).forGetter(Entry::launchPoint),
            Codec.INT.optionalFieldOf("waiting", 0).forGetter(Entry::waiting),
            Codec.BOOL.optionalFieldOf("hatch_blocked", false).forGetter(Entry::hatchBlocked)
        ).apply(i, Entry::new));

        static Entry of(DroneportBlockEntity port) {
            return new Entry(port.globalPos(), port.ownAddress(), port.acceptsPackages(),
                Optional.ofNullable(port.network()), port.drones(), port.gloam().millibuckets(),
                port.gloam().capacityMillibuckets(), port.launchPoint(), port.packagesWaiting(),
                port.hatchBlocked());
        }
    }

    private static final Codec<PortDirectory> CODEC = RecordCodecBuilder.create(i -> i.group(
        Entry.CODEC.listOf().fieldOf("ports").forGetter(d -> List.copyOf(d.entries.values()))
    ).apply(i, PortDirectory::new));
    private static final SavedDataType<PortDirectory> TYPE =
        new SavedDataType<>(CreateElsewhere.asResource("ports"), PortDirectory::new, CODEC, null);

    private final Map<GlobalPos, Entry> entries = new LinkedHashMap<>();

    public PortDirectory() {
    }

    private PortDirectory(List<Entry> entries) {
        entries.forEach(entry -> this.entries.put(entry.pos(), entry));
    }

    public static PortDirectory get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    /** Records the port (a controller) as it is now. */
    public void update(DroneportBlockEntity port) {
        Entry entry = Entry.of(port);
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
     * The port a package addressed to {@code boxAddress} goes to from {@code from}: one taking packages whose address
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
