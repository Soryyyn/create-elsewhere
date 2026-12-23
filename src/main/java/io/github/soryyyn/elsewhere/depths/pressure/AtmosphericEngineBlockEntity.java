package io.github.soryyyn.elsewhere.depths.pressure;

import com.zurrtum.create.content.kinetics.base.GeneratingKineticBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Newcomen's atmospheric engine: the air slams its piston into the vacuum of the holder at its back, once for each turn
 * of the shaft at its front. It starts once the holder pulls a whole atm, and is as strong as the holder's gauge shows,
 * looked at again once a second, until the gauge falls to 0. It lets the same pressure in a tick at any strength, so a lung
 * at -10 atm runs it 5 minutes, weaker every 30 seconds as its pull goes; on a holder that fills slower than that, such as
 * a kindled condenser, it runs and rests in turn. It never starts on a Crystallization Chamber, which gives nothing.
 */
public class AtmosphericEngineBlockEntity extends GeneratingKineticBlockEntity {
    public static final int SPEED = 64;
    /** Stress capacity per RPM for each atm it runs on. */
    public static final int STRESS = 16;
    /** Pressure it lets in a tick while it runs: a lung's -1 atm in 30 seconds. */
    public static final float USES = 1F / 600;
    /** Ticks between looks at how hard its holder pulls, while it runs. */
    private static final int LOOKS = 20;
    private int strength;

    public AtmosphericEngineBlockEntity(BlockPos pos, BlockState state) {
        super(PressureBlocks.ATMOSPHERIC_ENGINE_ENTITY, pos, state);
    }

    /** From 0, when it stands still, to 10 on a holder at -10 atm. */
    public int strength() {
        return strength;
    }

    /** What it runs on: the holder at its back. */
    public @Nullable PressureHolder holder() {
        Direction facing = getBlockState().getValue(BlockStateProperties.FACING);
        return level == null ? null : PressureHolder.at(level, worldPosition.relative(facing.getOpposite()), facing);
    }

    /** How strong a holder pulling so hard makes it: what its gauge shows. */
    public static int strength(float atm) {
        return PressureHolder.needle(atm);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed())
            updateGeneratedRotation();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide())
            return;
        PressureHolder holder = holder();
        int now = strength;
        if (holder == null)
            now = 0;
        else if (strength == 0)
            now = holder.reaches(1) && holder.gives() ? strength(holder.atm()) : 0;
        else if (holder.drain(USES) <= 0)
            now = 0;
        else if (level.getGameTime() % LOOKS == 0)
            now = strength(holder.atm());
        if (now == strength)
            return;
        boolean starts = strength == 0 || now == 0;
        strength = now;
        if (starts)
            updateGeneratedRotation();
        else if (hasNetwork())
            notifyStressCapacityChange(calculateAddedStressCapacity());
        sendData();
    }

    @Override
    public float calculateAddedStressCapacity() {
        float capacity = STRESS * strength;
        lastCapacityProvided = capacity;
        return capacity;
    }

    @Override
    public float getGeneratedSpeed() {
        return strength > 0 ? SPEED : 0;
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putInt("Strength", strength);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        strength = view.getIntOr("Strength", 0);
    }
}
