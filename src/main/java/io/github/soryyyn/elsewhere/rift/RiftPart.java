package io.github.soryyyn.elsewhere.rift;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;

/** Where a block is in a Gloam Rift's 3x3, by compass direction from the middle. */
public enum RiftPart implements StringRepresentable {
    NORTH_WEST(-1, -1), NORTH(0, -1), NORTH_EAST(1, -1), WEST(-1, 0), CENTER(0, 0), EAST(1, 0), SOUTH_WEST(-1, 1),
    SOUTH(0, 1), SOUTH_EAST(1, 1);

    public final int x, z;

    RiftPart(int x, int z) {
        this.x = x;
        this.z = z;
    }

    public static RiftPart at(int x, int z) {
        return values()[(z + 1) * 3 + x + 1];
    }

    public static RiftPart of(Direction side) {
        return at(side.getStepX(), side.getStepZ());
    }

    public BlockPos from(BlockPos center) {
        return center.offset(x, 0, z);
    }

    public BlockPos center(BlockPos pos) {
        return pos.offset(-x, 0, -z);
    }

    public RiftPart rotate(Rotation rotation) {
        return switch (rotation) {
            case NONE -> this;
            case CLOCKWISE_90 -> at(-z, x);
            case CLOCKWISE_180 -> at(-x, -z);
            case COUNTERCLOCKWISE_90 -> at(z, -x);
        };
    }

    public RiftPart mirror(Mirror mirror) {
        return switch (mirror) {
            case NONE -> this;
            case LEFT_RIGHT -> at(x, -z);
            case FRONT_BACK -> at(-x, z);
        };
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
