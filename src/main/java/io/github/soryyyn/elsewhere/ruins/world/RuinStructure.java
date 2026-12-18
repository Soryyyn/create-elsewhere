package io.github.soryyyn.elsewhere.ruins.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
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

    /** How uneven the ground may be, in blocks. Where there is none, its height is below that of any island. */
    private static final int UNEVEN = 9, NO_GROUND = 20;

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
        if (least < NO_GROUND || most - least > UNEVEN || !isInBiome(context, x, middle, z))
            return Optional.empty();
        BlockPos origin = new BlockPos(x, (middle + most) / 2, z);
        return Optional.of(new GenerationStub(origin,
            builder -> builder.addPiece(new RuinPiece(ruin, context.random().nextLong(), origin))));
    }

    /** Or past the edge of the island. */
    private boolean isInBiome(GenerationContext context, int x, int y, int z) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Holder<Biome> biome = context.biomeResolver().getNoiseBiome(QuartPos.fromBlock(x + side.getStepX() * ruin.reach),
                QuartPos.fromBlock(y), QuartPos.fromBlock(z + side.getStepZ() * ruin.reach));
            if (!context.validBiome().test(biome) && !biome.is(Biomes.SMALL_END_ISLANDS))
                return false;
        }
        return true;
    }

    /** Whether a big ruin stands within some blocks of a place. */
    static boolean isNear(WorldGenLevel level, BlockPos pos, int within) {
        StructureManager structures = level.getLevel().structureManager();
        if (level instanceof WorldGenRegion region)
            structures = structures.forWorldGenRegion(region);
        return structures.startsForStructure(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ()), structure -> structure instanceof RuinStructure).stream()
            .anyMatch(start -> start.getBoundingBox().inflatedBy(within).isInside(pos.atY(start.getBoundingBox().minY())));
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
