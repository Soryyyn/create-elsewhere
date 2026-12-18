package io.github.soryyyn.elsewhere.gullet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity.Status;
import io.github.soryyyn.elsewhere.tether.PlayerAddress;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/**
 * Every Gloam Gullet in every dimension, also those that aren't loaded. Gullets keep their own entry up to date
 * while loaded and take it out when they're broken.
 */
public class GulletDirectory extends SavedData {
    /**
     * A Gullet when it last ticked.
     *
     * @param address  which packages it takes; blank for all that are sent on its channel
     * @param status   {@code IDLE} when it was open, else what closed it
     * @param networks the stock networks of the packagers next to it
     * @param players  who the waiting packages for players are for
     */
    public record Entry(GlobalPos pos, GulletChannel channel, String address, Status status, GulletDirection direction,
                        List<UUID> networks, List<String> players) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
            GulletChannel.CODEC.fieldOf("channel").forGetter(Entry::channel),
            Codec.STRING.optionalFieldOf("address", "").forGetter(Entry::address),
            Codec.STRING.xmap(Status::valueOf, Status::name).fieldOf("status").forGetter(Entry::status),
            Codec.STRING.xmap(GulletDirection::valueOf, GulletDirection::name).fieldOf("direction").forGetter(Entry::direction),
            UUIDUtil.CODEC.listOf().fieldOf("networks").forGetter(Entry::networks),
            Codec.STRING.listOf().fieldOf("players").forGetter(Entry::players)
        ).apply(i, Entry::new));

        /** Others can only send to it if it has a channel or an address. */
        public boolean receives() {
            return status.isOpen() && direction.receives() && !(channel.isEmpty() && address.isBlank());
        }

        public boolean sends() {
            return status.isOpen() && direction.sends();
        }

        /** Whether it runs. Nothing here loads it: keeping it loaded is up to the players. */
        public boolean isLoaded(MinecraftServer server) {
            return GulletDirectory.isLoaded(server, pos);
        }

        /**
         * Whether it takes {@code box} from a Gullet on {@code channel}. Without a channel only the address counts.
         * Packages for players only go over a channel, to one with a player's address: it is their postbox.
         */
        boolean takes(GulletChannel channel, ItemStack box) {
            if (!receives() || !this.channel.equals(channel))
                return false;
            String player = PlayerAddress.name(PackageItem.getAddress(box));
            if (player != null)
                return !channel.isEmpty() && isPostboxFor(player);
            return address.isBlank() ? !channel.isEmpty() : PackageItem.matchAddress(box, address);
        }

        private boolean isPostboxFor(String player) {
            String name = PlayerAddress.name(address);
            return name != null
                && PackageItem.matchAddress(player.toLowerCase(Locale.ROOT), name.toLowerCase(Locale.ROOT));
        }

        /** Whether its address stands for several, as {@code @*} does. */
        boolean isShared() {
            return address.contains("*");
        }
    }

    private static final Codec<GulletDirectory> CODEC = RecordCodecBuilder.create(i -> i.group(
        Entry.CODEC.listOf().fieldOf("gullets").forGetter(d -> List.copyOf(d.entries.values()))
    ).apply(i, GulletDirectory::new));
    private static final SavedDataType<GulletDirectory> TYPE =
        new SavedDataType<>(CreateElsewhere.asResource("gullets"), GulletDirectory::new, CODEC, null);

    private final Map<GlobalPos, Entry> entries = new LinkedHashMap<>();

    public GulletDirectory() {
    }

    private GulletDirectory(List<Entry> entries) {
        entries.forEach(entry -> this.entries.put(entry.pos(), entry));
    }

    public static GulletDirectory get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    /**
     * Whether the chunk ticks and those next to it are there too: taking a package in looks at the blocks around, and the
     * server would wait for a chunk that is still loading.
     */
    public static boolean isLoaded(MinecraftServer server, GlobalPos pos) {
        ServerLevel level = server.getLevel(pos.dimension());
        return level != null && level.getChunkSource().isPositionTicking(ChunkPos.pack(pos.pos()));
    }

    public void update(Entry entry) {
        if (!entry.equals(entries.put(entry.pos(), entry)))
            setDirty();
    }

    public void remove(GlobalPos pos) {
        if (entries.remove(pos) != null)
            setDirty();
    }

    /** Takes out Gullets that went without being broken, say with a deleted region file. */
    public void dropMissing(MinecraftServer server) {
        for (GlobalPos pos : List.copyOf(entries.keySet())) {
            ServerLevel level = server.getLevel(pos.dimension());
            if (level == null || GloamGulletBlockEntity.isReady(level, pos)
                && !(level.getBlockEntity(pos.pos()) instanceof GloamGulletBlockEntity))
                remove(pos);
        }
    }

    public Collection<Entry> all() {
        return entries.values();
    }

    public @Nullable Entry get(GlobalPos pos) {
        return entries.get(pos);
    }

    /** Every Gullet on {@code channel}. An empty channel connects nothing. */
    public List<Entry> on(GulletChannel channel) {
        return channel.isEmpty() ? List.of()
            : entries.values().stream().filter(entry -> entry.channel().equals(channel)).toList();
    }

    /** The other Gullets that take {@code box} from one on {@code channel}. */
    public List<Entry> receivers(GulletChannel channel, ItemStack box, GlobalPos except) {
        return entries.values().stream()
            .filter(entry -> entry.takes(channel, box) && !entry.pos().equals(except)).toList();
    }

    /** How many other Gullets on {@code channel} receive, whatever their address. */
    public int count(GulletChannel channel, GlobalPos except) {
        return (int) entries.values().stream()
            .filter(entry -> entry.receives() && entry.channel().equals(channel) && !entry.pos().equals(except)).count();
    }
}
