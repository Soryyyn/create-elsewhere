package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import com.zurrtum.create.content.kinetics.base.BlockBreakingKineticBlockEntity;
import com.zurrtum.create.foundation.utility.BlockHelper;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Every kind of block has a note, a number of RPM. At exactly that speed the blocks of that kind before it shake loose, the nearest first. */
public class ResonatorBlockEntity extends LostMachineBlockEntity {
    public static final int DEEP = 12, SIDE = 4;
    private static final int LOWEST = 32, STEP = 2, NOTES = 113, LISTEN_TICKS = 10, HUMMING = 24;
    private static final AtomicInteger NEXT_CRACK = new AtomicInteger(-200_000);
    private static final ColorParticleOption HUM = ColorParticleOption.create(DepthsParticles.VOID_MOTE, 0xFFD6F6FF);

    private final int crack = NEXT_CRACK.decrementAndGet();
    private List<BlockPos> humming = List.of();
    private float loose;

    public ResonatorBlockEntity(BlockPos pos, BlockState state) {
        super(LostMachines.RESONATOR_ENTITY, pos, state);
    }

    /** The same in every world: it comes from the block's id. */
    public static int note(Block block) {
        return LOWEST + Math.floorMod(BuiltInRegistries.BLOCK.getKey(block).toString().hashCode() * 31, NOTES) * STEP;
    }

    static float pitch(int note) {
        return 0.5f + 1.5f * (note - LOWEST) / (NOTES * STEP);
    }

    public boolean inTune() {
        return !humming.isEmpty() && getSpeed() != 0;
    }

    /** The first block right before it, for the goggles. */
    public BlockState facedBlock() {
        for (int i = 1; i <= DEEP; i++) {
            BlockState state = level.getBlockState(worldPosition.relative(facing(), i));
            if (!state.isAir())
                return state;
        }
        return level.getBlockState(worldPosition.relative(facing()));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel server)) {
            if (level.getGameTime() % LISTEN_TICKS == 0)
                humming = resonating();
            return;
        }
        if (level.getGameTime() % LISTEN_TICKS == 0)
            listen(server);
        if (humming.isEmpty())
            return;
        BlockPos first = humming.getFirst();
        BlockState state = level.getBlockState(first);
        if (!resonates(state, first)) {
            listen(server);
            return;
        }
        loose += 1 / (4 + state.getDestroySpeed(level, first) * 4);
        server.destroyBlockProgress(crack, first, Math.min(9, (int) (loose * 10)));
        if (loose < 1)
            return;
        quiet(server);
        level.destroyBlock(first, true);
        level.playSound(null, first, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5f, pitch(note(state.getBlock())));
        humming = humming.subList(1, humming.size());
    }

    private boolean resonates(BlockState state, BlockPos pos) {
        return resonates(level, state, pos, rpm());
    }

    private static boolean resonates(Level level, BlockState state, BlockPos pos, float rpm) {
        return !state.isAir() && Math.abs(rpm - note(state.getBlock())) < 0.5f && !state.hasBlockEntity()
            && BlockBreakingKineticBlockEntity.isBreakable(state, state.getDestroySpeed(level, pos));
    }

    /** What it shakes right now, the nearest first. */
    public List<BlockPos> humming() {
        return humming;
    }

    private List<BlockPos> resonating() {
        return getSpeed() == 0 ? List.of() : resonating(level, worldPosition, facing(), rpm());
    }

    private static List<BlockPos> resonating(Level level, BlockPos from, Direction facing, float rpm) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : blocks(from(from, facing, 1, DEEP, SIDE)))
            if (resonates(level, level.getBlockState(pos), pos, rpm))
                found.add(pos.immutable());
        found.sort(Comparator.comparingDouble(from::distSqr));
        return found;
    }

    /** It shakes blocks loose on its way past them, into the chests of the contraption. */
    public static final class Movement extends LostMachineMovement {
        private static final int BREAK_TICKS = 5;

        public Movement() {
            super("Speed");
        }

        @Override
        void work(MovementContext context, BlockPos at, Direction facing, float speed) {
            if (context.world.isClientSide() || context.world.getGameTime() % BREAK_TICKS != 0)
                return;
            List<BlockPos> found = resonating(context.world, at, facing, Math.abs(speed));
            if (found.isEmpty())
                return;
            BlockPos first = found.getFirst();
            float pitch = pitch(note(context.world.getBlockState(first).getBlock()));
            BlockHelper.destroyBlock(context.world, first, 1, stack -> collectOrDropItem(context, stack));
            context.world.playSound(null, first, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5f, pitch);
        }
    }

    private void listen(ServerLevel server) {
        List<BlockPos> found = resonating();
        if (found.isEmpty() || humming.isEmpty() || !found.getFirst().equals(humming.getFirst()))
            quiet(server);
        humming = found;
        for (BlockPos pos : found.subList(0, Math.min(HUMMING, found.size())))
            server.sendParticles(HUM, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.4, 0.4, 0.4, 0);
    }

    private void quiet(ServerLevel server) {
        loose = 0;
        if (!humming.isEmpty())
            server.destroyBlockProgress(crack, humming.getFirst(), -1);
    }

    @Override
    public void remove() {
        if (level instanceof ServerLevel server)
            quiet(server);
        super.remove();
    }
}
