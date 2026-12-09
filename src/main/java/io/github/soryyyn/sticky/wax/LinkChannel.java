package io.github.soryyyn.sticky.wax;

import com.zurrtum.create.Create;
import com.zurrtum.create.catnip.data.Couple;
import com.zurrtum.create.content.redstone.link.IRedstoneLinkable;
import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * One Redstone Link frequency pair at a block, without a link block: the Wax Recorder listens on six of these, the
 * Cylinder Player transmits on six. Lives in Create's link network while its owner says it's alive.
 */
public class LinkChannel implements IRedstoneLinkable {
    private final Couple<Frequency> key;
    private final BlockPos pos;
    private final boolean listening;
    private final BooleanSupplier alive;
    private int transmitted;
    private int received;

    private LinkChannel(Couple<Frequency> key, BlockPos pos, boolean listening, BooleanSupplier alive) {
        this.key = key;
        this.pos = pos.immutable();
        this.listening = listening;
        this.alive = alive;
    }

    public static LinkChannel listener(Couple<Frequency> key, BlockPos pos, BooleanSupplier alive) {
        return new LinkChannel(key, pos, true, alive);
    }

    public static LinkChannel transmitter(Couple<Frequency> key, BlockPos pos, BooleanSupplier alive) {
        return new LinkChannel(key, pos, false, alive);
    }

    public void join(Level level) {
        Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level, this);
    }

    public void leave(Level level) {
        Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level, this);
    }

    /** Transmits full or no power, telling the network when that changes. */
    public void transmit(Level level, boolean on) {
        int strength = on ? 15 : 0;
        if (strength == transmitted)
            return;
        transmitted = strength;
        Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(level, this);
    }

    public boolean powered() {
        return received > 0;
    }

    @Override
    public int getTransmittedStrength() {
        return listening ? 0 : transmitted;
    }

    @Override
    public void setReceivedStrength(int power) {
        received = power;
    }

    @Override
    public boolean isListening() {
        return listening;
    }

    @Override
    public boolean isAlive() {
        return alive.getAsBoolean();
    }

    @Override
    public Couple<Frequency> getNetworkKey() {
        return key;
    }

    @Override
    public BlockPos getLocation() {
        return pos;
    }
}
