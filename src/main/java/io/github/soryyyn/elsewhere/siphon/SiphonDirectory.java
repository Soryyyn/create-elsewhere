package io.github.soryyyn.elsewhere.siphon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gullet.GulletChannel;
import io.github.soryyyn.elsewhere.gullet.GulletDirectory;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every Gloam Siphon in every dimension, so that a sender knows of receivers that aren't loaded. Siphons keep their own
 * entry up to date while loaded and take it out when they're broken.
 */
public class SiphonDirectory extends SavedData {
    /** @param receives whether it was open and receiving when it last ticked */
    public record Entry(GlobalPos pos, GulletChannel channel, boolean receives) {
        private static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
            GulletChannel.CODEC.fieldOf("channel").forGetter(Entry::channel),
            Codec.BOOL.fieldOf("receives").forGetter(Entry::receives)
        ).apply(i, Entry::new));
    }

    private static final Codec<SiphonDirectory> CODEC = RecordCodecBuilder.create(i -> i.group(
        Entry.CODEC.listOf().fieldOf("siphons").forGetter(d -> List.copyOf(d.entries.values()))
    ).apply(i, SiphonDirectory::new));
    private static final SavedDataType<SiphonDirectory> TYPE =
        new SavedDataType<>(CreateElsewhere.asResource("siphons"), SiphonDirectory::new, CODEC, null);

    private final Map<GlobalPos, Entry> entries = new LinkedHashMap<>();

    public SiphonDirectory() {
    }

    private SiphonDirectory(List<Entry> entries) {
        entries.forEach(entry -> this.entries.put(entry.pos(), entry));
    }

    public static SiphonDirectory get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    void update(Entry entry) {
        if (!entry.equals(entries.put(entry.pos(), entry)))
            setDirty();
    }

    void remove(GlobalPos pos) {
        if (entries.remove(pos) != null)
            setDirty();
    }

    /** Takes out Siphons that went without being broken, say by a command. */
    public void dropMissing(MinecraftServer server) {
        for (GlobalPos pos : List.copyOf(entries.keySet())) {
            ServerLevel level = server.getLevel(pos.dimension());
            if (level == null || GulletDirectory.isLoaded(server, pos)
                && !(level.getBlockEntity(pos.pos()) instanceof GloamSiphonBlockEntity))
                remove(pos);
        }
    }

    /** The Siphons that receive on {@code channel}. An empty channel connects nothing. */
    public List<GlobalPos> receivers(GulletChannel channel) {
        return channel.isEmpty() ? List.of() : entries.values().stream()
            .filter(entry -> entry.receives() && entry.channel().equals(channel)).map(Entry::pos).toList();
    }
}
