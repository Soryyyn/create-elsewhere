package io.github.soryyyn.sticky.flight;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One Mechanical Bee out of its hive: flying a stack of items to a hive or player, then back home. A flight is a
 * takeoff from {@link #from}, a timer, and a landing at the destination; only takeoff and landing are seen.
 */
public final class BeeFlight {
    public static final Codec<BeeFlight> CODEC = RecordCodecBuilder.create(i -> i.group(
        UUIDUtil.CODEC.fieldOf("id").forGetter(f -> f.id),
        ItemStack.OPTIONAL_CODEC.optionalFieldOf("cargo", ItemStack.EMPTY).forGetter(f -> f.cargo),
        Codec.STRING.optionalFieldOf("address", "").forGetter(f -> f.address),
        GlobalPos.CODEC.fieldOf("home").forGetter(f -> f.home),
        Codec.INT.optionalFieldOf("upgrades", 0).forGetter(f -> f.upgrades),
        GlobalPos.CODEC.optionalFieldOf("target_hive").forGetter(f -> Optional.ofNullable(f.targetHive)),
        UUIDUtil.CODEC.optionalFieldOf("target_player").forGetter(f -> Optional.ofNullable(f.targetPlayer)),
        Level.RESOURCE_KEY_CODEC.fieldOf("from_dimension").forGetter(f -> f.fromDimension),
        Vec3.CODEC.fieldOf("from").forGetter(f -> f.from),
        Codec.BOOL.fieldOf("returning").forGetter(f -> f.returning),
        Codec.LONG.fieldOf("start").forGetter(f -> f.start),
        Codec.LONG.fieldOf("end").forGetter(f -> f.end),
        GlobalPos.CODEC.optionalFieldOf("pickup").forGetter(f -> Optional.ofNullable(f.pickup)),
        Codec.LONG.optionalFieldOf("wait_until", 0L).forGetter(f -> f.waitUntil)
    ).apply(i, (id, cargo, address, home, upgrades, hive, player, fromDimension, from, returning, start, end,
        pickup, waitUntil) -> {
        BeeFlight flight = new BeeFlight(id, cargo, address, home, upgrades, hive.orElse(null), player.orElse(null),
            fromDimension, from, returning, start, end);
        flight.pickup = pickup.orElse(null);
        flight.waitUntil = waitUntil;
        return flight;
    }));

    final UUID id;
    /** The one stack the bee carries, empty on its way to a pickup or once delivered. */
    ItemStack cargo;
    /** Where the cargo was addressed, to send it again if the bee brings it back. */
    String address;
    final GlobalPos home;
    /** The upgrades of its hive when it left (a mask of {@link io.github.soryyyn.sticky.hive.HiveUpgrade#bit()}). */
    final int upgrades;
    @Nullable GlobalPos targetHive;
    @Nullable UUID targetPlayer;
    /** A packager away from any hive the bee flies to first, to pick up a stack there; null once picked up. */
    @Nullable GlobalPos pickup;
    ResourceKey<Level> fromDimension;
    Vec3 from;
    boolean returning;
    long start;
    long end;
    /**
     * While the bee waits in front of the player for them to take the stack (in {@link #fromDimension}, where it
     * arrived at {@link #from}): until when, then it puts it in their inventory itself. 0 when not waiting.
     */
    long waitUntil;

    // not saved: the bee entity seen right now, the direction it flies in this leg, and how it flies it
    @Nullable UUID visual;
    @Nullable ResourceKey<Level> visualDimension;
    @Nullable Vec3 heading;
    BeeFlights.@Nullable Leg leg;
    /** Where among the bees waiting for the same player this one hovers, -1 until it is given a place. */
    int waitSlot = -1;

    BeeFlight(UUID id, ItemStack cargo, String address, GlobalPos home, int upgrades, @Nullable GlobalPos targetHive,
        @Nullable UUID targetPlayer, ResourceKey<Level> fromDimension, Vec3 from, boolean returning, long start,
        long end) {
        this.id = id;
        this.cargo = cargo;
        this.address = address;
        this.home = home;
        this.upgrades = upgrades;
        this.targetHive = targetHive;
        this.targetPlayer = targetPlayer;
        this.fromDimension = fromDimension;
        this.from = from;
        this.returning = returning;
        this.start = start;
        this.end = end;
    }

    public ItemStack cargo() {
        return cargo;
    }

    /** Where the cargo is addressed: a hive's address or "@player". */
    public String address() {
        return address;
    }

    public GlobalPos home() {
        return home;
    }

    public boolean returning() {
        return returning;
    }

    public long end() {
        return end;
    }

    public @Nullable UUID targetPlayer() {
        return targetPlayer;
    }

    public @Nullable GlobalPos pickup() {
        return pickup;
    }

    /** Whether the bee is waiting in front of the player for them to take the stack. */
    public boolean waiting() {
        return waitUntil > 0;
    }
}
