package io.github.soryyyn.elsewhere.end.world;

import io.github.soryyyn.elsewhere.end.EndLand;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Something that stands on the turf of an End biome, drawn as a {@link Blueprint}. */
abstract class DrawnFeature implements Feature {
    /** A feature may reach this far from the chunk it is placed in. */
    private static final int REACH = 15;

    /** How much the ground may rise or fall 4 blocks away. */
    private final int uneven;

    DrawnFeature(int uneven) {
        this.uneven = uneven;
    }

    abstract void draw(Blueprint plan, EndLand land);

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, origin).below();
        EndLand land = EndLand.of(level.getBiome(ground));
        if (land == null || !level.getBlockState(ground).is(land.blocks.turf()) || FallenWellStructure.isNear(level, ground, 3))
            return false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int high = level.getHeight(Heightmap.Types.WORLD_SURFACE, ground.relative(side, 4)) - 1;
            if (Math.abs(high - ground.getY()) > uneven)
                return false;
        }
        Blueprint plan = new Blueprint(random, land.blocks);
        draw(plan, land);
        plan.turned(Rotation.getRandom(random)).build(level, ground, new BoundingBox(ground).inflatedBy(REACH, 64, REACH),
            (pos, state) -> {
            });
        return true;
    }
}
