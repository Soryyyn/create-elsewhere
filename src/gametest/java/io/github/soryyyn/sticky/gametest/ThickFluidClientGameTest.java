package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.honey.ThickFluids;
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
 * Molten Wax is water like Create's honey (you swim in it, it puts fire out) and Liquid Magma is lava (it sets you on
 * fire and burns you, water hardens it into magma blocks); both are thick: Slowness II, and you sink very slowly.
 */
public class ThickFluidClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    /** The pools: 3 by 3, 4 deep, their top level with the floor; wax at x 0..2, magma at x 5..7. */
    private static final int WAX_X = 0, MAGMA_X = 5;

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
                pool(WAX_X, "create_sticky:molten_wax"), pool(MAGMA_X, "create_sticky:liquid_magma"),
                "tp @a 3 " + (Y + 1) + " 8"))
                server.runCommand(command);
            server.runOnServer(s -> {
                check(StickyFluids.MOLTEN_WAX.defaultFluidState().is(FluidTags.WATER)
                    && StickyFluids.FLOWING_MOLTEN_WAX.defaultFluidState().is(FluidTags.WATER),
                    "Molten Wax is water, like Create's honey");
                check(StickyFluids.LIQUID_MAGMA.defaultFluidState().is(FluidTags.LAVA)
                    && StickyFluids.FLOWING_LIQUID_MAGMA.defaultFluidState().is(FluidTags.LAVA),
                    "Liquid Magma is lava");
            });
            // a zombie in each, under the surface (zombies don't swim up)
            server.runCommand("summon minecraft:zombie " + (WAX_X + 1.5) + " " + (Y - 2) + " 1.5 {PersistenceRequired:1b}");
            server.runCommand("summon minecraft:zombie " + (MAGMA_X + 1.5) + " " + (Y - 2) + " 1.5 {PersistenceRequired:1b}");
            context.waitTicks(10);

            double[] waxY = new double[1];
            server.runOnServer(s -> waxY[0] = zombie(s, WAX_X).getY());
            for (int i = 0; i < 10; i++) {
                context.waitTicks(1);
                server.runOnServer(s -> {
                    for (int x : new int[] {WAX_X, MAGMA_X}) {
                        Zombie zombie = zombie(s, x);
                        if (zombie.getDeltaMovement().y < -ThickFluids.SINK - 1e-6)
                            check(false, "sinks no faster than " + ThickFluids.SINK + " a tick: "
                                + zombie.getDeltaMovement().y + " at x " + x);
                    }
                });
            }
            server.runOnServer(s -> {
                Zombie wax = zombie(s, WAX_X);
                check(wax.isInWater() && !wax.isOnFire(), "in Molten Wax: in water, not burning");
                check(slownessII(wax), "Molten Wax slows: " + wax.getEffect(MobEffects.SLOWNESS));
                check(waxY[0] - wax.getY() <= 10 * ThickFluids.SINK + 0.05, "sinks very slowly: "
                    + waxY[0] + " -> " + wax.getY());
                Zombie magma = zombie(s, MAGMA_X);
                check(magma.isInLava() && magma.isOnFire(), "in Liquid Magma: in lava and on fire");
                check(magma.getHealth() < magma.getMaxHealth(), "Liquid Magma burns: " + magma.getHealth());
                check(slownessII(magma), "Liquid Magma slows: " + magma.getEffect(MobEffects.SLOWNESS));
                look(player(s), new Vec3(3.5, Y + 3.5, 7.5), new Vec3(3.5, Y - 1, 1.5));
            });
            // water beside a source of it: a magma block (lava would make obsidian)
            server.runCommand("setblock " + (MAGMA_X + 3) + " " + Y + " 1 minecraft:water");
            context.waitTicks(2);
            server.runOnServer(s -> check(s.overworld().getBlockState(new net.minecraft.core.BlockPos(MAGMA_X + 2, Y, 1))
                .is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK), "water hardens Liquid Magma into a magma block: "
                + s.overworld().getBlockState(new net.minecraft.core.BlockPos(MAGMA_X + 2, Y, 1))));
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
