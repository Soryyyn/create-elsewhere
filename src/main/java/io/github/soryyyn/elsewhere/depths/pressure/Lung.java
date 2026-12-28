package io.github.soryyyn.elsewhere.depths.pressure;

import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a Void Lung holds, and how strained it is, wherever it is: placed, or on a contraption. In the void it fills with vacuum of the
 * strength of its depth, the sooner the deeper, and it strains: it withstands 25 minutes divided by the void's pull there, added up, and
 * then it implodes. Pulled deeper, what it holds gets stronger and less; raised, it keeps both. Out of the void its strain eases off.
 */
public final class Lung {
    /** Ticks it takes to fill just under the islands; at the bottom it is ten times sooner. */
    public static final int FILLS = 6000;
    /** Ticks it withstands just under the islands. */
    private static final int HOLDS = 30000;
    /** Ticks in which all its strain eases off, out of the void. */
    private static final int EASES = 1200;
    /** How strained it is when it starts to creak, and when it starts to hiss. */
    private static final float CREAKS = 0.75F, HISSES = 0.9F;
    private static final int FROSTS = 3;
    static final float SIZE = 1;
    private static final float CAPACITY = SIZE * PressureHolder.PER_SIZE;
    /** How much must have been missing for filling up again to sound full. */
    private static final float REFILLED = 0.1F;
    private static final String PRESSURE = "Pressure", STRAIN = "Strain", FILLING = "Filling",
        FROM_BOTTOM = "FromBottom";

    final Held held = new Held();
    public float strain;
    /** Whether much has been missing since it was last full. */
    private boolean filling;
    /** Whether it has filled up at the bottom of the void. */
    boolean fromBottom;

    static Lung of(CompoundTag saved) {
        Lung lung = new Lung();
        lung.held.read(saved, PRESSURE, CAPACITY);
        lung.strain = saved.getFloatOr(STRAIN, 0);
        lung.filling = saved.getBooleanOr(FILLING, false);
        lung.fromBottom = saved.getBooleanOr(FROM_BOTTOM, false);
        return lung;
    }

    void into(CompoundTag saved) {
        held.write(saved, PRESSURE);
        saved.putFloat(STRAIN, strain);
        saved.putBoolean(FILLING, filling);
        saved.putBoolean(FROM_BOTTOM, fromBottom);
    }

    void read(ValueInput view) {
        held.read(view, PRESSURE, Held.BOTTOM, CAPACITY);
        strain = view.getFloatOr(STRAIN, 0);
        filling = view.getBooleanOr(FILLING, false);
        fromBottom = view.getBooleanOr(FROM_BOTTOM, false);
    }

    void write(ValueOutput view) {
        held.write(view, PRESSURE);
        view.putFloat(STRAIN, strain);
        view.putBoolean(FILLING, filling);
        view.putBoolean(FROM_BOTTOM, fromBottom);
    }

    /** The lung's block as it shows what it holds and whether it strains. */
    public BlockState shown(BlockState state) {
        return state.setValue(VoidLungBlock.DIAL, PressureHolder.dial((float) held.amount() / CAPACITY)).setValue(VoidLungBlock.STRAINED, strain >= CREAKS);
    }

    /** One tick where it is, with what it sounds and shows. True once it implodes. */
    boolean tick(ServerLevel level, Vec3 at) {
        if (!Pressure.inVoid(level, at.y)) {
            fromBottom &= !held.isEmpty();
            strain = Math.max(0, strain - 1F / EASES);
            return false;
        }
        float pressing = Pressure.at(level, at.y);
        int strength = Pressure.strength(pressing);
        held.deepen(strength);
        RandomSource random = level.getRandom();
        double missing = CAPACITY - held.amount();
        if (missing > 0 && held.accepts(strength)) {
            // it tops itself up within a tick of an engine or pump drawing on it: only a real refill sounds full
            filling |= missing > REFILLED;
            held.add(strength, Math.min(missing, CAPACITY * pressing / FILLS));
            missing = CAPACITY - held.amount();
            if (missing <= 0 && filling) {
                filling = false;
                sound(level, at, ElsewhereSounds.VOID_LUNG_FULL, 1.5F, 0.8F);
            }
            if (missing > 0 && random.nextFloat() < 0.15F + pressing * 0.05F)
                drawIn(level, at, random, 1.2);
        }
        fromBottom |= missing <= 0 && strength == Held.BOTTOM;
        strain += pressing / HOLDS;
        if (strain >= HISSES && random.nextInt(10) == 0) {
            sound(level, at, ElsewhereSounds.VOID_LUNG_HISS, 1.2F, 0.6F + random.nextFloat() * 0.3F);
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 6, 0.3, 0.3, 0.3, 0.05);
        }
        if (strain >= CREAKS && random.nextInt(Math.round(Mth.lerp((strain - CREAKS) / (1 - CREAKS), 40, 6))) == 0)
            sound(level, at, ElsewhereSounds.CONTRAPTION_CREAK, 2, 0.8F + strain * 0.5F);
        return strain >= 1;
    }

    /** It caves in, and the void rushes into where it was. */
    static void implode(ServerLevel level, Vec3 at, BlockState state) {
        RandomSource random = level.getRandom();
        sound(level, at, ElsewhereSounds.VOID_LUNG_IMPLODE, 4, 0.7F);
        sound(level, at, SoundEvents.GLASS_BREAK, 2, 0.5F);
        for (int i = 0; i < 80; i++)
            drawIn(level, at, random, 4);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 40, 0.4, 0.4, 0.4, 0.1);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        freeze(level, at);
    }

    /** In the near vacuum it leaves, water boils and freezes at once, and so does whoever stands close. */
    private static void freeze(ServerLevel level, Vec3 at) {
        BlockPos middle = BlockPos.containing(at);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-FROSTS, -FROSTS, -FROSTS), middle.offset(FROSTS, FROSTS, FROSTS)))
            if (pos.distSqr(middle) <= FROSTS * FROSTS && level.getFluidState(pos).isSourceOfType(Fluids.WATER)
                && level.getBlockState(pos).is(Blocks.WATER)) {
                level.setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
                level.scheduleTick(pos, Blocks.FROSTED_ICE, Mth.nextInt(level.getRandom(), 60, 120));
            }
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(middle).inflate(FROSTS)))
            near.setTicksFrozen(near.getTicksRequiredToFreeze() + 100);
        level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 60, 1.5, 1.5, 1.5, 0.05);
    }

    /** A portal speck that starts so far off and is drawn into the middle. */
    static void drawIn(ServerLevel level, Vec3 at, RandomSource random, double far) {
        Vec3 from = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(far);
        // a portal speck also starts a block higher, so it comes from below as often as from above
        level.sendParticles(ParticleTypes.PORTAL, at.x, at.y, at.z, 0, from.x, from.y - 0.5, from.z, 1);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }
}
