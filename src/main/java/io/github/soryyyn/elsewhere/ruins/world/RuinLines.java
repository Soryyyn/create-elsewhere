package io.github.soryyyn.elsewhere.ruins.world;

import io.github.soryyyn.elsewhere.ruins.Accent;
import io.github.soryyyn.elsewhere.ruins.RuinsNoise;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jspecify.annotations.Nullable;

/** The lines in the ground that lead to the big ruins near a chunk: some from each, winding outward and fading. */
final class RuinLines {
    /** How far they go from the middle of a ruin, in blocks, and from where on they have gaps. */
    private static final int LONG = 88, WHOLE = 48;
    /** How far a chunk may look for structures while it gets its features. */
    private static final int CHUNKS = Math.min(8, LONG / 16 + 1);
    private static final int EACH = 5;
    private static final double HALF_WIDE = 0.75;

    private record Ruin(BlockPos middle, Accent accent, int seed) {
    }

    private final List<Ruin> ruins = new ArrayList<>();

    RuinLines(WorldGenLevel level, ChunkPos chunk) {
        for (int x = chunk.x() - CHUNKS; x <= chunk.x() + CHUNKS; x++)
            for (int z = chunk.z() - CHUNKS; z <= chunk.z() + CHUNKS; z++) {
                ChunkAccess other = level.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS);
                for (StructureStart start : other.getAllStarts().values())
                    if (start.isValid() && start.getPieces().getFirst() instanceof RuinPiece piece)
                        ruins.add(new Ruin(piece.origin(), piece.accent(), Mth.murmurHash3Mixer(piece.origin().hashCode())));
            }
    }

    /** The colour of the line at a place; null if there is none. */
    @Nullable Accent at(int x, int z) {
        for (Ruin ruin : ruins) {
            double dx = x - ruin.middle.getX(), dz = z - ruin.middle.getZ(), far = Math.hypot(dx, dz);
            if (far > LONG || far > WHOLE && RuinsNoise.hash(x, z, ruin.seed) < (far - WHOLE) / (LONG - WHOLE))
                continue;
            double turn = Mth.atan2(dz, dx);
            for (int i = 0; i < EACH; i++) {
                double line = (i + 0.5 * RuinsNoise.hash(i, 0, ruin.seed)) / EACH * Mth.TWO_PI
                    + (RuinsNoise.smooth(far / 17, i * 9, ruin.seed) - 0.5) * 1.1;
                double aside = Math.IEEEremainder(turn - line, Mth.TWO_PI) * far;
                if (Math.abs(aside) < HALF_WIDE)
                    return ruin.accent;
            }
        }
        return null;
    }
}
