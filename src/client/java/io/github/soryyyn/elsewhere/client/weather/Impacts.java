package io.github.soryyyn.elsewhere.client.weather;

import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.weather.Comet;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What a comet does to the eyes of who is near: the room shakes and dust falls. */
public final class Impacts {
    private static final double FELT = 48;
    private static final int DUST = 0xFF8F8A99;
    /** It dies down by itself, and starts higher for a large comet. */
    private static float shake, shakeBefore;
    private static WeakReference<ClientLevel> seen = new WeakReference<>(null);

    private Impacts() {
    }

    public static void register() {
        Comet.onImpact = Impacts::hit;
    }

    /** Shakes the view of the player, harder than it may shake already. */
    static void jolt(float hard) {
        shake = Math.max(shake, hard);
    }

    private static void hit(Vec3 at, float hard) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null)
            return;
        float close = hard * (float) Mth.clamp(1 - player.position().distanceTo(at) / (FELT * Math.max(1, hard)), 0, 1);
        jolt(close);
        if (close > 0.3f)
            crumble(minecraft.level, player, Math.min(1, close));
    }

    /** Crumbs and dust fall from the ceiling over the player, and the dust hangs in the air for a while. */
    private static void crumble(ClientLevel level, LocalPlayer player, float close) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < 60 * close; i++) {
            BlockPos.MutableBlockPos pos = BlockPos.containing(player.getX() + random.nextGaussian() * 4, player.getEyeY(), player.getZ() + random.nextGaussian() * 4).mutable();
            for (int up = 0; up < 8 && level.getBlockState(pos).isAir(); up++)
                pos.move(0, 1, 0);
            BlockState ceiling = level.getBlockState(pos);
            if (ceiling.isAir() || !level.getBlockState(pos.below()).isAir())
                continue;
            ParticleOptions falls = switch (i % 4) {
                case 0 -> new BlockParticleOption(ParticleTypes.BLOCK, ceiling);
                case 1 -> new BlockParticleOption(ParticleTypes.FALLING_DUST, ceiling);
                default -> ColorParticleOption.create(ElsewhereParticleTypes.CEILING_DUST, DUST);
            };
            level.addParticle(falls, pos.getX() + random.nextDouble(), pos.getY() - 0.05, pos.getZ() + random.nextDouble(), 0, -0.03 - 0.05 * random.nextDouble(), 0);
        }
    }

    static void tick(ClientLevel level, LocalPlayer player) {
        if (level != seen.get()) {
            seen = new WeakReference<>(level);
            shake = 0;
        }
        shakeBefore = shake;
        shake = shake < 0.01f ? 0 : shake * 0.91f;
    }

    /** Degrees the view is shaken by, for one of two directions. */
    static float shakes(float partialTicks, float time, int which) {
        float now = Mth.lerp(partialTicks, shakeBefore, shake);
        return now * (which == 0 ? 7 : 5) * Mth.sin(time * (which == 0 ? 47 : 39)) * Mth.cos(time * (which == 0 ? 13 : 17));
    }
}
