package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.zurrtum.create.client.AllModels;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.infrastructure.model.WrapperBlockStateModel;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A vacuum line as its blockstate draws it, with the pump's flange on each open side that meets a holder (a lung,
 * receiver, condenser or Crystallization Chamber), as Create's pipe wears a rim where it meets a tank. Not at a pump, which has
 * flanges of its own, nor at an open end. A piece that is about to cave in is left to {@link VacuumLineRenderer}.
 */
public final class VacuumLineModel extends WrapperBlockStateModel {
    private static final List<Map<Direction, PartialModel>> RIMS = rims();

    private VacuumLineModel(BlockState state, UnbakedRoot unbaked) {
        super(state, unbaked);
    }

    public static void init() {
        AllModels.register(PressureBlocks.VACUUM_LINE, VacuumLineModel::new);
    }

    /** The flange for each side, by the level of frost on it. */
    private static List<Map<Direction, PartialModel>> rims() {
        List<Map<Direction, PartialModel>> levels = new ArrayList<>();
        for (int level = 0; level <= Frost.THICKEST; level++) {
            Map<Direction, PartialModel> rims = new EnumMap<>(Direction.class);
            for (Direction side : Direction.values())
                rims.put(side, PartialModel.of(CreateElsewhere.asResource("block/vacuum_line/rim_" + side.getSerializedName()
                    + (level > 0 ? "_frost_" + level : ""))));
            levels.add(rims);
        }
        return levels;
    }

    @Override
    public void addPartsWithInfo(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        if (level.getBlockEntity(pos) instanceof VacuumLineBlockEntity line && line.strain() > 0)
            return;
        super.addPartsWithInfo(level, pos, state, random, parts);
        Map<Direction, PartialModel> rims = RIMS.get(state.getValue(Frost.LEVEL));
        for (Direction side : Direction.values())
            if (state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)) && level.getBlockEntity(pos.relative(side)) instanceof PressureHolder holder
                && holder.opensAt(side.getOpposite()) && !level.getBlockState(pos.relative(side)).is(PressureBlocks.VACUUM_REGULATOR))
                rims.get(side).get().collectParts(random, parts);
    }
}
