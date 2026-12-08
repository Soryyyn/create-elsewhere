package io.github.soryyyn.sticky.flight;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soryyyn.sticky.bee.BeeVariant;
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
 * One bee out of its hive: flying a package to a hive or player, then back home. A flight is a takeoff from
 * {@link #from}, a timer, and a landing at the destination; only takeoff and landing are seen.
 */
public final class BeeFlight {
    public static final Codec<BeeFlight> CODEC = RecordCodecBuilder.create(i -> i.group(
        UUIDUtil.CODEC.fieldOf("id").forGetter(f -> f.id),
        BeeVariant.CODEC.fieldOf("variant").forGetter(f -> f.variant),
        ItemStack.OPTIONAL_CODEC.optionalFieldOf("cargo", ItemStack.EMPTY).forGetter(f -> f.cargo),
        GlobalPos.CODEC.fieldOf("home").forGetter(f -> f.home),
        GlobalPos.CODEC.optionalFieldOf("target_hive").forGetter(f -> Optional.ofNullable(f.targetHive)),
        UUIDUtil.CODEC.optionalFieldOf("target_player").forGetter(f -> Optional.ofNullable(f.targetPlayer)),
        Level.RESOURCE_KEY_CODEC.fieldOf("from_dimension").forGetter(f -> f.fromDimension),
        Vec3.CODEC.fieldOf("from").forGetter(f -> f.from),
        Codec.BOOL.fieldOf("returning").forGetter(f -> f.returning),
        Codec.LONG.fieldOf("start").forGetter(f -> f.start),
        Codec.LONG.fieldOf("end").forGetter(f -> f.end),
        GlobalPos.CODEC.optionalFieldOf("pickup").forGetter(f -> Optional.ofNullable(f.pickup)),
        Codec.BOOL.optionalFieldOf("fetched", false).forGetter(f -> f.fetched),
        Codec.BOOL.optionalFieldOf("royal", false).forGetter(f -> f.royal)
    ).apply(i, (id, variant, cargo, home, hive, player, fromDimension, from, returning, start, end, pickup, fetched,
        royal) -> {
        BeeFlight flight = new BeeFlight(id, variant, cargo, home, hive.orElse(null), player.orElse(null),
            fromDimension, from, returning, start, end);
        flight.pickup = pickup.orElse(null);
        flight.fetched = fetched;
        flight.royal = royal;
        return flight;
    }));

    final UUID id;
    final BeeVariant variant;
    ItemStack cargo;
    GlobalPos home;
    @Nullable GlobalPos targetHive;
    @Nullable UUID targetPlayer;
    /** A packager away from any hive the bee flies to first, to pick up a package there; null once picked up. */
    @Nullable GlobalPos pickup;
    /** The cargo was picked up to be sent from the bee's own hive (not undelivered). */
    boolean fetched;
    /** Sent off by a hive running on Royal Jelly: every leg of the flight takes half the time. */
    boolean royal;
    ResourceKey<Level> fromDimension;
    Vec3 from;
    boolean returning;
    long start;
    long end;

    // not saved: the bee entity seen right now, and the direction it flies in this leg
    @Nullable UUID visual;
    @Nullable ResourceKey<Level> visualDimension;
    @Nullable Vec3 heading;

    BeeFlight(UUID id, BeeVariant variant, ItemStack cargo, GlobalPos home, @Nullable GlobalPos targetHive,
        @Nullable UUID targetPlayer, ResourceKey<Level> fromDimension, Vec3 from, boolean returning, long start,
        long end) {
        this.id = id;
        this.variant = variant;
        this.cargo = cargo;
        this.home = home;
        this.targetHive = targetHive;
        this.targetPlayer = targetPlayer;
        this.fromDimension = fromDimension;
        this.from = from;
        this.returning = returning;
        this.start = start;
        this.end = end;
    }

    /** How long this bee takes for {@code trip}. */
    int ticks(FlightTimes.Trip trip) {
        return (royal ? trip.royal() : trip).ticks();
    }

    public BeeVariant variant() {
        return variant;
    }

    public ItemStack cargo() {
        return cargo;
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
}
