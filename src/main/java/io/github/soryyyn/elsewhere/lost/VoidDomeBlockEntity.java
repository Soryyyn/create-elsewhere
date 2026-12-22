package io.github.soryyyn.elsewhere.lost;

import io.github.soryyyn.elsewhere.registry.LostMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/** Blows up a bubble, wide enough to stand in as soon as it turns, and a block wider for every 16 RPM. Without rotation it shrinks slowly, so there is time to get out. */
public class VoidDomeBlockEntity extends LostMachineBlockEntity {
    public static final int RPM_PER_BLOCK = 16, SMALLEST = 2;
    private static final float GROWTH = 0.1f, LOSS = 0.04f;
    private float radius, radiusBefore;
    private String place = "";

    public VoidDomeBlockEntity(BlockPos pos, BlockState state) {
        super(LostMachines.VOID_DOME_ENTITY, pos, state);
    }

    /** Makes it a bubble of that biome or {@link Law}, or with "" one of nothing but air. */
    public void setPlace(String name) {
        place = name;
        setChanged();
        sendData();
    }

    public float radius() {
        return radius;
    }

    /** How far it has opened, from 0 to 1: it is once the smallest bubble stands. */
    public float open(float partialTicks) {
        return Mth.clamp(Mth.lerp(partialTicks, radiusBefore, radius) / SMALLEST, 0, 1);
    }

    public float fullRadius() {
        return getSpeed() == 0 ? 0 : SMALLEST + rpm() / RPM_PER_BLOCK;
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
            Domes.tell(level, worldPosition, Vec3.atCenterOf(worldPosition), radius, place);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.putFloat("Radius", radius);
        view.putString("Place", place);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        radius = view.getFloatOr("Radius", 0);
        radiusBefore = radius;
        place = view.getStringOr("Place", "");
    }
}
