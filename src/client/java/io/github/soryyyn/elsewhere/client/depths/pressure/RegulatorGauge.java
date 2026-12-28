package io.github.soryyyn.elsewhere.client.depths.pressure;

import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A regulator's gauge shows how strong what goes out is. Its wheel turns after what it is set to, and steam puffs out from under it when it is turned down. */
public class RegulatorGauge extends Gauge {
    /** The part of the way it still has to go that the wheel turns in a tick. */
    private static final float TURNS = 0.35F;
    /** Ticks between two hisses. */
    private static final int HISSES = 6;
    private final VacuumRegulatorBlockEntity regulator;
    private float set = Float.NaN, setBefore;
    private int hissed;

    public RegulatorGauge(VacuumRegulatorBlockEntity regulator) {
        super(regulator, null, false);
        this.regulator = regulator;
    }

    @Override
    protected float shows(PressureHolder vessel) {
        return regulator.goesOut();
    }

    @Override
    public void tick() {
        super.tick();
        if (Float.isNaN(set))
            set = regulator.set();
        setBefore = set;
        set += (regulator.set() - set) * TURNS;
        Level level = getLevel();
        if (regulator.hisses() && level != null)
            hiss(level);
        else
            hissed = 0;
    }

    /** The strength its wheel stands at now. */
    float set(float partialTick) {
        return Float.isNaN(set) ? regulator.set() : Mth.lerp(partialTick, setBefore, set);
    }

    private void hiss(Level level) {
        if (hissed++ % HISSES != 0)
            return;
        Direction wheel = VacuumRegulatorBlock.wheel(regulator.getBlockState());
        Vec3 up = Vec3.atLowerCornerOf(wheel.getUnitVec3i()), neck = Vec3.atCenterOf(getPos()).add(up.scale(0.35));
        Vec3 across = Vec3.atLowerCornerOf((wheel.getAxis() == Direction.Axis.Y ? Direction.EAST : Direction.UP).getUnitVec3i());
        double angle = level.getRandom().nextDouble() * Mth.TWO_PI;
        Vec3 out = across.scale(Math.cos(angle)).add(up.cross(across).scale(Math.sin(angle)));
        Gusts.jet(level, neck.add(out.scale(0.4)), out.add(up.scale(0.5)));
        level.playLocalSound(neck.x, neck.y, neck.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.12F, 1.5F + level.getRandom().nextFloat() * 0.2F,
            false);
    }
}
