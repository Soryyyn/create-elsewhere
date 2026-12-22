package io.github.soryyyn.elsewhere.fluid;

import com.google.common.collect.Maps;
import com.zurrtum.create.infrastructure.fluids.FlowableFluid;
import com.zurrtum.create.infrastructure.fluids.FluidBlock;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Unstable Matter falls upward, in every dimension: vanilla's fluid spread (FlowingFluid) mirrored, so it flows up where water
 * flows down and pools against a ceiling. With open sky above (nothing solid up to the top of the world) it flows up the
 * same way, but each block of it only lasts a few seconds ({@link UnstableMatterBlock}). A pool under a roof doesn't spread out
 * into open sky: it would feed that forever. Entities go through it as through air: it is not in the water tag, which is what
 * makes them swim, drown or drift. Like Create Fly's FluidEntry, a still and a flowing fluid share one block and one
 * bucket.
 */
public abstract class UnstableMatterFluid extends FlowableFluid {
    /** Whether {@code fluid} is Unstable Matter, which floats: in the world and drawn in tanks and spouts. */
    public static boolean floats(@Nullable Fluid fluid) {
        return fluid instanceof UnstableMatterFluid;
    }

    @Nullable FluidBlock block;
    @Nullable BucketItem bucket;
    UnstableMatterFluid still;
    UnstableMatterFluid flowing;

    @Override
    public Item getBucket() {
        return bucket != null ? bucket : Items.AIR;
    }

    @Override
    public BlockState createLegacyBlock(FluidState state) {
        return block == null ? Blocks.AIR.defaultBlockState()
            : block.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    @Override
    public boolean isSame(Fluid fluid) {
        return fluid == still || fluid == flowing;
    }

    @Override
    public Fluid getFlowing() {
        return flowing;
    }

    @Override
    public Fluid getSource() {
        return still;
    }

    /** Nothing solid above it, up to the top of the world. */
    public static boolean openSky(BlockGetter level, BlockPos pos) {
        if (!(level instanceof ServerLevel server))
            return false;
        return server.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) <= pos.getY();
    }

    @Override
    public void tick(ServerLevel level, BlockPos pos, BlockState blockState, FluidState fluidState) {
        if (openSky(level, pos)) {
            // its timer takes it away, not a lost supply
            if (blockState.getBlock() instanceof UnstableMatterBlock unstableMatter)
                unstableMatter.roofGone(level, pos);
            spread(level, pos, blockState, fluidState);
            return;
        }
        super.tick(level, pos, blockState, fluidState);
    }

    @Override
    protected boolean isRandomlyTicking() {
        return true;
    }

    /** Finds out about a roof taken off far above, which doesn't update the Unstable Matter under it. */
    @Override
    protected void randomTick(ServerLevel level, BlockPos pos, FluidState fluidState, RandomSource random) {
        if (openSky(level, pos) && level.getBlockState(pos).getBlock() instanceof UnstableMatterBlock unstableMatter)
            unstableMatter.roofGone(level, pos);
    }

    /** Nothing: water would put out a burning entity here. */
    @Override
    protected void entityInside(Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects) {
    }

    /** What a bucket aims at: it hangs from the top of its block, as it is drawn. */
    @Override
    public VoxelShape getShape(FluidState state, BlockGetter level, BlockPos pos) {
        return Shapes.box(0, surface(level, pos, state), 0, 1, 1, 1);
    }

    /** How high in its block the underside of the Unstable Matter at {@code pos} is: 0 with more Unstable Matter below. */
    public static float surface(BlockGetter level, BlockPos pos, FluidState state) {
        return floats(level.getFluidState(pos.below()).getType()) ? 0 : 1 - state.getOwnHeight();
    }

