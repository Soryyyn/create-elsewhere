package io.github.soryyyn.elsewhere.client.gloam;

import io.github.soryyyn.elsewhere.gloam.Cloning;
import io.github.soryyyn.elsewhere.gloam.SamplingSyringeItem;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * Shows which mobs the Sampling Syringe already took a sample from: now and then a gloam-green speck drips above one, and
 * while the player holds a syringe they drip a lot more and the ones in sight get a quiet green outline, so a herd
 * shows which ones are done.
 */
public final class SampledMarks {
    /** A dark gloam green: there, but quieter than the glowing effect's white. */
    private static final int OUTLINE = 0xFF438950;
    private static final DustParticleOptions SPECK = new DustParticleOptions(0x76C481, 1.4f);
    private static final double RANGE = 16;
    private static final Set<Entity> OUTLINED = Collections.newSetFromMap(new WeakHashMap<>());

    private SampledMarks() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(SampledMarks::tick);
    }

    /** The outline colour to draw {@code entity} with, or 0 for none. */
    public static int outline(Entity entity) {
        return OUTLINED.contains(entity) ? OUTLINE : 0;
    }

    private static void tick(Minecraft minecraft) {
        Player player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            OUTLINED.clear();
            return;
        }
        if (minecraft.isPaused())
            return;
        boolean holding = player.getMainHandItem().getItem() instanceof SamplingSyringeItem
            || player.getOffhandItem().getItem() instanceof SamplingSyringeItem;
        if (!holding)
            OUTLINED.clear();
        if (player.tickCount % (holding ? 2 : 10) != 0)
            return;
        OUTLINED.clear();
        RandomSource random = level.getRandom();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RANGE),
            Cloning::isSampled)) {
            if (holding && player.hasLineOfSight(mob))
                OUTLINED.add(mob);
            if (random.nextInt(holding ? 2 : 4) == 0)
                speck(level, mob, random);
            if (holding && random.nextInt(5) == 0)
                level.addParticle(ParticleTypes.ITEM_SLIME, mob.getRandomX(0.6), mob.getRandomY(),
                    mob.getRandomZ(0.6), 0, 0, 0);
        }
    }

    private static void speck(ClientLevel level, Mob mob, RandomSource random) {
        double spread = mob.getBbWidth() * 0.3;
        level.addParticle(SPECK, mob.getX() + (random.nextDouble() - 0.5) * spread,
            mob.getY() + mob.getBbHeight() + 0.3, mob.getZ() + (random.nextDouble() - 0.5) * spread, 0, -0.02, 0);
    }
}
