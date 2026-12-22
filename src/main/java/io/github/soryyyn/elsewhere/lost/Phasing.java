package io.github.soryyyn.elsewhere.lost;

import com.zurrtum.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The space that Phasers hold open. */
public final class Phasing {
    private static final Fields<AABB> FIELDS = new Fields<>();

    private Phasing() {
    }

    static void hold(Level level, Object machine, AABB box) {
        FIELDS.tell(level, machine, box);
    }

    static void phase(Level level, AABB box) {
        for (BlockPos pos : LostMachineBlockEntity.blocks(box))
            PhasedBlock.phase(level, pos.immutable());
    }

    static boolean holds(Level level, BlockPos pos) {
        Vec3 middle = Vec3.atCenterOf(pos);
        return FIELDS.in(level).stream().anyMatch(box -> box.contains(middle));
    }

    /** Contraptions go through what it opens before them, and it closes behind them. */
    public static final class Movement extends LostMachineMovement {
        public Movement() {
            super("Depth");
        }

        @Override
        void work(MovementContext context, BlockPos at, Direction facing, float depth) {
            if (context.world.isClientSide())
                return;
            AABB box = LostMachineBlockEntity.from(at, facing, 1, (int) depth, PhaserBlockEntity.SIDE);
            hold(context.world, key(context), box);
            phase(context.world, box);
        }
    }
}
