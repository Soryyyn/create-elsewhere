package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public abstract class LostMachineBlockEntity extends KineticBlockEntity {
    protected LostMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(LostMachineBlock.FACING);
    }

    /** RPM, whichever way it turns. */
    public float rpm() {
        return Math.abs(getSpeed());
    }

    /** The blocks before it, that many deep and that many to each side of the middle. */
    public AABB ahead(int deep, int side) {
        return from(1, deep, side);
    }

    protected AABB from(int first, int last, int side) {
        return from(worldPosition, facing(), first, last, side);
    }

    static AABB from(BlockPos machine, Direction facing, int first, int last, int side) {
        AABB row = AABB.encapsulatingFullBlocks(machine.relative(facing, first), machine.relative(facing, last));
        return row.inflate(facing.getAxis() == Direction.Axis.X ? 0 : side, facing.getAxis() == Direction.Axis.Y ? 0 : side,
            facing.getAxis() == Direction.Axis.Z ? 0 : side);
    }

    public static Iterable<BlockPos> blocks(AABB box) {
        return BlockPos.betweenClosed((int) box.minX, (int) box.minY, (int) box.minZ, (int) box.maxX - 1, (int) box.maxY - 1, (int) box.maxZ - 1);
    }
}
