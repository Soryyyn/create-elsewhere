package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.Bees;
import io.github.soryyyn.sticky.client.BeeVariantTextures;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * A look at the bee variants: a row of each (common, warm, cold, cherry, swamp, lush, crimson, warped, End, Sculk), as
 * they are, angry with nectar, and as babies; by day and by night, where Nether, End and Sculk bees' eyes glow. Then
 * the common, lush and Sculk bee side by side. Checks the recolored
 * textures (and their glow) get made.
 */
public class BeeLookClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final List<BeeVariant> ROW = List.of(BeeVariant.COMMON, BeeVariant.WARM, BeeVariant.COLD,
        BeeVariant.CHERRY, BeeVariant.SWAMP, BeeVariant.LUSH, BeeVariant.CRIMSON, BeeVariant.WARPED, BeeVariant.END,
        BeeVariant.SCULK);
    private static final List<BeeVariant> TRIO = List.of(BeeVariant.COMMON, BeeVariant.LUSH, BeeVariant.SCULK);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        List<String> failures = new ArrayList<>();
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "fill -8 " + Y + " -8 8 " + Y + " 8 minecraft:smooth_stone",
                "fill -8 " + Y1 + " -8 8 " + (Y + 10) + " 8 minecraft:air"))
                server.runCommand(command);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                for (int i = 0; i < ROW.size(); i++) {
                    double x = -5.85 + 1.3 * i;
                    bee(level, new Vec3(x, Y1 + 0.8, 0), ROW.get(i), false, false);
                    bee(level, new Vec3(x, Y1 + 2, -1.5), ROW.get(i), true, false);
                    bee(level, new Vec3(x, Y1 + 0.1, 1.5), ROW.get(i), false, true);
                }
            });
            context.waitTicks(20);
            for (BeeVariant variant : ROW) {
                if (variant == BeeVariant.COMMON)
                    continue;
                for (String name : List.of("bee", "bee_angry_nectar", "bee_baby")) {
                    Identifier vanilla = Identifier.withDefaultNamespace("textures/entity/bee/" + name + ".png");
                    BeeVariantTextures.Textures textures = context.computeOnClient(
                        mc -> BeeVariantTextures.get(vanilla, variant));
                    if (!textures.texture().getPath().startsWith("dynamic/bee/" + variant.getSerializedName()))
                        failures.add(variant + " " + name + " isn't recolored: " + textures.texture());
                    boolean glows = variant.kind() != BeeVariant.Kind.COMMON || variant == BeeVariant.SCULK;
                    if ((textures.glow() != null) != glows)
                        failures.add(variant + " " + name + (textures.glow() == null ? " has no glow" : " glows"));
                }
            }
            boolean seen = context.computeOnClient(mc -> {
                int variants = 0;
                for (var entity : mc.level.entitiesForRendering())
                    if (entity instanceof Bee bee && Bees.variant(bee) != BeeVariant.COMMON)
                        variants++;
                return variants == 27;
            });
            if (!seen)
                failures.add("the client doesn't see the 27 variant bees");
            Vec3 feet = new Vec3(0, Y1 + 0.8, 9.5);
            Vec3 target = new Vec3(0, Y1 + 1.1, -0.2);
            shot(context, server, "bee_variants_day", feet, target);
            shot(context, server, "bee_variants_overworld", new Vec3(-1.95, Y1 + 0.5, 3.6), new Vec3(-1.95, Y1 + 1, 0));
            shot(context, server, "bee_variants_nether_end_sculk", new Vec3(3.9, Y1 + 0.5, 3.6), new Vec3(3.9, Y1 + 1, 0));
            server.runCommand("time set 18000");
            shot(context, server, "bee_variants_night", feet, target);
            server.runCommand("time set 6000");
            server.runOnServer(s -> {
                // gone without the poof of dying
                s.overworld().getEntities(EntityTypes.BEE, bee -> true).forEach(Bee::discard);
                for (int i = 0; i < TRIO.size(); i++) {
                    double x = -1.3 + 1.3 * i;
                    bee(s.overworld(), new Vec3(x, Y1 + 0.8, 0), TRIO.get(i), false, false);
                    bee(s.overworld(), new Vec3(x, Y1 + 2, -1.5), TRIO.get(i), true, false);
                    bee(s.overworld(), new Vec3(x, Y1 + 0.1, 1.5), TRIO.get(i), false, true);
                }
            });
            shot(context, server, "bee_trio_day", new Vec3(0, Y1 + 0.5, 3.6), new Vec3(0, Y1 + 1, 0));
            server.runCommand("time set 18000");
            shot(context, server, "bee_trio_night", new Vec3(0, Y1 + 0.5, 3.6), new Vec3(0, Y1 + 1, 0));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Bee look test failed: " + failures);
        LOGGER.info("Bee look test passed");
    }

    private static void bee(ServerLevel level, Vec3 pos, BeeVariant variant, boolean angryWithNectar, boolean baby) {
        Bee bee = EntityTypes.BEE.create(level, EntitySpawnReason.COMMAND);
        bee.snapTo(pos.x, pos.y, pos.z, 0, 0);
        bee.setYHeadRot(0);
        bee.setYBodyRot(0);
        bee.setNoAi(true);
        bee.setNoGravity(true);
        if (baby)
            bee.setBaby(true);
        level.addFreshEntity(bee);
        if (angryWithNectar) {
            // nectar is private: set it the way a saved bee loads
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            bee.saveWithoutId(out);
            CompoundTag tag = out.buildResult();
            tag.putBoolean(Bee.TAG_HAS_NECTAR, true);
            bee.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
            bee.setPersistentAngerEndTime(level.getGameTime() + 1_000_000);
        }
        Bees.setVariant(bee, variant);
    }

    private static void shot(ClientGameTestContext context, TestServerContext server, String name, Vec3 feet,
        Vec3 target) {
        server.runOnServer(s -> {
            ServerPlayer player = player(s);
            Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
            Vec3 d = target.subtract(eye);
            float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
            float pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
        });
        context.waitTicks(30);
        context.takeScreenshot(name);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }
}
