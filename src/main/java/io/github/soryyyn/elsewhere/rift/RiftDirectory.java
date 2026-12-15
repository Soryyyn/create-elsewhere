package io.github.soryyyn.elsewhere.rift;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Every Gloam Rift in every dimension, so a sender finds receivers that aren't loaded. Rifts keep their own entry up to
 * date while loaded and take it out when they're broken.
 */
public class RiftDirectory extends SavedData {
    /**
     * A Rift when it last ticked.
     *
     * @param receives whether it was open and set to receive
     * @param full     whether every slot for what arrives held something
     */
    public record Entry(GlobalPos pos, RiftChannel channel, boolean receives, boolean full) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
            RiftChannel.CODEC.fieldOf("channel").forGetter(Entry::channel),
            Codec.BOOL.fieldOf("receives").forGetter(Entry::receives),
            Codec.BOOL.fieldOf("full").forGetter(Entry::full)
        ).apply(i, Entry::new));
    }

    private static final Codec<RiftDirectory> CODEC = RecordCodecBuilder.create(i -> i.group(
        Entry.CODEC.listOf().fieldOf("rifts").forGetter(d -> List.copyOf(d.entries.values()))
    ).apply(i, RiftDirectory::new));
    private static final SavedDataType<RiftDirectory> TYPE =
        new SavedDataType<>(CreateElsewhere.asResource("rifts"), RiftDirectory::new, CODEC, null);

    private final Map<GlobalPos, Entry> entries = new LinkedHashMap<>();

    public RiftDirectory() {
    }

    private RiftDirectory(List<Entry> entries) {
        entries.forEach(entry -> this.entries.put(entry.pos(), entry));
    }

    public static RiftDirectory get(MinecraftServer server) {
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

    /** The other Rifts on {@code channel} that receive. An empty channel connects nothing. */
    public List<Entry> receivers(RiftChannel channel, GlobalPos except) {
        if (channel.isEmpty())
            return List.of();
        return entries.values().stream()
            .filter(entry -> entry.receives() && entry.channel().equals(channel) && !entry.pos().equals(except))
            .toList();
    }
}
