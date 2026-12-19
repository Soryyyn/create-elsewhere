package io.github.soryyyn.elsewhere.ruins.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import io.github.soryyyn.elsewhere.ruins.RuinsGround;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * A {@link BigRuin} in the world. It only stands where there is ground under its middle and round it, and all of it in the
 * biome.
 */
public class RuinStructure extends Structure {
    public static final MapCodec<RuinStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        settingsCodec(instance), BigRuin.CODEC.fieldOf("ruin").forGetter(structure -> structure.ruin))
        .apply(instance, RuinStructure::new));
    public static final StructureType<RuinStructure> TYPE = () -> CODEC;

    /** How uneven the ground may be, in blocks. */
    private static final int UNEVEN = 9;

    private final BigRuin ruin;

    public RuinStructure(StructureSettings settings, BigRuin ruin) {
        super(settings);
        this.ruin = ruin;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
        int middle = height(context, x, z), least = middle, most = middle;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int at = height(context, x + dx * ruin.footing, z + dz * ruin.footing);
                least = Math.min(least, at);
                most = Math.max(most, at);
            }
        if (least < RuinsGround.NONE_BELOW || most - least > UNEVEN)
            return Optional.empty();
        BlockPos origin = new BlockPos(x, (middle + most) / 2, z);
        RuinPiece piece = new RuinPiece(ruin, context.random().nextLong(), origin);
        if (!isInBiome(context, piece.getBoundingBox(), middle))
            return Optional.empty();
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(piece)));
    }

    /** The middles and corners of its sides, where they aren't past the edge of the island. */
    private static boolean isInBiome(GenerationContext context, BoundingBox box, int y) {
        for (int x : new int[]{box.minX(), box.getCenter().getX(), box.maxX()})
            for (int z : new int[]{box.minZ(), box.getCenter().getZ(), box.maxZ()}) {
                Holder<Biome> biome = context.biomeResolver().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y),
                    QuartPos.fromBlock(z));
                if (!context.validBiome().test(biome) && !biome.is(Biomes.SMALL_END_ISLANDS))
                    return false;
            }
        return true;
    }

    /** Whether a big ruin stands within some blocks of a place, 16 at most. */
    static boolean isNear(WorldGenLevel level, BlockPos pos, int within) {
        StructureManager structures = level.getLevel().structureManager();
        if (level instanceof WorldGenRegion region)
            structures = structures.forWorldGenRegion(region);
        // a chunk only knows the structures that reach into it
        for (int x : new int[]{pos.getX() - within, pos.getX() + within})
            for (int z : new int[]{pos.getZ() - within, pos.getZ() + within})
                if (structures.startsForStructure(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z),
                        structure -> structure instanceof RuinStructure).stream()
                    .anyMatch(start -> isWithin(start.getBoundingBox(), pos, within)))
                    return true;
        return false;
    }

    private static boolean isWithin(BoundingBox box, BlockPos pos, int within) {
        return pos.getX() >= box.minX() - within && pos.getX() <= box.maxX() + within && pos.getZ() >= box.minZ() - within
            && pos.getZ() <= box.maxZ() + within;
    }

    private static int height(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
            context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return TYPE;
    }
}
