package io.github.soryyyn.elsewhere.gullet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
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
     * @param address  which packages it takes; blank for all that are sent on its channel
     * @param receives whether it was open, set to receive and had a channel or an address
     * @param full     whether every slot for what arrives held something
     */
    public record Entry(GlobalPos pos, GulletChannel channel, String address, boolean receives,
        boolean full) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
            GulletChannel.CODEC.fieldOf("channel").forGetter(Entry::channel),
            Codec.STRING.optionalFieldOf("address", "").forGetter(Entry::address),
            Codec.BOOL.fieldOf("receives").forGetter(Entry::receives),
            Codec.BOOL.fieldOf("full").forGetter(Entry::full)
        ).apply(i, Entry::new));

        /** Whether it takes {@code box} from a Gullet on {@code channel}. Without a channel only the address counts. */
        boolean takes(GulletChannel channel, ItemStack box) {
            return receives && this.channel.equals(channel)
                && (address.isBlank() ? !channel.isEmpty() : PackageItem.matchAddress(box, address));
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
