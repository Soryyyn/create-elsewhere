package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A stretch of vacuum line in the void, from one piece that is held to the next. A collar holds the piece it is on, and so does a machine
 * or an open end, and the edge of the void. Where two of those are more than {@link ElsewhereConfig#COLLARS_APART} pieces apart, the
 * piece furthest from them creaks for a while and then caves in.
 */
final class Stretch {
    /** Ticks between two looks at a stretch. */
    static final int LOOKS = 20;
    private static final int MOST = 4096;

    private Stretch() {
    }

    /** Looks at the stretch that this piece is part of, for all of its pieces at once. */
    static void look(ServerLevel level, VacuumLineBlockEntity from) {
        if (isHeld(level, from.getBlockPos())) {
            from.looked(0);
            return;
        }
        List<BlockPos> pieces = new ArrayList<>(List.of(from.getBlockPos()));
        Map<BlockPos, Integer> away = new HashMap<>();
        away.put(from.getBlockPos(), 0);
        Deque<BlockPos> next = new ArrayDeque<>();
        for (int i = 0; i < pieces.size() && pieces.size() < MOST; i++) {
            BlockPos piece = pieces.get(i);
            boolean beside = false;
            for (Direction side : Direction.values()) {
                BlockPos there = piece.relative(side);
                if (!VacuumLineBlock.joins(level, piece, side) || away.containsKey(there))
                    continue;
                if (isHeld(level, there))
                    beside = true;
                else {
                    away.put(there, 0);
                    pieces.add(there);
                }
            }
            if (beside) {
                away.put(piece, 1);
                next.add(piece);
            }
        }
        while (!next.isEmpty()) {
            BlockPos piece = next.poll();
            for (Direction side : Direction.values()) {
                BlockPos there = piece.relative(side);
                if (VacuumLineBlock.joins(level, piece, side) && away.getOrDefault(there, 1) == 0) {
                    away.put(there, away.get(piece) + 1);
                    next.add(there);
                }
            }
        }
        strain(level, pieces, away);
    }

    private static void strain(ServerLevel level, List<BlockPos> pieces, Map<BlockPos, Integer> away) {
        BlockPos weakest = pieces.getFirst();
        float strain = 0;
        for (BlockPos piece : pieces) {
            int further = away.get(piece) - away.get(weakest);
            if (further > 0 || further == 0 && piece.compareTo(weakest) < 0)
                weakest = piece;
            if (level.getBlockEntity(piece) instanceof VacuumLineBlockEntity line)
                strain = Math.max(strain, line.strain());
        }
        // a ring that nothing holds has no piece that is nearest
        int furthest = away.get(weakest) == 0 ? pieces.size() : away.get(weakest);
        strain = furthest * 2 > ElsewhereConfig.COLLARS_APART ? strain + (float) LOOKS / ElsewhereConfig.LINE_CREAK_TICKS : 0;
        for (BlockPos piece : pieces)
            if (level.getBlockEntity(piece) instanceof VacuumLineBlockEntity line)
                line.looked(piece.equals(weakest) ? strain : 0);
        if (strain >= 1)
            caveIn(level, weakest);
        else if (strain > 0)
            creak(level, weakest, strain);
    }

    private static boolean isHeld(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!Pressure.inVoid(level, pos.getY()) || VacuumLineBlock.collar(state).holds(level, pos.getY()))
            return true;
        for (Direction side : Direction.values())
            if (VacuumLineBlock.isOpenAt(state, side) && !VacuumLineBlock.joins(level, pos, side))
                return true;
        return false;
    }

    private static void creak(ServerLevel level, BlockPos pos, float strain) {
        RandomSource random = level.getRandom();
        if (random.nextFloat() < 0.4F + strain * 0.6F)
            sound(level, pos, ElsewhereSounds.CONTRAPTION_CREAK, 1.5F + strain, 1.1F + strain * 0.4F);
        crumble(level, pos, level.getBlockState(pos), 2 + Math.round(strain * 8));
    }

    private static void caveIn(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        level.removeBlock(pos, false);
        sound(level, pos, ElsewhereSounds.CONTRAPTION_BREAK, 3, 1.1F);
        crumble(level, pos, state, 30);
        for (int i = 0; i < 30; i++)
            Lung.drawIn(level, Vec3.atCenterOf(pos), level.getRandom(), 2.5);
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.4, 0.6, 0.4, 0.05);
    }

    /** A comet that hits a line in the void knocks off the collar nearest to where it hit. */
    static void knock(ServerLevel level, BlockPos hit) {
        BlockPos pos = Collar.nearest(level, hit, ElsewhereConfig.COLLARS_APART);
        if (pos == null || !Pressure.inVoid(level, hit.getY()))
            return;
        BlockState state = level.getBlockState(pos);
        VacuumLineBlock.takeOff(level, pos, state);
        Block.popResource(level, pos, VacuumLineBlock.collar(state).item());
        sound(level, pos, ElsewhereSounds.CONTRAPTION_BREAK, 3, 1.3F);
        crumble(level, pos, state, 16);
    }

    private static void crumble(ServerLevel level, BlockPos pos, BlockState state, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, count,
            0.25, 0.35, 0.25, 0.02);
    }

    private static void sound(ServerLevel level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch * Mth.lerp(level.getRandom().nextFloat(), 0.9F, 1.1F));
    }
}
