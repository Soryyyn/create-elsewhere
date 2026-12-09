package io.github.soryyyn.sticky.ooze;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The six blocks an Ooze Well fills, 3 long and 2 tall: the crank box at the back (the {@link OozeWellBlock} itself,
 * where the shaft goes in), the samson post in the middle, the wellhead at the front (where pumps take what it pumped),
 * and the space the rocking beam swings through above them. {@code along} counts blocks from the back towards the front.
 */
public enum OozeWellPart implements StringRepresentable {
    CRANK(0, 0, box(0, 0, 0, 16, 3, 16), box(4, 3, 2, 12, 10, 14)),
    CRANK_TOP(0, 1, box(5, 0, 0, 11, 14, 16)),
    POST(1, 0, box(0, 0, 0, 16, 3, 16), box(3, 3, 6, 13, 16, 10)),
    POST_TOP(1, 1, box(3, 0, 6, 13, 10, 10), box(6, 10, 0, 10, 14, 16)),
    WELLHEAD(2, 0, box(0, 0, 0, 16, 3, 16), box(6, 3, 0, 10, 9, 5)),
    HEAD(2, 1, box(5, 0, 0, 11, 14, 16));

    /** The parts other than the crank box: the blocks {@link OozeWellPartBlock} and {@link OozeWellheadBlock}. */
    public static final OozeWellPart[] STRUCTURE = {CRANK_TOP, POST, POST_TOP, HEAD};

    public final int along;
    public final int up;
    /** Its outline with the well facing north, in pixels. */
    private final double[][] boxes;
    private final VoxelShape[] shapes = new VoxelShape[4];

    OozeWellPart(int along, int up, double[]... boxes) {
        this.along = along;
        this.up = up;
        this.boxes = boxes;
    }

    private static double[] box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new double[] {x1, y1, z1, x2, y2, z2};
    }

    /** Where this part is of the well whose crank box is at {@code crank}, facing {@code front}. */
    public BlockPos from(BlockPos crank, Direction front) {
        return crank.relative(front, along).above(up);
    }

    /** The crank box of the well this part at {@code pos} belongs to. */
    public BlockPos crank(BlockPos pos, Direction front) {
        return pos.relative(front, -along).below(up);
    }

    /** Its outline, turned like its model: north is the model, east turned a quarter clockwise. */
    public VoxelShape shape(Direction front) {
        int i = front.get2DDataValue();
        if (shapes[i] == null) {
            VoxelShape shape = Shapes.empty();
            for (double[] b : boxes) {
                double[] t = switch (front) {
                    case SOUTH -> new double[] {16 - b[3], 16 - b[5], 16 - b[0], 16 - b[2]};
                    case EAST -> new double[] {16 - b[5], b[0], 16 - b[2], b[3]};
                    case WEST -> new double[] {b[2], 16 - b[3], b[5], 16 - b[0]};
                    default -> new double[] {b[0], b[2], b[3], b[5]};
                };
                shape = Shapes.or(shape, Shapes.box(t[0] / 16, b[1] / 16, t[1] / 16, t[2] / 16, b[4] / 16, t[3] / 16));
            }
            shapes[i] = shape;
        }
        return shapes[i];
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
