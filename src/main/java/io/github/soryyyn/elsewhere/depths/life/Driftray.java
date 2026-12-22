package io.github.soryyyn.elsewhere.depths.life;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Glides in wide rounds under the islands, and minds nobody. */
public class Driftray extends Drifter {
    private static final double SPEED = 0.19;
    private @Nullable Vec3 middle;
    private double radius, turn;

    public Driftray(EntityType<? extends Driftray> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 14);
    }

    @Override
    protected Vec3 wish() {
        if (middle == null || horizontalCollision || verticalCollision || random.nextInt(900) == 0) {
            radius = 12 + random.nextDouble() * 14;
            turn = random.nextDouble() * Math.TAU;
            middle = position().subtract(Math.cos(turn) * radius, 0, Math.sin(turn) * radius);
        }
        turn += SPEED / radius;
        Vec3 next = middle.add(Math.cos(turn + 0.25) * radius, Math.sin(turn * 2) * 4, Math.sin(turn + 0.25) * radius);
        return next.subtract(position()).normalize().scale(SPEED);
    }

    @Override
    protected double agility() {
        return 0.08;
    }
}
