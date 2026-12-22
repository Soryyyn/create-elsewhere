package io.github.soryyyn.elsewhere.lost;

import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Place a block twice and turn your back: the row goes on with blocks from a chest in the bubble, as long as nobody looks. */
public final class IdleHands {
    private static final int PACE = 15, LONGEST_STEP = 8, SEES = 64;
    /** A bit wider than what a player has on the screen: nothing may move in the corner of the eye. */
    private static final double CONE = 0.35;
    private static final Map<Player, Row> ROWS = new WeakHashMap<>();

    private record Row(ServerLevel level, BlockState state, BlockPos last, BlockPos step) {
    }

    private IdleHands() {
    }

    static void register() {
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % PACE == 0)
                ROWS.replaceAll((player, row) -> row.level == level && !row.step.equals(BlockPos.ZERO) ? goOn(row) : row);
        });
    }

    public static void placed(ServerLevel level, Player player, BlockPos pos) {
        if (Domes.under(Law.IDLE_HANDS, level, Vec3.atCenterOf(pos)) == null)
            return;
        BlockState state = level.getBlockState(pos);
        Row last = ROWS.get(player);
        boolean again = last != null && last.level == level && last.state.is(state.getBlock()) && last.last.distChessboard(pos) <= LONGEST_STEP;
        ROWS.put(player, new Row(level, state, pos.immutable(), again ? pos.subtract(last.last) : BlockPos.ZERO));
    }

    private static Row goOn(Row row) {
        BlockPos next = row.last.offset(row.step);
        Domes.Dome dome = Domes.under(Law.IDLE_HANDS, row.level, Vec3.atCenterOf(next));
        if (dome == null || !row.level.getBlockState(next).canBeReplaced() || seen(row.level, next) || seen(row.level, row.last) || !take(row, dome))
            return row;
        row.level.setBlockAndUpdate(next, row.state);
        row.level.playSound(null, next, row.state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1, 0.75f);
        return new Row(row.level, row.state, next, row.step);
    }

    private static boolean seen(ServerLevel level, BlockPos pos) {
        Vec3 at = Vec3.atCenterOf(pos);
        for (Player player : level.players()) {
            Vec3 to = at.subtract(player.getEyePosition());
            if (to.length() > SEES || player.getViewVector(1).dot(to.normalize()) < CONE)
                continue;
            HitResult hit = level.clip(new ClipContext(player.getEyePosition(), at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceTo(at) < 1.5)
                return true;
        }
        return false;
    }

    private static boolean take(Row row, Domes.Dome dome) {
        int far = (int) dome.radius() + 1;
        BlockPos middle = BlockPos.containing(dome.middle());
        BoundingBox round = new BoundingBox(middle).inflatedBy(far);
        for (int x = round.minX() >> 4; x <= round.maxX() >> 4; x++)
            for (int z = round.minZ() >> 4; z <= round.maxZ() >> 4; z++)
                for (BlockEntity entity : row.level.getChunk(x, z).getBlockEntities().values())
                    if (entity instanceof Container chest && dome.holds(entity.getBlockPos().getX() + 0.5, entity.getBlockPos().getY() + 0.5, entity.getBlockPos().getZ() + 0.5))
                        for (int slot = 0; slot < chest.getContainerSize(); slot++)
                            if (chest.getItem(slot).is(row.state.getBlock().asItem())) {
                                chest.removeItem(slot, 1);
                                return true;
                            }
        return false;
    }
}
