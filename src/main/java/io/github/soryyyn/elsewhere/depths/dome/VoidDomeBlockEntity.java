package io.github.soryyyn.elsewhere.depths.dome;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Blows up a bubble, wide enough to stand in as soon as it turns, and a block wider for every 16 RPM. Without rotation it shrinks slowly, so there is time to get out. */
public class VoidDomeBlockEntity extends KineticBlockEntity {
    public static final int RPM_PER_BLOCK = 16, SMALLEST = 2;
    private static final float GROWTH = 0.1f, LOSS = 0.04f;
    private float radius, radiusBefore;

    public VoidDomeBlockEntity(BlockPos pos, BlockState state) {
        super(PressureMachines.VOID_DOME_ENTITY, pos, state);
    }

    public float radius() {
        return radius;
    }

    public float radius(float partialTicks) {
        return Mth.lerp(partialTicks, radiusBefore, radius);
    }

    /** How far it has opened, from 0 to 1: it is once the smallest bubble stands. */
    public float open(float partialTicks) {
        return Mth.clamp(radius(partialTicks) / SMALLEST, 0, 1);
    }

    public float fullRadius() {
        return getSpeed() == 0 ? 0 : SMALLEST + Math.abs(getSpeed()) / RPM_PER_BLOCK;
    }

    @Override
    public void tick() {
        super.tick();
        float full = fullRadius(), before = radius;
        radiusBefore = radius;
        radius = radius < full ? Math.min(full, radius + GROWTH) : Math.max(full, radius - LOSS);
        if (radius != before && !level.isClientSide()) {
            setChanged();
            if (before == 0 || radius == 0)
                level.playSound(null, worldPosition, radius > 0 ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE,
                    SoundSource.BLOCKS, 0.7f, 0.6f);
        }
        if (radius > 0)
            Domes.tell(level, worldPosition, Vec3.atCenterOf(worldPosition), radius);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putFloat("Radius", radius);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        radius = view.getFloatOr("Radius", 0);
        radiusBefore = radius;
    }
}
