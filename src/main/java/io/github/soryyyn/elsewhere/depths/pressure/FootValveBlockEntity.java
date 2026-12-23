package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Pulls as hard as the void where it hangs, and is emptied again as fast as a Void Lung there ({@link Lung#FILLS}), for ever and without
 * strain: at the bottom that is 20 atm a minute. Out of the void it holds nothing.
 */
public class FootValveBlockEntity extends SmartBlockEntity implements PressureHolder {
    private static final int SENDS = 10;
    private final Held held = new Held();
    private float sent;

    public FootValveBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.FOOT_VALVE_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    public Held held() {
        return held;
    }

    @Override
    public float size() {
        return 1;
    }

    @Override
    public boolean takes() {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server))
            return;
        int y = worldPosition.getY();
        float pull = Pressure.inVoid(server, y) ? Pressure.at(server, y) : 0;
        int strength = Held.strength(pull);
        // a contraption may have brought it here from another depth
        if (pull == 0 || held.strengths().stream().anyMatch(other -> other != strength))
            held.clear();
        float room = pull - pressure();
        if (room > 0) {
            held.add(strength, Math.min(room, pull * pull / Lung.FILLS));
            setChanged();
            RandomSource random = server.getRandom();
            if (random.nextFloat() < pull * 0.05F)
                Lung.drawIn(server, Vec3.atCenterOf(worldPosition).subtract(0, 0.4, 0), random, 1.6);
        }
        if (server.getGameTime() % SENDS == 0 && Math.abs(sent - pressure()) > 0.02F) {
            sent = pressure();
            sendData();
        }
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        held.write(view, "Held");
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        held.read(view, "Held", Held.BOTTOM);
    }
}
