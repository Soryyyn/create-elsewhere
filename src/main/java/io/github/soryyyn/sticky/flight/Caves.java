package io.github.soryyyn.sticky.flight;

import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Caves, where only Sculk bees fly: places in a dimension with a sky that have at least {@value #CEILING_BLOCKS} blocks
 * of natural ground ({@code create_sticky:cave_ceiling}: stone, earth, sand, ores) somewhere above them. A house on the
 * surface isn't one (its roof isn't ground), a base dug into a hill or deep down is. The Nether and the End have no
 * caves: their own bees fly there.
 */
public final class Caves {
    public static final TagKey<Block> CEILING = TagKey.create(Registries.BLOCK, CreateSticky.asResource("cave_ceiling"));
    public static final int CEILING_BLOCKS = 4;

    private Caves() {
    }

    /** Whether {@code pos} in {@code dimension} is in a cave; for a place that isn't loaded, what its hive last saw. */
    public static boolean isCave(MinecraftServer server, ResourceKey<Level> dimension, Vec3 pos) {
        ServerLevel level = server.getLevel(dimension);
        if (level == null || !level.dimensionType().hasSkyLight())
            return false;
        BlockPos at = BlockPos.containing(pos);
        if (!level.isLoaded(at))
            return HiveDirectory.get(server).caveNear(dimension, pos);
        return isCave(level, at);
    }

    /** Whether the loaded {@code pos} is in a cave. */
    public static boolean isCave(ServerLevel level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight())
            return false;
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ());
        BlockPos.MutableBlockPos at = pos.mutable();
        int ground = 0;
        for (int y = pos.getY() + 1; y < surface && ground < CEILING_BLOCKS; y++)
            if (level.getBlockState(at.setY(y)).is(CEILING))
                ground++;
        return ground >= CEILING_BLOCKS;
    }
}
