package io.github.soryyyn.sticky.honey;

import io.github.soryyyn.sticky.CreateSticky;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

/**
 * Molten Wax and Liquid Magma are thick ({@link #THICK}): in them you get Slowness, swim slowly and sink very slowly.
 * Otherwise Molten Wax is water, as Create's honey is (you swim and can drown in it, it puts fires out), and Liquid
 * Magma is lava (it sets you on fire and burns you); their fluid tags say so.
 */
public final class ThickFluids {
    public static final TagKey<Fluid> THICK = TagKey.create(Registries.FLUID, CreateSticky.asResource("thick"));
    /** How much of its sideways speed a swimmer keeps each tick, on top of the water's or lava's own drag. */
    private static final double DRAG = 0.75;
    /** The fastest it sinks, in blocks a tick (in water or lava about 0.02, diving 0.1). */
    public static final double SINK = 0.01;
    /** How much of its speed up a swimmer keeps each tick: a jump out at the edge (0.3) is left alone. */
    private static final double RISE = 0.6;
    private static final double JUMP_OUT = 0.25;
    /** Slowness II, for this many ticks, topped up when nearly out. */
    private static final int SLOWNESS_TICKS = 40;

    private ThickFluids() {
    }

    /** Whether {@code entity}'s feet or eyes are in a thick fluid. */
    public static boolean isIn(Entity entity) {
        Level level = entity.level();
        return level.getFluidState(entity.blockPosition()).is(THICK)
            || level.getFluidState(BlockPos.containing(entity.getEyePosition())).is(THICK);
    }

    /**
     * After {@code entity} swam a tick: slower sideways and up, and it sinks very slowly. Runs where the entity moves,
     * so on the player's own client too.
     */
    public static void drag(LivingEntity entity) {
        if (!isIn(entity))
            return;
        Vec3 motion = entity.getDeltaMovement();
        double y = motion.y < -SINK ? -SINK : motion.y > 0 && motion.y < JUMP_OUT ? motion.y * RISE : motion.y;
        entity.setDeltaMovement(motion.x * DRAG, y, motion.z * DRAG);
    }

    /** Each tick on the server: Slowness II while in a thick fluid, unless it is slowed more already. */
    public static void slow(LivingEntity entity) {
        if (entity.level().isClientSide() || !isIn(entity))
            return;
        MobEffectInstance slowness = entity.getEffect(MobEffects.SLOWNESS);
        if (slowness == null || slowness.getAmplifier() <= 1 && slowness.getDuration() < SLOWNESS_TICKS / 2)
            entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SLOWNESS_TICKS, 1, false, false, true));
    }
}
