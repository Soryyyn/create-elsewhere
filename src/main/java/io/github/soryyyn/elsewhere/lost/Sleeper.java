package io.github.soryyyn.elsewhere.lost;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** As long as somebody sleeps in the bubble, blocks put into thin air there are only dreamt: they cost nothing, and are gone when the sleeper wakes. */
public final class Sleeper {
    /** Without updates: a dreamt lantern whose beam goes first would fall down as a real one. */
    private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static final Map<Level, Set<BlockPos>> DREAMT = new WeakHashMap<>();

    private Sleeper() {
    }

    static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(Sleeper::tick);
    }

    public static boolean dreams(Level level, BlockPos pos) {
        Domes.Dome dome = Domes.under(Law.SLEEPER, level, Vec3.atCenterOf(pos));
        return dome != null && !sleepers(level, dome).isEmpty();
    }

    /** Real blocks that are broken in the dream stay broken, or the dream would give their drops twice. */
    public static void changes(ServerLevel level, BlockPos pos, BlockState after) {
        if (!after.isAir() && level.getBlockState(pos).isAir() && dreams(level, pos))
            DREAMT.computeIfAbsent(level, key -> new LinkedHashSet<>()).add(pos.immutable());
    }

    /** A bell wakes whoever sleeps in the same bubble. */
    public static void rings(Level level, BlockPos bell) {
        Domes.Dome dome = Domes.under(Law.SLEEPER, level, Vec3.atCenterOf(bell));
        if (dome != null)
            sleepers(level, dome).forEach(LivingEntity::stopSleeping);
    }

    private static List<LivingEntity> sleepers(Level level, Domes.Dome dome) {
        return level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(dome.middle(), 0, 0, 0).inflate(dome.radius()), entity -> entity.isSleeping());
    }

    private static void tick(ServerLevel level) {
        Set<BlockPos> dreamt = DREAMT.get(level);
        if (dreamt == null || dreamt.isEmpty())
            return;
        List<BlockPos> gone = dreamt.stream().filter(pos -> !dreams(level, pos)).sorted((one, other) -> other.getY() - one.getY()).toList();
        for (BlockPos pos : gone)
            if (!level.getBlockState(pos).isAir())
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
        for (BlockPos pos : gone)
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0.02);
        gone.forEach(dreamt::remove);
    }
}
