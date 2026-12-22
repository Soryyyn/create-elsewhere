package io.github.soryyyn.elsewhere.lost;

import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Turns what stands before it into ghosts, a block deeper for every 32 RPM, one layer after the other. */
public class PhaserBlockEntity extends LostMachineBlockEntity {
    public static final int RPM_PER_BLOCK = 32, SIDE = 1;
    private static final int LAYER_TICKS = 3, LOOK_AGAIN_TICKS = 20;
    private int depth;

    public PhaserBlockEntity(BlockPos pos, BlockState state) {
        super(LostMachines.PHASER_ENTITY, pos, state);
    }

    public int fullDepth() {
        return Mth.ceil(rpm() / RPM_PER_BLOCK);
    }

    public int depth() {
        return depth;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide())
            return;
        if (level.getGameTime() % LAYER_TICKS == 0)
            follow();
        if (depth > 0)
            Phasing.hold(level, worldPosition, ahead(depth, SIDE));
    }

    private void follow() {
        int full = fullDepth();
        if (depth != full) {
            if (depth == 0)
                level.playSound(null, worldPosition, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.BLOCKS, 0.8f, 0.7f);
            depth += Integer.signum(full - depth);
            setChanged();
            phase();
        } else if (depth > 0 && level.getGameTime() % LOOK_AGAIN_TICKS < LAYER_TICKS)
            phase();
    }

    private void phase() {
        if (depth > 0)
            Phasing.phase(level, ahead(depth, SIDE));
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putFloat("Depth", depth);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        depth = (int) view.getFloatOr("Depth", 0);
    }
}
