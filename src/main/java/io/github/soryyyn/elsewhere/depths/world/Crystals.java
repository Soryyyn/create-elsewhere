package io.github.soryyyn.elsewhere.depths.world;

import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ores of the two upper layers. Littorite hangs under the edges of the islands, pointing down into the void, so mining it
 * means leaning out over the drop. Pelagite grows on the Driftstone of the Shallows, on the spikes under the islands and on the
 * islets.
 */
final class Crystals {
    /** The share of the columns along the edge of an island that have Littorite under them. */
    private static final double SHORE = 0.06;
    /** How far in from the open void Littorite still hangs. */
    private static final double EDGE = 2.5;
    private static final double PELAGITE = 0.03;

    private Crystals() {
    }

    static void draw(Pen pen, Underside underside) {
        BlockState hanging = DepthsBlocks.LITTORITE_CLUSTER.defaultBlockState().setValue(AmethystClusterBlock.FACING, Direction.DOWN);
        for (int i = 0; i < 256; i++) {
            int x = pen.x0 + (i & 15), z = pen.z0 + (i >> 4), bottom = underside.bottom(x, z);
            if (bottom > Depth.SHALLOWS.top + 1 && Place.hash(x, bottom, z, pen.seed + 11) < SHORE && pen.isAir(x, bottom - 1, z)
                && underside.toEdge(x, z) <= EDGE)
                pen.set(x, bottom - 1, z, hanging);
        }
        int high = Depth.SHALLOWS.top - Depth.LIGHTLESS.top;
        Boulders.clusters(pen, pen.x0 + 8, Depth.SHALLOWS.top - high / 2, pen.z0 + 8, high / 2 - 1, DepthsBlocks.DRIFTSTONE,
            DepthsBlocks.PELAGITE_CLUSTER, PELAGITE);
    }
}
