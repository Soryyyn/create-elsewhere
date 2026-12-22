package io.github.soryyyn.elsewhere.lost;

import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** RPM sets how much everything before it weighs: nothing at 64, turned round from there on. Backwards it is heavier. */
public class GravityInverterBlockEntity extends LostMachineBlockEntity {
    public static final int WEIGHTLESS_RPM = 64, DEEP = 12, SIDE = 2;

    public GravityInverterBlockEntity(BlockPos pos, BlockState state) {
        super(LostMachines.GRAVITY_INVERTER_ENTITY, pos, state);
    }

    public double weight() {
        return weight(getSpeed());
    }

    static double weight(float speed) {
        return 1 - speed / WEIGHTLESS_RPM;
    }

    @Override
    public void tick() {
        super.tick();
        if (getSpeed() == 0)
            return;
        Gravity.FIELDS.tell(level, worldPosition, new Gravity.Field(field(), weight()));
    }

    /** It starts beside the machine, for who stands next to it. */
    private AABB field() {
        return from(0, DEEP, SIDE);
    }

    /** Sand that lies in its field falls to the other side. */
    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        if (level == null || level.isClientSide())
            return;
        for (BlockPos pos : blocks(field())) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof FallingBlock)
                level.scheduleTick(pos.immutable(), state.getBlock(), 4);
        }
    }
}
