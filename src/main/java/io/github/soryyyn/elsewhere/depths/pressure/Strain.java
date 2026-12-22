package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.Contraption;
import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.Depth;
import io.github.soryyyn.elsewhere.depths.Depths;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather.Kind;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.registry.ElsewhereTriggers;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.MutablePair;

/**
 * What the pressure of the void does to one contraption. Where the void starts to kill, its blocks begin to creak and then break off, one
 * after the other, sooner the deeper it is. Abyssal Glue holds them, and what comes from the void holds by itself. It also takes off
 * the Void Lungs that imploded on it.
 */
public final class Strain {
    public static final TagKey<Block> WITHSTANDS =
        TagKey.create(Registries.BLOCK, CreateElsewhere.asResource("withstands_pressure"));
    /** Ticks between two blocks and how long each creaks before it breaks: at the top, and at the bottom of the void. */
    private static final int REST = 130, SHORT_REST = 8, CREAKS = 50, SHORT_CREAKS = 14;
    private static final int PIECES = 48;

    private final AbstractContraptionEntity entity;
    private BlockPos weak;
    private int wait = REST, groans = 60;

    public Strain(AbstractContraptionEntity entity) {
        this.entity = entity;
    }

    /** From 0, where it starts, to 1 at the bottom. */
    public static float load(Level level, double y) {
        if (level.dimension() != Level.END)
            return 0;
        int top = Depths.oldBottom(level) - 64;
        return y >= top ? 0 : Mth.clamp((float) ((top - y) / (top - Depth.BOTTOM)) + 0.3f * EndWeather.strength(level, Kind.PRESSURE_WIND, 0), 0.01f, 1);
    }

    public void tick(ServerLevel level) {
        Contraption contraption = entity.getContraption();
        if (contraption != null) {
            implode(level, contraption);
            atBottom(level, contraption);
        }
        float load = load(level, entity.getY());
        if (load == 0 || contraption == null) {
            weak = null;
            wait = REST;
            return;
        }
        RandomSource random = level.getRandom();
        if (--groans <= 0) {
            groans = Mth.nextInt(random, 100, 260);
            sound(level, entity.position(), ElsewhereSounds.CONTRAPTION_GROAN, 1 + 2 * load, 1 - 0.35f * load);
        }
        if (--wait > 0) {
            if (weak != null && wait % 6 == 0)
                crumble(level, contraption.getBlocks().get(weak), 4);
            return;
        }
        if (weak != null) {
            StructureBlockInfo broken = contraption.getBlocks().get(weak);
            weak = null;
            wait = Math.round(Mth.lerp(Mth.sqrt(load), REST, SHORT_REST));
            if (broken != null && yields(contraption, broken))
                give(level, contraption, broken);
            return;
        }
        StructureBlockInfo next = weakest(contraption, random);
        if (next == null) {
            wait = REST;
            return;
        }
        weak = next.pos();
        wait = Math.round(Mth.lerp(load, CREAKS, SHORT_CREAKS));
        sound(level, place(next.pos()), ElsewhereSounds.CONTRAPTION_CREAK, 2, 0.8f + random.nextFloat() * 0.4f);
    }

    private static boolean yields(Contraption contraption, StructureBlockInfo block) {
        BlockState state = block.state();
        // what hangs on the rope or sits on the bearing stays: without it there would be no contraption
        return !state.isAir() && !block.pos().equals(BlockPos.ZERO) && !state.is(WITHSTANDS)
            && !((AbyssalGlue.Holder) contraption).create_elsewhere$held().contains(block.pos());
    }

    /** Corners and edges go before what has others round it, so a floor goes last. */
    private static StructureBlockInfo weakest(Contraption contraption, RandomSource random) {
        Map<BlockPos, StructureBlockInfo> blocks = contraption.getBlocks();
        StructureBlockInfo weakest = null;
        float most = -1;
        for (StructureBlockInfo block : blocks.values()) {
            if (!yields(contraption, block))
                continue;
            float open = random.nextFloat();
            for (Direction side : Direction.values())
                if (!blocks.containsKey(block.pos().relative(side)))
                    open++;
            if (open > most) {
                most = open;
                weakest = block;
            }
        }
        return weakest;
    }

