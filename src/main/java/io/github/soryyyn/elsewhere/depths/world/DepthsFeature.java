package io.github.soryyyn.elsewhere.depths.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/** All that hangs and drifts under the End, a chunk at a time. */
public class DepthsFeature implements Feature {
    public static final MapCodec<DepthsFeature> CODEC = MapCodec.unit(DepthsFeature::new);

    @Override
    public MapCodec<? extends Feature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        Pen pen = new Pen(level, origin);
        Stacks.draw(pen);
        Boulders.draw(pen, random);
        Underside underside = new Underside(pen, random);
        underside.draw();
        Ruins.draw(pen);
        Plumbwoods.old(pen, underside, random);
        Moorings.draw(pen, underside, random);
        Huts.draw(pen, underside, random);
        Crystals.draw(pen, underside);
        return true;
    }
}
