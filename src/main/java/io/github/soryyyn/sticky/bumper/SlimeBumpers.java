package io.github.soryyyn.sticky.bumper;

import com.zurrtum.create.catnip.math.AngleHelper;
import com.zurrtum.create.catnip.math.VecHelper;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.Contraption;
import com.zurrtum.create.content.contraptions.TranslatingContraption;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where contraptions meet Slime Bumpers. A contraption moving in a line (piston, pulley, gantry) bounces when it runs
 * into a bumper's pad; one swinging on a bearing bounces when one of its blocks swings into a pad, moving against it.
 * Bouncing makes its machine drive it the other way. Coming back, it also turns at the end of its run (a piston fully
 * in, a pulley at the top, the end of a gantry shaft), so one bumper is enough for endless back and forth.
 */
public final class SlimeBumpers {
    /** The bumpers loaded in each level, for bearings to look for. */
    private static final Map<Level, Set<BlockPos>> PLACED = Collections.synchronizedMap(new WeakHashMap<>());
    /** How often a bumper sounds and squishes at most, in ticks. */
    private static final int BOUNCE_COOLDOWN = 4;
    /** How far a swinging block may move between two looks, in blocks. */
    private static final double SWEEP_STEP = 0.4;

    private SlimeBumpers() {
    }

    static void add(@Nullable Level level, BlockPos pos) {
        if (level != null)
            PLACED.computeIfAbsent(level, l -> ConcurrentHashMap.newKeySet()).add(pos.immutable());
    }

    static void remove(@Nullable Level level, BlockPos pos) {
        if (level == null)
            return;
        Set<BlockPos> placed = PLACED.get(level);
        if (placed != null)
            placed.remove(pos);
    }

    /** The bumpers loaded within the box. */
    private static List<BlockPos> within(Level level, AABB box) {
        Set<BlockPos> placed = PLACED.get(level);
        List<BlockPos> found = new ArrayList<>();
        if (placed == null)
            return found;
        for (BlockPos pos : placed)
            if (box.contains(Vec3.atCenterOf(pos)) && isBumper(level.getBlockState(pos)))
                found.add(pos);
        return found;
    }

    public static boolean isBumper(BlockState state) {
        return state.getBlock() instanceof SlimeBumperBlock;
    }

    /**
     * The bumper whose pad a contraption moving in a line is running into, found the way Create finds the blocks it
     * collides with: the cells just ahead of its leading blocks.
     */
    public static @Nullable BlockPos ahead(AbstractContraptionEntity entity) {
        Vec3 motion = entity.getDeltaMovement();
        if (motion.equals(Vec3.ZERO) || !(entity.getContraption() instanceof TranslatingContraption contraption))
            return null;
        Level level = entity.level();
        Direction direction = Direction.getApproximateNearest(motion.x, motion.y, motion.z);
        BlockPos grid = BlockPos.containing(entity.position());
        if (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE)
            grid = grid.relative(direction);
        for (BlockPos collider : contraption.getOrCreateColliders(level, direction)) {
            BlockPos at = collider.offset(grid);
            BlockState state = level.getBlockState(at);
            if (isBumper(state) && state.getValue(SlimeBumperBlock.FACING) == direction.getOpposite())
                return at;
        }
        return null;
    }

    /**
     * The bumper a contraption swinging round the axis from one angle to the next swings into, if any: a block that
     * enters a bumper's cell on the way, moving into its pad. Blocks swinging past its back or sides go through, as
     * bearing contraptions go through any block.
     */
    public static @Nullable BlockPos swept(AbstractContraptionEntity entity, Direction.Axis axis, float from, float to) {
        Contraption contraption = entity.getContraption();
        if (contraption == null || contraption.bounds == null)
            return null;
        Level level = entity.level();
        Vec3 centre = entity.getAnchorVec().add(0.5, 0.5, 0.5);
        AABB local = contraption.bounds;
        double reach = 0;
        for (double x : new double[] {local.minX, local.maxX})
            for (double y : new double[] {local.minY, local.maxY})
                for (double z : new double[] {local.minZ, local.maxZ})
                    reach = Math.max(reach, Math.sqrt(x * x + y * y + z * z));
        List<BlockPos> near = within(level, new AABB(centre, centre).inflate(reach + 1));
        if (near.isEmpty())
            return null;
        Set<BlockPos> bumpers = new HashSet<>(near);
        float turn = AngleHelper.getShortestAngleDiff(from, to);
        int steps = Math.max(1, Mth.ceil(reach * Math.abs(turn) * Mth.DEG_TO_RAD / SWEEP_STEP));
        for (BlockPos block : contraption.getBlocks().keySet()) {
            Vec3 offset = Vec3.atLowerCornerOf(block);
            Vec3 before = centre.add(VecHelper.rotate(offset, from, axis));
            BlockPos start = BlockPos.containing(before);
            for (int i = 1; i <= steps; i++) {
                Vec3 at = centre.add(VecHelper.rotate(offset, from + turn * i / steps, axis));
                BlockPos cell = BlockPos.containing(at);
                if (!cell.equals(start) && bumpers.contains(cell) && intoPad(level.getBlockState(cell), at.subtract(before)))
                    return cell;
                before = at;
            }
        }
        return null;
    }

    /** Whether something moving this way runs into the bumper's pad rather than past its back or sides. */
    private static boolean intoPad(BlockState bumper, Vec3 motion) {
        Vec3 pad = Vec3.atLowerCornerOf(bumper.getValue(SlimeBumperBlock.FACING).getUnitVec3i());
        return motion.dot(pad) < -0.3 * motion.length();
    }

    /** The bumper at pos was bounced off: it squishes and boings, a few times a second at most. */
    public static void bounce(Level level, BlockPos pos) {
        if (level.isClientSide() || !(level.getBlockEntity(pos) instanceof SlimeBumperBlockEntity bumper))
            return;
        long now = level.getGameTime();
        if (now - bumper.lastBounce < BOUNCE_COOLDOWN)
            return;
        bumper.lastBounce = now;
        level.blockEvent(pos, bumper.getBlockState().getBlock(), SlimeBumperBlockEntity.SQUISH_EVENT, 0);
        level.playSound(null, pos, SoundEvents.SLIME_JUMP, SoundSource.BLOCKS, 0.8f,
            0.9f + level.getRandom().nextFloat() * 0.2f);
    }
}
