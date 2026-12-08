package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.Bees;
import io.github.soryyyn.sticky.client.BeeVariantTextures;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Bee variants with Fresh Animations (Entity Model Features + Entity Texture Features): turns the pack on, puts a row
 * of each bee out flying in a glass box, and takes screenshots by day and night. Checks the variant textures still get
 * made from the pack's bee textures. Runs only with {@code -PfreshAnimations=<the pack's zip>}, which it copies into the
 * run's resourcepacks (the run folder starts empty).
 */
public class FreshAnimationsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final List<BeeVariant> ROW = List.of(BeeVariant.COMMON, BeeVariant.WARM, BeeVariant.COLD,
        BeeVariant.CHERRY, BeeVariant.SWAMP, BeeVariant.CRIMSON, BeeVariant.WARPED, BeeVariant.END);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        if (!FabricLoader.getInstance().isModLoaded("entity_model_features")) {
            LOGGER.info("Fresh Animations test skipped: Entity Model Features is not installed");
            return;
        }
        List<String> failures = new ArrayList<>();
        Path zip = Path.of(System.getProperty("create_sticky.freshAnimationsPack", ""));
        String pack = context.computeOnClient(mc -> {
            try {
                Files.createDirectories(mc.getResourcePackDirectory());
                Files.copy(zip, mc.getResourcePackDirectory().resolve("FreshAnimations.zip"),
                    StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            mc.getResourcePackRepository().reload();
            return mc.getResourcePackRepository().getAvailableIds().stream()
                .filter(id -> id.toLowerCase().contains("freshanimations")).findFirst().orElse(null);
        });
        if (pack == null)
            throw new AssertionError("Fresh Animations test failed: the pack isn't there: " + zip);
        CompletableFuture<Void> reload = context.computeOnClient(mc -> {
            List<String> selected = new ArrayList<>(mc.getResourcePackRepository().getSelectedIds());
            selected.add(pack);
            mc.getResourcePackRepository().setSelected(selected);
            return mc.reloadResourcePacks();
        });
        context.waitFor(mc -> reload.isDone(), 2400);
        context.waitTicks(20);
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "fill -8 " + Y + " -8 8 " + (Y + 8) + " 8 minecraft:air",
                "fill -7 " + Y + " -4 7 " + (Y + 5) + " 2 minecraft:glass hollow",
                "fill -6 " + Y + " -3 6 " + Y + " 1 minecraft:smooth_stone"))
                server.runCommand(command);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                for (int i = 0; i < ROW.size(); i++) {
                    double x = -4.55 + 1.3 * i;
                    bee(level, new Vec3(x, Y1 + 1.2, -1), ROW.get(i), true);
                    bee(level, new Vec3(x, Y1 + 2.6, -2), ROW.get(i), false);
                }
            });
            context.waitTicks(20);
            for (BeeVariant variant : ROW) {
                if (variant == BeeVariant.COMMON)
                    continue;
                Identifier vanilla = Identifier.withDefaultNamespace("textures/entity/bee/bee.png");
                BeeVariantTextures.Textures textures = context.computeOnClient(mc -> BeeVariantTextures.get(vanilla, variant));
                if (!textures.texture().getPath().startsWith("dynamic/bee/"))
                    failures.add(variant + " isn't recolored: " + textures.texture());
            }
            Vec3 feet = new Vec3(0, Y1 + 0.6, 5.5);
            Vec3 target = new Vec3(0, Y1 + 1.6, -1);
            shot(context, server, "fresh_bees_day", feet, target);
            context.waitTicks(7);
            context.takeScreenshot("fresh_bees_day_later");
            shot(context, server, "fresh_bees_overworld", new Vec3(-2, Y1 + 1, 2.2), new Vec3(-2, Y1 + 1.6, -1));
            shot(context, server, "fresh_bees_nether_end", new Vec3(2.6, Y1 + 1, 2.2), new Vec3(2.6, Y1 + 1.6, -1));
            server.runCommand("time set 18000");
            shot(context, server, "fresh_bees_night", feet, target);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Fresh Animations test failed: " + failures);
        LOGGER.info("Fresh Animations test passed");
    }

    /** A bee hanging still (no AI, wings still beat) or flying about the box. */
    private static void bee(ServerLevel level, Vec3 pos, BeeVariant variant, boolean still) {
        Bee bee = EntityTypes.BEE.create(level, EntitySpawnReason.COMMAND);
        bee.snapTo(pos.x, pos.y, pos.z, 0, 0);
        bee.setYHeadRot(0);
        bee.setYBodyRot(0);
        bee.setNoAi(still);
        bee.setNoGravity(still);
        level.addFreshEntity(bee);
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
