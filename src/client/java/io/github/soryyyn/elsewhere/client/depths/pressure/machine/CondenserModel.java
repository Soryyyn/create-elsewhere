package io.github.soryyyn.elsewhere.client.depths.pressure.machine;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.AllModels;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.infrastructure.model.WrapperBlockStateModel;
import com.zurrtum.create.content.fluids.FluidTransportBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A condenser as its blockstate draws it, with a copper port on each side where a pipe meets it and a steel one where a line or machine does. */
public final class CondenserModel extends WrapperBlockStateModel {
    private static final Map<Direction, PartialModel> LIQUID = ports("liquid"), VACUUM = ports("vacuum");

    private CondenserModel(BlockState state, UnbakedRoot unbaked) {
        super(state, unbaked);
    }

    public static void init() {
        AllModels.register(PressureMachines.CONDENSER, CondenserModel::new);
    }

    private static Map<Direction, PartialModel> ports(String of) {
        Map<Direction, PartialModel> ports = new EnumMap<>(Direction.class);
        for (Direction side : Direction.Plane.HORIZONTAL)
            ports.put(side, PartialModel.of(CreateElsewhere.asResource("block/condenser/port_" + of + "_" + side.getSerializedName())));
        return ports;
    }

    @Override
    public void addPartsWithInfo(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        super.addPartsWithInfo(level, pos, state, random, parts);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Map<Direction, PartialModel> ports = joined(level, pos.relative(side), side);
            if (ports != null)
                ports.get(side).get().collectParts(random, parts);
        }
    }

    /** The ports that what stands on that side needs, null if it joins nothing. */
    private static @Nullable Map<Direction, PartialModel> joined(BlockAndTintGetter level, BlockPos at, Direction side) {
        BlockState state = level.getBlockState(at);
        boolean vacuum = switch (state.getBlock()) {
            case VacuumPumpBlock _ -> state.getValue(VacuumPumpBlock.FACING).getAxis() == side.getAxis();
            case VacuumRegulatorBlock _ -> state.getValue(VacuumRegulatorBlock.FACING).getAxis() == side.getAxis();
            case AtmosphericEngineBlock _ -> state.getValue(AtmosphericEngineBlock.FACING) == side;
            default -> VacuumLineBlock.isOpenAt(state, side.getOpposite());
        };
        if (vacuum)
            return VACUUM;
        FluidTransportBehaviour pipe = BlockEntityBehaviour.get(level, at, FluidTransportBehaviour.TYPE);
        return pipe != null && pipe.canHaveFlowToward(state, side.getOpposite()) ? LIQUID : null;
    }
}
