package io.github.soryyyn.sticky.client.grease;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.grease.Grease;
import io.github.soryyyn.sticky.grease.GreaseSyringeItem;
import io.github.soryyyn.sticky.registry.StickyParticleTypes;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * While the player holds a Grease Syringe, greased machines twinkle a lot more than their usual glint (see
 * {@link Grease#tick}), so the machines still to do stand out.
 */
public final class GreasedMarks {
    private static final int RANGE = 16;

    private GreasedMarks() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(GreasedMarks::tick);
    }

    private static void tick(Minecraft minecraft) {
        Player player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null || minecraft.isPaused())
            return;
        boolean holding = player.getMainHandItem().getItem() instanceof GreaseSyringeItem
            || player.getOffhandItem().getItem() instanceof GreaseSyringeItem;
        if (!holding || player.tickCount % 2 != 0)
            return;
        RandomSource random = level.getRandom();
        BlockPos at = player.blockPosition();
        int fromX = SectionPos.blockToSectionCoord(at.getX() - RANGE);
        int toX = SectionPos.blockToSectionCoord(at.getX() + RANGE);
        int fromZ = SectionPos.blockToSectionCoord(at.getZ() - RANGE);
        int toZ = SectionPos.blockToSectionCoord(at.getZ() + RANGE);
        for (int cx = fromX; cx <= toX; cx++)
            for (int cz = fromZ; cz <= toZ; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunk(cx, cz, false);
                if (chunk == null)
                    continue;
                for (BlockEntity blockEntity : chunk.getBlockEntities().values())
                    if (blockEntity instanceof KineticBlockEntity machine && Grease.greased(machine)
                        && machine.getBlockPos().closerThan(at, RANGE))
                        sparkle(level, machine.getBlockPos(), random);
            }
    }

    private static void sparkle(ClientLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(2) != 0)
            return;
        Vec3 at = Grease.glintSpot(level, pos, random);
        if (at != null)
            level.addParticle(StickyParticleTypes.GREASE_GLINT, at.x, at.y, at.z, 0, 0, 0);
    }
}
