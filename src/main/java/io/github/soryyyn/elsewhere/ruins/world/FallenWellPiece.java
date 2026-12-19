package io.github.soryyyn.elsewhere.ruins.world;

import io.github.soryyyn.elsewhere.CreateElsewhere;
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

/** The whole of a {@link FallenWell}. Only its seed is saved: it is drawn from it again when it is loaded. */
public class FallenWellPiece extends StructurePiece {
    public static final StructurePieceType TYPE = (StructurePieceType.ContextlessType) FallenWellPiece::new;
    public static final ResourceKey<LootTable> LOOT =
        ResourceKey.create(Registries.LOOT_TABLE, CreateElsewhere.asResource("chests/fallen_well"));

    /** How far from its middle all of the ground is overgrown, and how far some of it. */
    private static final int WHOLE = 13, FAR = 21;

    private final long seed;
    private final BlockPos origin;
    private final Blueprint blueprint;

    FallenWellPiece(long seed, BlockPos origin) {
        this(seed, origin, FallenWell.draw(seed));
    }

    private FallenWellPiece(long seed, BlockPos origin, Blueprint blueprint) {
        super(TYPE, 0, BoundingBox.encapsulating(blueprint.box(origin), new BoundingBox(origin).inflatedBy(FAR, 0, FAR)));
        this.seed = seed;
        this.origin = origin;
        this.blueprint = blueprint;
    }

    private FallenWellPiece(CompoundTag tag) {
        super(TYPE, tag);
        seed = tag.getLongOr("Seed", 0);
        origin = tag.read("Origin", BlockPos.CODEC).orElse(BlockPos.ZERO);
        blueprint = FallenWell.draw(seed);
    }

    /** Whether they put the same blocks into the world. */
    public boolean isSame(FallenWellPiece other) {
        return origin.equals(other.origin) && blueprint.isSame(other.blueprint);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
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
        Overgrowth.grow(level, random, origin, WHOLE, FAR, chunk);
    }
}
