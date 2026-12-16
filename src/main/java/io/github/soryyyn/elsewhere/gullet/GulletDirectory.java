package io.github.soryyyn.elsewhere.gullet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity.Status;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

/**
 * Every Gloam Gullet in every dimension, so a sender finds receivers that aren't loaded. Gullets keep their own entry up to
 * date while loaded and take it out when they're broken.
 */
public class GulletDirectory extends SavedData {
    /**
     * A Gullet when it last ticked.
     *
     * @param status   {@code IDLE} when it was open, else what closed it
     * @param full     whether every slot for what arrives held something
     * @param waiting  how many packages waited to be sent
     * @param networks the stock networks of the packagers next to it
     * @param links    where the blocks on those networks are
     * @param players  who the waiting packages for players are for
     */
    public record Entry(GlobalPos pos, GulletChannel channel, Status status, GulletDirection direction, boolean full,
                        int gloamMb, int waiting, List<UUID> networks, List<GlobalPos> links, List<String> players) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
            GulletChannel.CODEC.fieldOf("channel").forGetter(Entry::channel),
            Codec.STRING.xmap(Status::valueOf, Status::name).fieldOf("status").forGetter(Entry::status),
            Codec.STRING.xmap(GulletDirection::valueOf, GulletDirection::name).fieldOf("direction").forGetter(Entry::direction),
            Codec.BOOL.fieldOf("full").forGetter(Entry::full),
            Codec.INT.fieldOf("gloam").forGetter(Entry::gloamMb),
            Codec.INT.fieldOf("waiting").forGetter(Entry::waiting),
            UUIDUtil.CODEC.listOf().fieldOf("networks").forGetter(Entry::networks),
            GlobalPos.CODEC.listOf().fieldOf("links").forGetter(Entry::links),
            Codec.STRING.listOf().fieldOf("players").forGetter(Entry::players)
        ).apply(i, Entry::new));

        public boolean receives() {
            return status.isOpen() && direction.receives();
        }

        public boolean sends() {
            return status.isOpen() && direction.sends();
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

    /** The other Gullets on {@code channel} that receive. */
    public List<Entry> receivers(GulletChannel channel, GlobalPos except) {
        return on(channel).stream().filter(entry -> entry.receives() && !entry.pos().equals(except)).toList();
    }
}
