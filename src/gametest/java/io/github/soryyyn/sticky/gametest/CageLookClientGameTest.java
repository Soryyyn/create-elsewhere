package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.CagedBeeItem;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * A look at the Bee Cage, for the screenshots: an empty cage and a caged bee of each variant in item frames on a wall,
 * some on the ground, one in hand with the rest in the hotbar, by day and at night.
 */
public class CageLookClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final List<BeeVariant> ROW = List.of(BeeVariant.COMMON, BeeVariant.WARM, BeeVariant.COLD,
        BeeVariant.CHERRY, BeeVariant.SWAMP, BeeVariant.CRIMSON, BeeVariant.WARPED, BeeVariant.END);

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
                "fill -8 " + Y + " -8 8 " + (Y + 8) + " 8 minecraft:air",
                "fill -8 " + Y + " -8 8 " + Y + " 8 minecraft:smooth_stone",
                "fill -5 " + Y1 + " -3 5 " + (Y1 + 2) + " -3 minecraft:spruce_planks"))
                server.runCommand(command);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                List<ItemStack> stacks = new ArrayList<>();
                stacks.add(new ItemStack(StickyItems.BEE_CAGE));
                for (BeeVariant variant : ROW)
                    stacks.add(CagedBeeItem.of(variant));
                for (int i = 0; i < stacks.size(); i++) {
                    int x = -4 + i;
                    frame(level, x, i % 2 == 0 ? Y1 + 1 : Y1, stacks.get(i));
                }
                drop(level, new Vec3(-1, Y1, 0.5), CagedBeeItem.of(BeeVariant.COMMON));
                drop(level, new Vec3(0.2, Y1, 0.8), CagedBeeItem.of(BeeVariant.CRIMSON));
                drop(level, new Vec3(1.4, Y1, 0.4), new ItemStack(StickyItems.BEE_CAGE));
                ServerPlayer player = player(s);
                for (int i = 0; i < 9; i++)
                    player.getInventory().setItem(i, stacks.get(i).copy());
            });
            context.waitTicks(20);
            shot(context, server, "cage_wall", new Vec3(0.5, Y1 - 0.2, 1.8), new Vec3(0.5, Y1 + 1, -2.5));
            shot(context, server, "cage_wall_left", new Vec3(-2.5, Y1 - 0.6, -0.4), new Vec3(-2.5, Y1 + 1, -2.5));
            shot(context, server, "cage_wall_right", new Vec3(2.5, Y1 - 0.6, -0.4), new Vec3(2.5, Y1 + 1, -2.5));
            close(context, server, "cage_close_common", -3, Y1);
            close(context, server, "cage_close_cherry", 0, Y1 + 1);
            close(context, server, "cage_close_crimson", 2, Y1 + 1);
            shot(context, server, "cage_ground", new Vec3(0.2, Y1 + 0.2, 2.6), new Vec3(0.2, Y1, 0.6));
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            select(context, 1);
            shot(context, server, "cage_hand", new Vec3(0.5, Y1, 3), new Vec3(0.5, Y1 + 1.4, 8));
            select(context, 6);
            context.takeScreenshot("cage_hand_crimson");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            select(context, 1);
            context.takeScreenshot("cage_third_person");
            context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
            server.runCommand("time set 18000");
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            shot(context, server, "cage_wall_night", new Vec3(2.5, Y1 - 0.6, -0.4), new Vec3(2.5, Y1 + 1, -2.5));
        }
        LOGGER.info("Cage look test passed");
    }

    /** Right in front of the item frame at x, y, a bit to the side. */
    private static void close(ClientGameTestContext context, TestServerContext server, String name, int x, int y) {
        Vec3 item = new Vec3(x + 0.5, y + 0.5, -1.95);
        shot(context, server, name, item.add(0.25, -1.62 + 0.1, 0.75), item);
    }

    private static void select(ClientGameTestContext context, int slot) {
        context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(slot));
        context.waitTicks(15);
    }

    private static void frame(ServerLevel level, int x, int y, ItemStack stack) {
        ItemFrame frame = new ItemFrame(level, new net.minecraft.core.BlockPos(x, y, -2), Direction.SOUTH);
        frame.setItem(stack, false);
        level.addFreshEntity(frame);
    }

    private static void drop(ServerLevel level, Vec3 pos, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, pos.x, pos.y, pos.z, stack, 0, 0, 0);
        item.setNeverPickUp();
        item.setUnlimitedLifetime();
        level.addFreshEntity(item);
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
