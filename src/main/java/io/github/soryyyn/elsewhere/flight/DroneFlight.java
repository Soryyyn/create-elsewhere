package io.github.soryyyn.elsewhere.flight;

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
 * One Wax Drone out of its port: flying a stack of items to a port or player, then back home. A flight is a
 * takeoff from {@link #from}, a timer, and a landing at the destination; only takeoff and landing are seen.
 */
public final class DroneFlight {
    public static final Codec<DroneFlight> CODEC = RecordCodecBuilder.create(i -> i.group(
        UUIDUtil.CODEC.fieldOf("id").forGetter(f -> f.id),
        ItemStack.OPTIONAL_CODEC.optionalFieldOf("cargo", ItemStack.EMPTY).forGetter(f -> f.cargo),
        Codec.STRING.optionalFieldOf("address", "").forGetter(f -> f.address),
        GlobalPos.CODEC.fieldOf("home").forGetter(f -> f.home),
        Codec.INT.optionalFieldOf("modules", 0).forGetter(f -> f.modules),
        GlobalPos.CODEC.optionalFieldOf("target_port").forGetter(f -> Optional.ofNullable(f.targetPort)),
        UUIDUtil.CODEC.optionalFieldOf("target_player").forGetter(f -> Optional.ofNullable(f.targetPlayer)),
        Level.RESOURCE_KEY_CODEC.fieldOf("from_dimension").forGetter(f -> f.fromDimension),
        Vec3.CODEC.fieldOf("from").forGetter(f -> f.from),
        Codec.BOOL.fieldOf("returning").forGetter(f -> f.returning),
        Codec.LONG.fieldOf("start").forGetter(f -> f.start),
        Codec.LONG.fieldOf("end").forGetter(f -> f.end),
        GlobalPos.CODEC.optionalFieldOf("pickup").forGetter(f -> Optional.ofNullable(f.pickup)),
        Codec.LONG.optionalFieldOf("wait_until", 0L).forGetter(f -> f.waitUntil)
    ).apply(i, (id, cargo, address, home, modules, port, player, fromDimension, from, returning, start, end,
        pickup, waitUntil) -> {
        DroneFlight flight = new DroneFlight(id, cargo, address, home, modules, port.orElse(null), player.orElse(null),
            fromDimension, from, returning, start, end);
        flight.pickup = pickup.orElse(null);
        flight.waitUntil = waitUntil;
        return flight;
    }));

    final UUID id;
    /** The one stack the drone carries, empty on its way to a pickup or once delivered. */
    ItemStack cargo;
    /** Where the cargo was addressed, to send it again if the drone brings it back. */
    String address;
    final GlobalPos home;
    /** The modules of its port when it left (a mask of {@link io.github.soryyyn.elsewhere.droneport.PortModule#bit()}). */
    final int modules;
    @Nullable GlobalPos targetPort;
    @Nullable UUID targetPlayer;
    /** A packager away from any port the drone flies to first, to pick up a stack there; null once picked up. */
    @Nullable GlobalPos pickup;
    ResourceKey<Level> fromDimension;
    Vec3 from;
    boolean returning;
    long start;
    long end;
    /**
     * While the drone waits in front of the player for them to take the stack (in {@link #fromDimension}, where it
     * arrived at {@link #from}): until when, then it puts it in their inventory itself. 0 when not waiting.
     */
    long waitUntil;

    // not saved: the drone entity seen right now, the direction it flies in this leg, and how it flies it
    @Nullable UUID visual;
    @Nullable ResourceKey<Level> visualDimension;
    @Nullable Vec3 heading;
    DroneFlights.@Nullable Leg leg;
    /** Where among the drones waiting for the same player this one hovers, -1 until it is given a place. */
    int waitSlot = -1;
    /** Whether the port this leg ends at has been told to open its hatch for the drone. */
    boolean hatchCalled;

    DroneFlight(UUID id, ItemStack cargo, String address, GlobalPos home, int modules, @Nullable GlobalPos targetPort,
        @Nullable UUID targetPlayer, ResourceKey<Level> fromDimension, Vec3 from, boolean returning, long start,
        long end) {
        this.id = id;
        this.cargo = cargo;
        this.address = address;
        this.home = home;
        this.modules = modules;
        this.targetPort = targetPort;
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

    /** Where the cargo is addressed: a port's address or "@player". */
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

    /** Whether the drone is waiting in front of the player for them to take the stack. */
    public boolean waiting() {
        return waitUntil > 0;
    }
}
