package io.github.soryyyn.elsewhere.registry;

import com.zurrtum.create.AllBlocks;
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
    public static final VacuumDisplaySource VACUUM = Registry.register(CreateRegistries.DISPLAY_SOURCE, CreateElsewhere.asResource("vacuum"), new VacuumDisplaySource());
    public static final DepthDisplaySource DEPTH = Registry.register(CreateRegistries.DISPLAY_SOURCE, CreateElsewhere.asResource("depth"), new DepthDisplaySource());
    /** Every block whose goggles show a VU, and the pump. */
    public static final List<Block> PULLING = List.of(PressureBlocks.VACUUM_LINE, PressureBlocks.VACUUM_PUMP, PressureBlocks.VACUUM_TANK,
        PressureBlocks.CREATIVE_VACUUM_TANK, PressureBlocks.VACUUM_CANISTER, PressureBlocks.CANISTER_PUMP, PressureBlocks.CANISTER_RACK,
        PressureBlocks.VACUUM_REGULATOR, PressureBlocks.VOID_LUNG, PressureBlocks.FOOT_VALVE,
        PressureMachines.CONDENSER, PressureMachines.CRYSTALLIZATION_CHAMBER, PressureMachines.DECOMPRESSOR, PressureMachines.INTAKE,
        PressureMachines.VOIDPORT);

    private ElsewhereDisplaySources() {
    }

    public static void register() {
        for (Block block : PULLING)
            DisplaySource.BY_BLOCK.add(block, VACUUM);
        DisplaySource.BY_BLOCK.add(PressureBlocks.VACUUM_LINE, DEPTH);
        DisplaySource.BY_BLOCK.add(AllBlocks.ROPE_PULLEY, DEPTH);
    }
}
