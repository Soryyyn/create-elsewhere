package io.github.soryyyn.elsewhere.depths.pressure.imploder;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Every Imploder of a world that has a name, loaded or not: a package for one that is not loaded has to wait, not to ride on. */
public class ImploderNames extends SavedData {
    private record Named(GlobalPos at, String name) {
        static final Codec<Named> CODEC = RecordCodecBuilder.create(named -> named.group(GlobalPos.CODEC.fieldOf("at").forGetter(Named::at),
            Codec.STRING.fieldOf("name").forGetter(Named::name)).apply(named, Named::new));
    }

    private static final Codec<ImploderNames> CODEC = Named.CODEC.listOf().fieldOf("imploders").codec().xmap(ImploderNames::new, ImploderNames::list);
    private static final SavedDataType<ImploderNames> TYPE = new SavedDataType<>(CreateElsewhere.asResource("imploders"), ImploderNames::new, CODEC, null);
    /** Addresses to remember the answer for. */
    private static final int MOST = 1000;
    private final Map<GlobalPos, String> names = new HashMap<>();
    /** What {@link #called} found before: it is asked for every package near an Imploder, each tick. */
    private final Map<String, List<GlobalPos>> found = new HashMap<>();

    private ImploderNames() {
    }

    private ImploderNames(List<Named> saved) {
        saved.forEach(named -> names.put(named.at, named.name));
    }

    private List<Named> list() {
        List<Named> list = new ArrayList<>();
        names.forEach((at, name) -> list.add(new Named(at, name)));
        return list;
    }

    public static ImploderNames of(ServerLevel level) {
        return level.getServer().getDataStorage().computeIfAbsent(TYPE);
    }

    /** Where the Imploders are that a package with that address goes to, as a Frogport's name matches it. */
    public List<GlobalPos> called(String address) {
        if (address.isBlank() || names.isEmpty())
            return List.of();
        List<GlobalPos> known = found.get(address);
        if (known != null)
            return known;
        List<GlobalPos> there = new ArrayList<>();
        names.forEach((at, name) -> {
            if (PackageItem.matchAddress(address, name))
                there.add(at);
        });
        if (found.size() >= MOST)
            found.clear();
        found.put(address, List.copyOf(there));
        return found.get(address);
    }

    /** Remembers the name of the one there, or forgets it if it has none. */
    void name(GlobalPos at, String name) {
        String before = name.isBlank() ? names.remove(at) : names.put(at, name);
        if (name.equals(before) || name.isBlank() && before == null)
            return;
        found.clear();
        setDirty();
    }

    void forget(GlobalPos at) {
        name(at, "");
    }
}
