package io.github.soryyyn.elsewhere.pressure;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** A vacuum line. Goggles on it show what the run it is part of holds, and its frost how strong that is. */
public class VacuumLineBlockEntity extends SmartBlockEntity implements LinePiece {
    private final Flows flows = new Flows(this);
    private long frosted;

    public VacuumLineBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.VACUUM_LINE_ENTITY, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    void tick(ServerLevel in) {
        if (in.getGameTime() - frosted >= Frost.STEP)
            frost(in);
    }

    /** Lets the frost grow or melt on every piece of its run that is due. From then on they are due together, so one look does for the whole line. */
    private void frost(ServerLevel in) {
        LineRun run = LineRun.of(in, worldPosition);
        int strength = run.strongest(in);
        long now = in.getGameTime(), others = 0;
        List<VacuumLineBlockEntity> due = new ArrayList<>();
        for (BlockPos pipe : run.pipes())
            if (in.getBlockEntity(pipe) instanceof VacuumLineBlockEntity line) {
                if (now - line.frosted >= Frost.STEP)
                    due.add(line);
                else
                    others = Math.max(others, line.frosted);
            }
        for (VacuumLineBlockEntity line : due) {
            line.frosted = others == 0 ? now : others;
            Frost.settle(in, line.worldPosition, strength);
        }
    }

    @Override
    public Flows flows() {
        return flows;
    }
}
