package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.sticky.client.soles.StickySolesClient;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.soles.StickySoles;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Sticky Soles: a player standing still near the edge of a platform spinning on a mechanical bearing stays on the same
 * spot of it with honeyed boots (and uses one coat for the ride); without, logs how far they slide.
 */
public class SolesClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos BEARING = new BlockPos(0, Y1, 0);
    private static final int RPM = 256;
    private static final Vec3 STAND = new Vec3(2.5, Y1 + 3, 0.5);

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
                "fill -8 " + Y + " -8 8 " + Y + " 8 minecraft:smooth_stone",
                "fill -8 " + Y1 + " -8 8 " + (Y + 10) + " 8 minecraft:air",
                "setblock 0 " + Y + " 0 create:creative_motor[facing=up]",
                "setblock 0 " + Y1 + " 0 create:mechanical_bearing[facing=up]",
                // slime holds the platform together when it is assembled
                "fill -2 " + (Y1 + 1) + " -2 2 " + (Y1 + 1) + " 2 minecraft:slime_block",
                "fill -2 " + (Y1 + 2) + " -2 2 " + (Y1 + 2) + " 2 minecraft:oak_planks"))
                server.runCommand(command);
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.setGameMode(GameType.SURVIVAL);
                ItemStack boots = new ItemStack(Items.IRON_BOOTS);
                boots.set(StickyDataComponents.STICKY_SOLES, StickySoles.RIDES);
                player.setItemSlot(EquipmentSlot.FEET, boots);
                player.teleportTo(s.overworld(), STAND.x, STAND.y, STAND.z, Set.of(), 90, 40, true);
                if (s.overworld().getBlockEntity(BEARING.below()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(RPM);
            });
            context.waitTicks(20);
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(BEARING) instanceof MechanicalBearingBlockEntity bearing)
                    bearing.assemble();
            });
            context.waitTicks(10);
            check(context.computeOnClient(mc -> StickySolesClient.stuckTo() != null), "the soles stick to the platform");
            Vec3[] start = context.computeOnClient(mc -> {
                AbstractContraptionEntity platform = StickySolesClient.stuckTo();
                return platform == null ? null
                    : new Vec3[] {platform.toLocalVector(mc.player.position(), 1), mc.player.position()};
            });
            context.waitTicks(100);
            if (start != null) {
                double[] moved = context.computeOnClient(mc -> {
                    AbstractContraptionEntity platform = StickySolesClient.stuckTo();
                    if (platform == null)
                        return new double[] {99, 0};
                    return new double[] {platform.toLocalVector(mc.player.position(), 1).distanceTo(start[0]),
                        mc.player.position().distanceTo(start[1])};
                });
                check(moved[0] < 0.3, "standing still, you stay on your spot of the spinning platform: moved "
                    + moved[0] + " on it");
                check(moved[1] > 0.5, "while the platform carries you around: " + moved[1] + " blocks");
            }
            context.takeScreenshot("sticky_soles");
            server.runOnServer(s -> check(StickySoles.rides(player(s).getItemBySlot(EquipmentSlot.FEET))
                == StickySoles.RIDES - 1, "one coat for the ride: "
                + StickySoles.rides(player(s).getItemBySlot(EquipmentSlot.FEET)) + " left"));

            // without honey: how far does Create's own collision let you slide?
            server.runOnServer(s -> player(s).getItemBySlot(EquipmentSlot.FEET).remove(StickyDataComponents.STICKY_SOLES));
            context.waitTicks(5);
            Vec3[] plain = context.computeOnClient(mc -> {
                AbstractContraptionEntity platform = mc.level.getEntitiesOfClass(AbstractContraptionEntity.class,
                    mc.player.getBoundingBox().inflate(4)).stream().findFirst().orElse(null);
                return platform == null ? null : new Vec3[] {platform.toLocalVector(mc.player.position(), 1)};
            });
            context.waitTicks(100);
            context.runOnClient(mc -> {
                AbstractContraptionEntity platform = mc.level.getEntitiesOfClass(AbstractContraptionEntity.class,
                    mc.player.getBoundingBox().inflate(6)).stream().findFirst().orElse(null);
                LOGGER.info("without sticky soles: {}", platform == null || plain == null ? "thrown off the platform"
                    : "slid " + platform.toLocalVector(mc.player.position(), 1).distanceTo(plain[0]) + " on it");
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Soles test failed: " + failures);
        LOGGER.info("Soles test passed");
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }
}
