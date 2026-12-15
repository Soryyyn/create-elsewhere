package io.github.soryyyn.elsewhere.abyssal;

import com.zurrtum.create.AllClientHandle;
import com.zurrtum.create.catnip.animation.LerpedFloat;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlockEntityTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * An Abyssal Pulley: lowers its hose like a Hose Pulley (the same movement), down to the bottom of the world at the
 * most. In the End, with the hose down to the bottom through open air, it draws Gloam from the void into its own tank,
 * {@link ElsewhereConfig#ABYSSAL_PULLEY_MB_PER_SECOND} a second at {@link ElsewhereConfig#ABYSSAL_PULLEY_FULL_RPM}
 * and less in proportion when slower. A pump pulls it out of the pipe side. Anywhere else it draws nothing.
 */
public class AbyssalPulleyBlockEntity extends KineticBlockEntity {
    /** What it is doing, for the goggles and the particles. */
    public enum Status {
        DRAWING, NOT_END, NOT_TURNING, LOWERING, RAISING, HOSE_UP, BLOCKED, FULL
    }

    private static final int CHECK_TICKS = 10;

    private final LerpedFloat offset = LerpedFloat.linear().startWithValue(0);
    private boolean moving = true;
    private final AbyssalTank tank = new AbyssalTank(ElsewhereConfig.ABYSSAL_PULLEY_TANK_MB, this::tankChanged);
    private Status status = Status.NOT_TURNING;
    /** Droplets drawn but not yet whole. */
    private float pending;
    private int sinceCheck = CHECK_TICKS;
    private int sinceSync;
    /** The tank changed (drawn into or pumped out) since the client last heard. */
    private boolean tankDirty;

    public AbyssalPulleyBlockEntity(BlockPos pos, BlockState state) {
        super(ElsewhereBlockEntityTypes.ABYSSAL_PULLEY, pos, state);
    }

    public AbyssalTank tank() {
        return tank;
    }

    public Status status() {
        return status;
    }

    private void tankChanged() {
        setChanged();
        tankDirty = true;
    }

    /** Millibuckets a second it draws now. */
    public float rate() {
        return status == Status.DRAWING ? rateAt(getSpeed()) : 0;
    }

    /** Millibuckets a second at {@code rpm}, in the End with the hose down. */
    public static float rateAt(float rpm) {
        float speed = Math.min(Math.abs(rpm), ElsewhereConfig.ABYSSAL_PULLEY_FULL_RPM);
        return ElsewhereConfig.ABYSSAL_PULLEY_MB_PER_SECOND * speed / ElsewhereConfig.ABYSSAL_PULLEY_FULL_RPM;
    }

    /** How far the hose's end is below the pulley, in blocks. */
    public float hoseLength() {
        return offset.getValue();
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        moving = getSpeed() != 0;
        if (!moving) {
            offset.forceNextSync();
            offset.setValue(Math.round(offset.getValue()));
        }
        sinceCheck = CHECK_TICKS;
        super.onSpeedChanged(previousSpeed);
    }

    @Override
    public void tick() {
        super.tick();
        moveHose();
        if (level.isClientSide()) {
            if (status == Status.DRAWING)
                rise(level.getRandom());
            return;
        }
        if (++sinceCheck >= CHECK_TICKS) {
            sinceCheck = 0;
            Status now = check();
            if (now != status) {
                status = now;
                sendData();
            }
        }
        if (status == Status.DRAWING) {
            pending += rate() * GloamTank.MB / 20f;
            int whole = (int) pending;
            pending -= whole;
            tank.draw(whole);
            if (tank.isFull()) {
                status = Status.FULL;
                pending = 0;
                sendData();
            }
        }
        // the goggles show the tank filling, or a pump emptying it
        if (++sinceSync >= 20 && tankDirty) {
            sinceSync = 0;
            tankDirty = false;
            sendData();
        }
    }

    /** The hose, like a Hose Pulley's, but never below the bottom of the world. */
    private void moveHose() {
        float max = worldPosition.getY() - level.getMinY();
        float next = offset.getValue() + movementSpeed();
        moving = getSpeed() != 0;
        if (next < 0) {
            next = 0;
            moving = false;
        }
        if (next >= max) {
            next = max;
            moving = false;
        }
        if (!level.getBlockState(worldPosition.below((int) Math.ceil(next))).canBeReplaced()) {
            next = (int) next;
            moving = false;
        }
        offset.setValue(next);
        invalidateRenderBoundingBox();
    }

    private float movementSpeed() {
        float speed = convertToLinear(getSpeed());
        if (level.isClientSide())
            speed *= AllClientHandle.INSTANCE.getServerSpeed();
        return speed;
    }

    private Status check() {
        if (level.dimension() != Level.END)
            return Status.NOT_END;
        if (getSpeed() == 0)
            return Status.NOT_TURNING;
        int length = (int) Math.ceil(offset.getValue());
        if (movementSpeed() < 0)
            return length > 0 ? Status.RAISING : Status.HOSE_UP;
        // nothing but air from under the pulley to the hose's end
        for (int down = 1; down <= length; down++) {
            BlockState state = level.getBlockState(worldPosition.below(down));
            if (!state.isAir() || !state.getFluidState().isEmpty())
                return Status.BLOCKED;
        }
        // a hose down to the bottom (a pulley on the bottom itself has no hose to lower)
        if (length == 0 || worldPosition.getY() - length > level.getMinY())
            return moving ? Status.LOWERING : Status.BLOCKED;
        return tank.isFull() ? Status.FULL : Status.DRAWING;
    }

    /**
     * Gloam rising in a ring round the hose, now and then: just under the block, where the player sees it (the client
     * drops particles further than 32 blocks from the camera, and the hose's end is far below).
     */
    private void rise(RandomSource random) {
        if (random.nextInt(4) != 0)
            return;
        double angle = random.nextDouble() * Math.PI * 2;
        double out = 0.35 + random.nextDouble() * 0.3;
        double y = worldPosition.getY() - Math.min(offset.getValue(), 3) * random.nextDouble();
        level.addParticle(ElsewhereParticleTypes.GLOAM_RISE, worldPosition.getX() + 0.5 + Math.cos(angle) * out, y,
            worldPosition.getZ() + 0.5 + Math.sin(angle) * out, 0, 0.01, 0);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return super.createRenderBoundingBox().expandTowards(0, -offset.getValue(), 0);
    }

    /** The hose's length to draw, at least the stub that shows under the block. */
    public float interpolatedOffset(float partialTicks) {
        return Math.max(offset.getValue(partialTicks), 3 / 16f);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        if (clientPacket)
            offset.forceNextSync();
        offset.write(view.child("Offset"));
        tank.write(view.child("Gloam"));
        view.putInt("Status", status.ordinal());
        super.write(view, clientPacket);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        offset.read(view.childOrEmpty("Offset"), clientPacket);
        tank.read(view.childOrEmpty("Gloam"));
        int ordinal = view.getIntOr("Status", Status.NOT_TURNING.ordinal());
        status = Status.values()[Math.clamp(ordinal, 0, Status.values().length - 1)];
        super.read(view, clientPacket);
    }
}
