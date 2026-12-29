package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllDisplaySources;
import com.zurrtum.create.api.behaviour.display.DisplaySource;
import com.zurrtum.create.api.registry.CreateRegistries;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.DepthDisplaySource;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumDisplaySource;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.Block;

/** What Create's Display Links read from the vacuum blocks. */
public final class ElsewhereDisplaySources {
    public static final VacuumDisplaySource VACUUM = Registry.register(CreateRegistries.DISPLAY_SOURCE, CreateElsewhere.asResource("vacuum"), new VacuumDisplaySource.Strength());
    public static final VacuumDisplaySource VACUUM_LEFT = Registry.register(CreateRegistries.DISPLAY_SOURCE, CreateElsewhere.asResource("vacuum_left"), new VacuumDisplaySource.Left());
    public static final DepthDisplaySource DEPTH = Registry.register(CreateRegistries.DISPLAY_SOURCE, CreateElsewhere.asResource("depth"), new DepthDisplaySource());
    /** Every block whose goggles show how strong its vacuum is, and the pump. */
    public static final List<Block> PULLING = List.of(PressureBlocks.VACUUM_LINE, PressureBlocks.VACUUM_PUMP, PressureBlocks.VACUUM_TANK,
        PressureBlocks.CREATIVE_VACUUM_TANK, PressureBlocks.VACUUM_CANISTER, PressureBlocks.CANISTER_PUMP, PressureBlocks.CANISTER_RACK,
        PressureBlocks.VACUUM_REGULATOR, PressureBlocks.VACUUM_GAUGE, PressureBlocks.VOID_LUNG, PressureBlocks.FOOT_VALVE,
        PressureMachines.CONDENSER, PressureMachines.CRYSTALLIZATION_CHAMBER, PressureMachines.DESTABILIZER, PressureMachines.INTAKE,
        PressureMachines.VOIDPORT, PressureMachines.UNSTABLE_STATION);

    private ElsewhereDisplaySources() {
    }

    public static void register() {
        for (Block block : PULLING) {
            DisplaySource.BY_BLOCK.add(block, VACUUM);
            if (block != PressureBlocks.VACUUM_REGULATOR)
                DisplaySource.BY_BLOCK.add(block, VACUUM_LEFT);
        }
        DisplaySource.BY_BLOCK.add(PressureMachines.UNSTABLE_STATION, AllDisplaySources.STATION_SUMMARY);
        DisplaySource.BY_BLOCK.add(PressureMachines.UNSTABLE_STATION, AllDisplaySources.TRAIN_STATUS);
        DisplaySource.BY_BLOCK.add(PressureBlocks.VACUUM_LINE, DEPTH);
        DisplaySource.BY_BLOCK.add(AllBlocks.ROPE_PULLEY, DEPTH);
    }
}
