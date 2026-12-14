package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.honey.ElsewhereFluids;
import io.github.soryyyn.elsewhere.honey.ThickFluids;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Molten Wax is water like Create's honey (you swim in it, it puts fire out), and thick: Slowness II, and you sink very
 * slowly.
 */
public class ThickFluidClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    /** The pool: 3 by 3, 4 deep, its top level with the floor, at x 0..2. */
    private static final int WAX_X = 0;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode creative @a",
                "fill -3 " + (Y - 5) + " -3 10 " + Y + " 5 minecraft:smooth_stone",
                "fill -3 " + (Y + 1) + " -3 10 " + (Y + 8) + " 5 minecraft:air",
                pool(WAX_X, "create_elsewhere:molten_wax"),
                "tp @a 3 " + (Y + 1) + " 8"))
                server.runCommand(command);
            server.runOnServer(s -> {
                check(ElsewhereFluids.MOLTEN_WAX.defaultFluidState().is(FluidTags.WATER)
                    && ElsewhereFluids.FLOWING_MOLTEN_WAX.defaultFluidState().is(FluidTags.WATER),
                    "Molten Wax is water, like Create's honey");
            });
            // a zombie in it, under the surface (zombies don't swim up)
            server.runCommand("summon minecraft:zombie " + (WAX_X + 1.5) + " " + (Y - 2) + " 1.5 {PersistenceRequired:1b}");
            context.waitTicks(10);

            double[] waxY = new double[1];
            server.runOnServer(s -> waxY[0] = zombie(s, WAX_X).getY());
            for (int i = 0; i < 10; i++) {
                context.waitTicks(1);
                server.runOnServer(s -> {
                    Zombie zombie = zombie(s, WAX_X);
                    if (zombie.getDeltaMovement().y < -ThickFluids.SINK - 1e-6)
                        check(false, "sinks no faster than " + ThickFluids.SINK + " a tick: "
                            + zombie.getDeltaMovement().y);
                });
            }
            server.runOnServer(s -> {
                Zombie wax = zombie(s, WAX_X);
                check(wax.isInWater() && !wax.isOnFire(), "in Molten Wax: in water, not burning");
                check(slownessII(wax), "Molten Wax slows: " + wax.getEffect(MobEffects.SLOWNESS));
                check(waxY[0] - wax.getY() <= 10 * ThickFluids.SINK + 0.05, "sinks very slowly: "
                    + waxY[0] + " -> " + wax.getY());
                look(player(s), new Vec3(1.5, Y + 3.5, 7.5), new Vec3(1.5, Y - 1, 1.5));
            });
            context.waitTicks(10);
            context.takeScreenshot("thick_fluids");
        }
        if (!failures.isEmpty())
            throw new AssertionError("Thick fluid test failed: " + failures);
        LOGGER.info("Thick fluid test done");
    }

    private static String pool(int x, String fluid) {
        return "fill " + x + " " + (Y - 3) + " 0 " + (x + 2) + " " + Y + " 2 " + fluid;
    }

    private static Zombie zombie(MinecraftServer s, int x) {
        return s.overworld().getEntitiesOfClass(Zombie.class, new AABB(x - 0.5, Y - 6, -1, x + 3.5, Y + 3, 4))
            .getFirst();
    }

    private static boolean slownessII(Zombie zombie) {
        MobEffectInstance slowness = zombie.getEffect(MobEffects.SLOWNESS);
        return slowness != null && slowness.getAmplifier() == 1;
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Math.atan2(-d.x, d.z) * 180 / Math.PI);
        float pitch = (float) (-Math.atan2(d.y, d.horizontalDistance()) * 180 / Math.PI);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }
}