    private void give(ServerLevel level, Contraption contraption, StructureBlockInfo broken) {
        sound(level, place(broken.pos()), ElsewhereSounds.CONTRAPTION_BREAK, 2.5f, 0.8f + level.getRandom().nextFloat() * 0.3f);
        crumble(level, broken, 24);
        List<StructureBlockInfo> falls = new ArrayList<>(List.of(broken));
        take(contraption, broken);
        for (StructureBlockInfo loose : loose(contraption)) {
            falls.add(loose);
            take(contraption, loose);
        }
        contraption.invalidateColliders();
        for (StructureBlockInfo block : falls.subList(0, Math.min(PIECES, falls.size())))
            fall(level, block);
    }

    private void take(Contraption contraption, StructureBlockInfo block) {
        BlockPos pos = block.pos();
        for (Entity rider : List.copyOf(entity.getPassengers()))
            if (pos.equals(contraption.getSeatOf(rider.getUUID())))
                rider.stopRiding();
        entity.setBlock(pos, new StructureBlockInfo(pos, Blocks.AIR.defaultBlockState(), null));
        contraption.getBlocks().remove(pos);
        contraption.getActors().removeIf(actor -> actor.left.pos().equals(pos));
    }

    /** Takes off the Void Lungs that imploded, and what then no longer touches the rest. One on the rope leaves air there. */
    private void implode(ServerLevel level, Contraption contraption) {
        for (MutablePair<StructureBlockInfo, MovementContext> actor : List.copyOf(contraption.getActors())) {
            if (!actor.right.data.getBooleanOr(LungMovement.IMPLODES, false))
                continue;
            BlockPos pos = actor.left.pos();
            StructureBlockInfo lung = contraption.getBlocks().getOrDefault(pos, actor.left);
            Lung.implode(level, place(pos), lung.state());
            if (pos.equals(BlockPos.ZERO)) {
                entity.setBlock(pos, new StructureBlockInfo(pos, Blocks.AIR.defaultBlockState(), null));
                contraption.getActors().remove(actor);
            } else {
                take(contraption, lung);
                List<StructureBlockInfo> falls = loose(contraption);
                for (StructureBlockInfo loose : falls)
                    take(contraption, loose);
                for (StructureBlockInfo block : falls.subList(0, Math.min(PIECES, falls.size())))
                    fall(level, block);
            }
            contraption.invalidateColliders();
        }
    }

    /** Only Abyssal Glue brings what is not made for the void all the way down: who rides it or is near sees it get there. */
    private void atBottom(ServerLevel level, Contraption contraption) {
        if (level.dimension() != Level.END || entity.getY() >= Depth.BOTTOM + 32 || ((AbyssalGlue.Holder) contraption).create_elsewhere$held().isEmpty())
            return;
        ElsewhereTriggers.GLUE_AT_BOTTOM.triggerNear(level, entity.getBoundingBox().getCenter(), 32);
        for (Entity rider : entity.getIndirectPassengers())
            if (rider instanceof ServerPlayer player)
                ElsewhereTriggers.GLUE_AT_BOTTOM.trigger(player);
    }

    /** What no longer touches the rest. */
    private static List<StructureBlockInfo> loose(Contraption contraption) {
        Map<BlockPos, StructureBlockInfo> blocks = contraption.getBlocks();
        if (!blocks.containsKey(BlockPos.ZERO))
            return List.of();
        Set<BlockPos> held = new HashSet<>(Set.of(BlockPos.ZERO));
        Deque<BlockPos> next = new ArrayDeque<>(held);
        while (!next.isEmpty()) {
            BlockPos pos = next.poll();
            for (Direction side : Direction.values()) {
                BlockPos beside = pos.relative(side);
                if (blocks.containsKey(beside) && held.add(beside))
                    next.add(beside);
            }
        }
        return blocks.values().stream().filter(block -> !held.contains(block.pos())).toList();
    }

    private void fall(ServerLevel level, StructureBlockInfo block) {
        Vec3 at = place(block.pos());
        if (block.state().isAir() || !level.getBlockState(BlockPos.containing(at)).isAir())
            return;
        FallingBlockEntity piece = FallingBlockEntity.fall(level, BlockPos.containing(at), block.state());
        piece.disableDrop();
        RandomSource random = level.getRandom();
        piece.setPos(at.x, at.y - 0.5, at.z);
        piece.setDeltaMovement(random.nextGaussian() * 0.06, -0.05, random.nextGaussian() * 0.06);
    }

    private Vec3 place(BlockPos pos) {
        return entity.toGlobalVector(Vec3.atCenterOf(pos), 1);
    }

    private void crumble(ServerLevel level, StructureBlockInfo block, int count) {
        if (block == null)
            return;
        Vec3 at = place(block.pos());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block.state()), at.x, at.y, at.z, count, 0.35, 0.35, 0.35, 0.02);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }
}
