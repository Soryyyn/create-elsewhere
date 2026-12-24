package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.google.common.collect.ImmutableList;
import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.client.foundation.blockEntity.ValueSettingsBoard;
import com.zurrtum.create.client.foundation.blockEntity.ValueSettingsFormatter;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollValueBehaviour;
import io.github.soryyyn.elsewhere.depths.pressure.Pressure;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Create's value box on a vacuum regulator: on the hub of its wheel, and on both gauges below the needle. */
public class RegulatorValue extends ScrollValueBehaviour<VacuumRegulatorBlockEntity, ServerScrollValueBehaviour> {
    public RegulatorValue(VacuumRegulatorBlockEntity regulator) {
        super(Component.translatable("create_elsewhere.gui.vacuum_regulator.set"), regulator, new Slot());
        withFormatter(RegulatorValue::shown);
    }

    private static String shown(int atm) {
        return atm == 0 ? "0" : "-" + atm;
    }

    @Override
    public ValueSettingsBoard createBoard(Player player, BlockHitResult hit) {
        return new ValueSettingsBoard(label, (int) Pressure.DEEPEST, 1, ImmutableList.of(Component.literal("atm")),
            new ValueSettingsFormatter(settings -> Component.literal(shown(settings.value()))));
    }

    private static class Slot extends ValueBoxTransform.Sided {
        private Direction wheel = Direction.UP;

        @Override
        public Vec3 getLocalOffset(BlockState state) {
            wheel = VacuumRegulatorBlock.wheel(state);
            Direction side = getSide();
            if (side == wheel || wheel == Direction.UP)
                return super.getLocalOffset(state);
            return super.getLocalOffset(state).add(Vec3.atLowerCornerOf(wheel.getOpposite().getUnitVec3i()).scale(1.5 / 16));
        }

        @Override
        protected Vec3 getSouthLocation() {
            return VecHelper.voxelSpace(8, getSide() == wheel ? 8 : wheel == Direction.UP ? 2.75 : 4.25, 15.5);
        }

        @Override
        protected boolean isSideActive(BlockState state, Direction side) {
            return side.getAxis() != state.getValue(VacuumRegulatorBlock.FACING).getAxis() && side != VacuumRegulatorBlock.wheel(state).getOpposite();
        }
    }
}