    /**
     * The underside of a pool: now and then a speck rises into it or a drip comes out, seldom an arc. The game calls this
     * for random blocks near the player, 2 to 4 times a second for each.
     */
    @Override
    public void animateTick(Level level, BlockPos pos, FluidState state, RandomSource random) {
        boolean speck = random.nextInt(10) == 0, drip = random.nextInt(650) == 0, arc = random.nextInt(3000) == 0;
        if (!speck && !drip && !arc || !isUnderside(level, pos) || !underRoof(level, pos))
            return;
        double x = pos.getX() + random.nextDouble(), z = pos.getZ() + random.nextDouble();
        double y = pos.getY() + surface(level, pos, state);
        if (speck)
            level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_RISE, x, y - 0.1 - random.nextDouble() * 0.5, z, 0, 0.014, 0);
        if (drip)
            level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_DRIP, x, y, z, 0, 0, 0);
        Vec3 across = arc ? arcAcross(level, new Vec3(x, y, z), random) : null;
        if (across != null)
            level.addParticle(ElsewhereParticleTypes.UNSTABLE_MATTER_ARC, x, y, z, across.x, -0.7 - random.nextDouble() * 0.2,
                across.z);
    }

    /** Where an arc that leaves a pool at {@code from} comes down in the same pool, seen from there; null if it can't. */
    public static @Nullable Vec3 arcAcross(Level level, Vec3 from, RandomSource random) {
        for (int tries = 0; tries < 6; tries++) {
            Vec3 across = new Vec3(1.2 + random.nextDouble(), 0, 0)
                .yRot((float) (random.nextDouble() * Math.PI * 2));
            if (isUnderside(level, across(from, across.scale(0.5))) && isUnderside(level, across(from, across)))
                return across.add(0, rise(level, from, across), 0);
        }
        return null;
    }

    /** How much higher a pool's underside is at {@code across} than at {@code from}: flowing Unstable Matter slopes. */
    public static double rise(BlockGetter level, Vec3 from, Vec3 across) {
        BlockPos pos = across(from, across);
        return pos.getY() + surface(level, pos, level.getFluidState(pos)) - from.y;
    }

    private static BlockPos across(Vec3 from, Vec3 across) {
        return BlockPos.containing(from.x + across.x, from.y + 0.01, from.z + across.z);
    }

    private static boolean isUnderside(Level level, BlockPos pos) {
        return floats(level.getFluidState(pos).getType()) && level.getBlockState(pos.below()).isAir();
    }

    /** Whether the Unstable Matter at {@code pos} reaches up to a roof. {@link #openSky} only knows on the server. */
    private static boolean underRoof(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos above = pos.mutable().move(Direction.UP);
        while (floats(level.getFluidState(above).getType()))
            above.move(Direction.UP);
        return level.getBlockState(above).isSolid();
    }

    // vanilla's spread, upside down

    @Override
    protected void spread(ServerLevel level, BlockPos pos, BlockState state, FluidState fluidState) {
        if (fluidState.isEmpty())
            return;
        BlockPos abovePos = pos.above();
        BlockState aboveState = level.getBlockState(abovePos);
        FluidState aboveFluid = aboveState.getFluidState();
        if (canMaybePassThrough(level, pos, state, Direction.UP, abovePos, aboveState, aboveFluid)) {
            FluidState newAbove = getNewLiquid(level, abovePos, aboveState);
            Fluid newAboveType = newAbove.getType();
            if (aboveFluid.canBeReplacedWith(level, abovePos, newAboveType, Direction.UP)
                && canHoldSpecificFluid(level, abovePos, aboveState, newAboveType)) {
                spreadTo(level, abovePos, aboveState, Direction.UP, newAbove);
                if (sourceNeighborCount(level, pos) >= 3)
                    spreadToSides(level, pos, fluidState, state);
                return;
            }
        }
        if (fluidState.isSource() || !isHole(level, pos, state, abovePos, aboveState))
            spreadToSides(level, pos, fluidState, state);
    }

    private void spreadToSides(ServerLevel level, BlockPos pos, FluidState fluidState, BlockState state) {
        int neighbor = fluidState.getAmount() - getDropOff(level);
        if (fluidState.getValue(FALLING))
            neighbor = 7;
        if (neighbor <= 0)
            return;
        for (Map.Entry<Direction, FluidState> entry : getSpread(level, pos, state).entrySet()) {
            BlockPos neighborPos = pos.relative(entry.getKey());
            spreadTo(level, neighborPos, level.getBlockState(neighborPos), entry.getKey(), entry.getValue());
        }
    }

    @Override
    protected FluidState getNewLiquid(ServerLevel level, BlockPos pos, BlockState state) {
        int highestNeighbor = 0;
        int neighbourSources = 0;
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos relative = mutable.setWithOffset(pos, direction);
            BlockState blockState = level.getBlockState(relative);
            FluidState fluid = blockState.getFluidState();
            if (fluid.getType().isSame(this) && canPassThroughWall(direction, level, pos, state, relative, blockState)) {
                if (fluid.isSource())
                    neighbourSources++;
                highestNeighbor = Math.max(highestNeighbor, fluid.getAmount());
            }
        }
        if (neighbourSources >= 2 && canConvertToSource(level)) {
            BlockState aboveState = level.getBlockState(mutable.setWithOffset(pos, Direction.UP));
            if (aboveState.isSolid() || isSourceOfThis(aboveState.getFluidState()))
                return getSource(false);
        }
        BlockPos belowPos = mutable.setWithOffset(pos, Direction.DOWN);
        BlockState belowState = level.getBlockState(belowPos);
        FluidState belowFluid = belowState.getFluidState();
        if (!belowFluid.isEmpty() && belowFluid.getType().isSame(this)
            && canPassThroughWall(Direction.DOWN, level, pos, state, belowPos, belowState))
            return getFlowing(8, true);
        int amount = highestNeighbor - getDropOff(level);
        return amount <= 0 ? Fluids.EMPTY.defaultFluidState() : getFlowing(amount, false);
    }

    @Override
    protected Map<Direction, FluidState> getSpread(ServerLevel level, BlockPos pos, BlockState state) {
        int lowest = 1000;
        boolean roofed = !openSky(level, pos);
        Map<Direction, FluidState> result = Maps.newEnumMap(Direction.class);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos testPos = pos.relative(direction);
            BlockState testState = level.getBlockState(testPos);
            FluidState testFluid = testState.getFluidState();
            if (roofed && openSky(level, testPos)
                || !canMaybePassThrough(level, pos, state, direction, testPos, testState, testFluid))
                continue;
            FluidState newFluid = getNewLiquid(level, testPos, testState);
            if (!canHoldSpecificFluid(level, testPos, testState, newFluid.getType()))
                continue;
            int distance = isHoleAt(level, testPos) ? 0
                : slopeDistance(level, testPos, 1, direction.getOpposite(), testState);
            if (distance < lowest)
                result.clear();
            if (distance <= lowest) {
                if (testFluid.canBeReplacedWith(level, testPos, newFluid.getType(), direction))
                    result.put(direction, newFluid);
                lowest = distance;
            }
        }
        return result;
    }

    /** How far, sideways, the nearest way up is (vanilla looks for the nearest way down). */
    private int slopeDistance(ServerLevel level, BlockPos pos, int pass, Direction from, BlockState state) {
        int lowest = 1000;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (direction == from)
                continue;
            BlockPos testPos = pos.relative(direction);
            BlockState testState = level.getBlockState(testPos);
            if (openSky(level, testPos)
                || !canMaybePassThrough(level, pos, state, direction, testPos, testState, testState.getFluidState())
                || !canHoldSpecificFluid(level, testPos, testState, getFlowing()))
                continue;
            if (isHoleAt(level, testPos))
                return pass;
            if (pass < getSlopeFindDistance(level))
                lowest = Math.min(lowest, slopeDistance(level, testPos, pass + 1, direction.getOpposite(), testState));
        }
        return lowest;
    }

    private boolean isHoleAt(BlockGetter level, BlockPos pos) {
        return isHole(level, pos, level.getBlockState(pos), pos.above(), level.getBlockState(pos.above()));
    }

    /** Whether Unstable Matter can rise from {@code pos} into {@code abovePos}. */
    private boolean isHole(BlockGetter level, BlockPos pos, BlockState state, BlockPos abovePos, BlockState aboveState) {
        if (!canPassThroughWall(Direction.UP, level, pos, state, abovePos, aboveState))
            return false;
        return aboveState.getFluidState().getType().isSame(this)
            || canHoldAnyFluid(aboveState) && canHoldSpecificFluid(level, abovePos, aboveState, getFlowing());
    }

    private boolean canMaybePassThrough(BlockGetter level, BlockPos pos, BlockState state, Direction direction,
        BlockPos testPos, BlockState testState, FluidState testFluid) {
        return !isSourceOfThis(testFluid) && canHoldAnyFluid(testState)
            && canPassThroughWall(direction, level, pos, state, testPos, testState);
    }

    private boolean isSourceOfThis(FluidState state) {
        return state.getType().isSame(this) && state.isSource();
    }

    private int sourceNeighborCount(BlockGetter level, BlockPos pos) {
        int count = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL)
            if (isSourceOfThis(level.getFluidState(pos.relative(direction))))
                count++;
        return count;
    }

    private static boolean canPassThroughWall(Direction direction, BlockGetter level, BlockPos pos, BlockState state,
        BlockPos targetPos, BlockState targetState) {
        VoxelShape target = targetState.getCollisionShape(level, targetPos);
        if (target == Shapes.block())
            return false;
        VoxelShape source = state.getCollisionShape(level, pos);
        if (source == Shapes.block())
            return false;
        if (source == Shapes.empty() && target == Shapes.empty())
            return true;
        return !Shapes.mergedFaceOccludes(source, target, direction);
    }

    /** Vanilla's check, plus Unstable Matter's own block: water and lava are in {@code washed_away_by_fluids}, Unstable Matter is not. */
    private boolean canHoldAnyFluid(BlockState state) {
        return state.getBlock() instanceof LiquidBlockContainer || state.is(BlockTags.WASHED_AWAY_BY_FLUIDS)
            || state.getFluidState().getType().isSame(this);
    }

    private static boolean canHoldSpecificFluid(BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return !(state.getBlock() instanceof LiquidBlockContainer container)
            || container.canPlaceLiquid(null, level, pos, state, fluid);
    }

    static final class Still extends UnstableMatterFluid {
        @Override
        public int getAmount(FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(FluidState state) {
            return true;
        }
    }

    static final class Flowing extends UnstableMatterFluid {
        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(FluidState state) {
            return false;
        }
    }

    /** A still and a flowing Unstable Matter that know each other. */
    static UnstableMatterFluid[] pair() {
        Still still = new Still();
        Flowing flowing = new Flowing();
        for (UnstableMatterFluid fluid : new UnstableMatterFluid[] {still, flowing}) {
            fluid.still = still;
            fluid.flowing = flowing;
        }
        return new UnstableMatterFluid[] {still, flowing};
    }
}
