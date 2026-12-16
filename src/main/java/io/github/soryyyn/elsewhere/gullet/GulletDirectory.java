package io.github.soryyyn.elsewhere.gullet;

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
 * Every Gloam Gullet in every dimension, so a sender finds receivers that aren't loaded. Gullets keep their own entry up to
 * date while loaded and take it out when they're broken.
 */
public class GulletDirectory extends SavedData {
    /**
     * A Gullet when it last ticked.
     *
     * @param receives whether it was open and set to receive
     * @param full     whether every slot for what arrives held something
     */
    public record Entry(GlobalPos pos, GulletChannel channel, boolean receives, boolean full) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
            GulletChannel.CODEC.fieldOf("channel").forGetter(Entry::channel),
            Codec.BOOL.fieldOf("receives").forGetter(Entry::receives),
            Codec.BOOL.fieldOf("full").forGetter(Entry::full)
        ).apply(i, Entry::new));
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

    /** The other Gullets on {@code channel} that receive. An empty channel connects nothing. */
    public List<Entry> receivers(GulletChannel channel, GlobalPos except) {
        if (channel.isEmpty())
            return List.of();
        return entries.values().stream()
            .filter(entry -> entry.receives() && entry.channel().equals(channel) && !entry.pos().equals(except))
            .toList();
    }
}
