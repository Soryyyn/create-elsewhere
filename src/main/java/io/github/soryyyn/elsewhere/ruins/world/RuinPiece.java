package io.github.soryyyn.elsewhere.ruins.world;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ruins.Accent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.storage.loot.LootTable;

/** The whole of a {@link BigRuin}. Only its seed is saved: it is drawn from it again when it is loaded. */
public class RuinPiece extends StructurePiece {
    public static final StructurePieceType TYPE = (StructurePieceType.ContextlessType) RuinPiece::new;
    public static final ResourceKey<LootTable> LOOT =
        ResourceKey.create(Registries.LOOT_TABLE, CreateElsewhere.asResource("chests/the_ruins"));

    private final BigRuin ruin;
    private final long seed;
    private final BlockPos origin;
    private final Blueprint blueprint;

    RuinPiece(BigRuin ruin, long seed, BlockPos origin) {
        this(ruin, seed, origin, ruin.draw(seed));
    }

    private RuinPiece(BigRuin ruin, long seed, BlockPos origin, Blueprint blueprint) {
        super(TYPE, 0, blueprint.box(origin));
        this.ruin = ruin;
        this.seed = seed;
        this.origin = origin;
        this.blueprint = blueprint;
    }

    private RuinPiece(CompoundTag tag) {
        super(TYPE, tag);
        ruin = tag.read("Ruin", BigRuin.CODEC).orElse(BigRuin.WELL);
        seed = tag.getLongOr("Seed", 0);
        origin = tag.read("Origin", BlockPos.CODEC).orElse(BlockPos.ZERO);
        blueprint = ruin.draw(seed);
    }

    BlockPos origin() {
        return origin;
    }

    Accent accent() {
        return ruin.accent;
    }

    /** Whether they put the same blocks into the world. */
    public boolean isSame(RuinPiece other) {
        return origin.equals(other.origin) && blueprint.isSame(other.blueprint);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.store("Ruin", BigRuin.CODEC, ruin);
        tag.putLong("Seed", seed);
        tag.store("Origin", BlockPos.CODEC, origin);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
        BoundingBox chunk, ChunkPos chunkPos, BlockPos reference) {
        blueprint.build(level, origin, chunk, (pos, state) -> {
            if (state.is(Blocks.CHEST))
                RandomizableContainer.setBlockEntityLootTable(level, random, pos, LOOT);
        });
    }
}
