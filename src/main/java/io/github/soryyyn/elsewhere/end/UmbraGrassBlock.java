package io.github.soryyyn.elsewhere.end;

import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;

/**
 * End stone with grass on top, built like vanilla's nylium: covered by a block that lets no light through its top, a
 * random tick turns it back to End stone. Bone meal spreads it: on End stone next to it (BoneMealUmbraGrassMixin), or
 * on the grass itself, which turns one End stone around it. Without silk touch it drops End stone (its loot table).
 */
public class UmbraGrassBlock extends Block implements BonemealableBlock {
    public UmbraGrassBlock(Properties properties) {
        super(properties);
    }

    /** Whether grass lives at {@code pos}: the block above lets light through its bottom, as for nylium. */
    public static boolean canBeGrass(BlockState state, LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return LightEngine.getLightDampeningInto(state, above, Direction.UP, above.getLightDampening()) < 15;
    }

    /** Whether {@code pos} is End stone that bone meal can turn: open on top and Umbra Grass in the 3x3x3 around. */
    public static boolean canSpreadTo(LevelReader level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(Blocks.END_STONE) && level.getBlockState(pos.above()).propagatesSkylightDown()
            && level.findBlocksIn(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))
                .filterState(around -> around.is(ElsewhereBlocks.UMBRA_GRASS)).anyMatched();
    }

    public static void spread(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, ElsewhereBlocks.UMBRA_GRASS.defaultBlockState());
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canBeGrass(state, level, pos))
            level.setBlockAndUpdate(pos, Blocks.END_STONE.defaultBlockState());
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return !spreadable(level, pos).isEmpty();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state,
        BonemealSource source) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state,
        BonemealSource source) {
        List<BlockPos> targets = spreadable(level, pos);
        if (!targets.isEmpty())
            spread(level, targets.get(random.nextInt(targets.size())));
    }

    /** The End stone in the 3x3x3 around {@code pos} the grass can spread to. */
    private static List<BlockPos> spreadable(LevelReader level, BlockPos pos) {
        return BlockPos.betweenClosedStream(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))
            .filter(around -> canSpreadTo(level, around)).map(BlockPos::immutable).toList();
    }

    @Override
    public Type getType() {
        return Type.NEIGHBOR_SPREADER;
    }
}
