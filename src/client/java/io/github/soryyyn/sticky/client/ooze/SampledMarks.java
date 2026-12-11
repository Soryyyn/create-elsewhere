package io.github.soryyyn.sticky.client.ooze;

import io.github.soryyyn.sticky.ooze.Cloning;
import io.github.soryyyn.sticky.ooze.OozeSyringeItem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

/**
 * While a player holds an Ooze Syringe, the mobs it already took a sample from drip ooze-green specks above their
 * heads, so a herd shows which ones are done.
 */
public final class SampledMarks {
    private static final DustParticleOptions SPECK = new DustParticleOptions(0x76C481, 1.4f);
    private static final double RANGE = 16;

    private SampledMarks() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(SampledMarks::tick);
    }

    private static void tick(Minecraft minecraft) {
        Player player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.isPaused() || player.tickCount % 4 != 0)
            return;
        if (!(player.getMainHandItem().getItem() instanceof OozeSyringeItem)
            && !(player.getOffhandItem().getItem() instanceof OozeSyringeItem))
            return;
        RandomSource random = minecraft.level.getRandom();
        for (Mob mob : minecraft.level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RANGE),
            Cloning::isSampled)) {
            if (random.nextInt(2) != 0)
                continue;
            double spread = mob.getBbWidth() * 0.3;
            minecraft.level.addParticle(SPECK, mob.getX() + (random.nextDouble() - 0.5) * spread,
                mob.getY() + mob.getBbHeight() + 0.3, mob.getZ() + (random.nextDouble() - 0.5) * spread, 0, -0.02, 0);
        }
    }
}
