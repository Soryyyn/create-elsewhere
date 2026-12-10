package io.github.soryyyn.sticky.charge;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A Mining Charge: placed facing the way it is looked at (by hand or by a Deployer), set off with redstone. After a
 * short fuse it clears exactly its {@link Shape} in front of it: every block there drops what a pickaxe would mine
 * from it, gathered at the middle of the shape, and nothing outside the shape (blocks, mobs, players, contraptions)
 * is touched. Fluids, bedrock and blocks TNT can't break (obsidian and the like) stay; other charges in the shape go
 * off after it.
 */
public class MiningChargeBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Ticks from redstone to the blast. */
    public static final int FUSE = 60;
    /** Ticks from being caught in another charge's shape to the blast. */
    public static final int CHAIN_FUSE = 8;
    /** Blocks at least this blast resistant stay, as they would under TNT (obsidian and the like). */
    private static final float TOO_TOUGH = 600;

    /** What a charge clears: a box in front of it, {@code across} blocks to either side of its middle line. */
    public enum Shape {
        /** 3x3, 16 deep. */
        TUNNEL(1, 16),
        /** 9x9, 1 deep. */
        LAYER(4, 1);

        public final int across;
        public final int depth;

        Shape(int across, int depth) {
            this.across = across;
            this.depth = depth;
        }

        /** The blocks a charge at pos facing that way clears, nearest first. */
        public List<BlockPos> cells(BlockPos pos, Direction facing) {
            Direction u = facing.getAxis() == Direction.Axis.Y ? Direction.EAST : Direction.UP;
            Direction v = facing.getAxis() == Direction.Axis.Y ? Direction.SOUTH : facing.getClockWise();
            List<BlockPos> cells = new ArrayList<>();
            for (int d = 1; d <= depth; d++)
                for (int a = -across; a <= across; a++)
                    for (int b = -across; b <= across; b++)
                        cells.add(pos.relative(facing, d).relative(u, a).relative(v, b));
            return cells;
        }

        /** The box round those blocks. */
        public AABB box(BlockPos pos, Direction facing) {
            List<BlockPos> cells = cells(pos, facing);
            return AABB.encapsulatingFullBlocks(cells.getFirst(), cells.getLast());
        }
    }

    private final Shape shape;

    public MiningChargeBlock(Shape shape, Properties properties) {
        super(properties);
        this.shape = shape;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    public Shape shape() {
        return shape;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        // it clears away from whoever placed it: into the wall looked at, or down into the floor
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(state.getBlock()) && level.hasNeighborSignal(pos))
            prime(level, pos, state, FUSE);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
        @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.hasNeighborSignal(pos))
            prime(level, pos, state, FUSE);
    }

    /** Lights the fuse, if it isn't already. */
    public static void prime(Level level, BlockPos pos, BlockState state, int fuse) {
        if (level.isClientSide() || state.getValue(LIT))
            return;
        level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), fuse);
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT))
            detonate(level, pos, state);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT))
            return;
        // the fuse burns at the back
        Direction back = state.getValue(FACING).getOpposite();
        Vec3 at = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(back.getUnitVec3i()).scale(0.55));
        level.addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, 0, 0.02, 0);
        if (random.nextInt(3) == 0)
            level.addParticle(ParticleTypes.FLAME, at.x, at.y, at.z, 0, 0.01, 0);
    }

    /** It blows: the charge is gone, its shape is cleared and what came out lies at the middle. */
    private void detonate(ServerLevel level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        level.removeBlock(pos, false);
        ItemStack pickaxe = new ItemStack(Items.NETHERITE_PICKAXE);
        List<ItemStack> drops = new ArrayList<>();
        for (BlockPos cell : shape.cells(pos, facing)) {
            BlockState there = level.getBlockState(cell);
            if (there.getBlock() instanceof MiningChargeBlock) {
                prime(level, cell, there, CHAIN_FUSE);
                continue;
            }
            if (!breaks(level, cell, there))
                continue;
            BlockEntity blockEntity = level.getBlockEntity(cell);
            drops.addAll(Block.getDrops(there, level, cell, blockEntity, null, pickaxe));
            there.spawnAfterBreak(level, cell, pickaxe, true);
            level.setBlock(cell, there.getFluidState().createLegacyBlock(), Block.UPDATE_ALL);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, there), cell.getX() + 0.5,
                cell.getY() + 0.5, cell.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.05);
        }
        AABB box = shape.box(pos, facing);
        Vec3 middle = box.getCenter();
        for (ItemStack stack : merge(drops)) {
            ItemEntity item = new ItemEntity(level, middle.x, middle.y - 0.25, middle.z, stack, 0, 0, 0);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 3,
            0.8f + level.getRandom().nextFloat() * 0.2f);
        // a puff every few blocks along the shape
        Vec3 start = Vec3.atCenterOf(pos.relative(facing)), end = Vec3.atCenterOf(pos.relative(facing, shape.depth));
        int puffs = Math.max(1, shape.depth / 4);
        for (int i = 0; i <= puffs; i++) {
            Vec3 at = start.lerp(end, i / (double) puffs);
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, shape == Shape.LAYER ? 5 : 1,
                shape.across, 0.2, shape.across, 0);
        }
    }

    /** Whether the blast takes this block: not air, fluid, bedrock, or anything TNT couldn't break. */
    private static boolean breaks(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.getBlock() instanceof LiquidBlock)
            return false;
        if (state.getDestroySpeed(level, pos) < 0)
            return false;
        return state.getBlock().getExplosionResistance() < TOO_TOUGH;
    }

    /** The drops as few stacks as they fit in. */
    private static List<ItemStack> merge(List<ItemStack> drops) {
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack drop : drops) {
            ItemStack left = drop.copy();
            for (ItemStack stack : merged) {
                if (left.isEmpty())
                    break;
                if (!ItemStack.isSameItemSameComponents(stack, left))
                    continue;
                int moved = Math.min(left.getCount(), stack.getMaxStackSize() - stack.getCount());
                stack.grow(moved);
                left.shrink(moved);
            }
            if (!left.isEmpty())
                merged.add(left);
        }
        return merged;
    }
}
