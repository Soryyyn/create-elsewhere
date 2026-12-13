package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.droneport.DroneportBlockEntity;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;

/**
 * Every block and item the mod added in the current build steps, labelled, in one place: cloning (the Cloning Chamber
 * and the Mysterious Ooze bucket), the wax blocks (step 2: Wax Recorder empty, loaded and recording, Cylinder Player empty and loaded, Molten Wax still and
 * flowing), the drones (step 3: the Droneport bare and with each module, filling with wax from left to right, the
 * Wax Drone and the module items), the syringes and Slimeline power (a half charged Slime Accumulator, pylons with a
 * Squeezer and an Ooze Engine on them, a full hose and a half-filled one, the Slimeline item). Screenshots: everything,
 * each row up close, the full and the half-full Droneport close. Each build step adds its blocks here.
 */
public class TextureGalleryClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            int row = Y + 1;
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode creative @a",
                "fill -12 " + (Y - 1) + " -4 14 " + (Y + 12) + " 44 minecraft:air",
                "fill -12 " + (Y - 1) + " -4 14 " + Y + " 44 minecraft:smooth_stone",
                // cloning: the back row (z 0)
                "setblock -6 " + row + " 0 create_sticky:cloning_chamber",
                item(-4, row, 0, "mysterious_ooze_bucket"),
                // step 2, wax: the front row (z 8)
                "setblock -6 " + row + " 8 create_sticky:wax_recorder[facing=south]",
                "setblock -4 " + row + " 8 create_sticky:wax_recorder[facing=south,loaded=true]",
                "setblock -2 " + row + " 8 create_sticky:wax_recorder[facing=south,loaded=true,recording=true]",
                "setblock 0 " + row + " 8 create_sticky:cylinder_player[facing=south]",
                "setblock 2 " + row + " 8 create_sticky:cylinder_player[facing=south,loaded=true]",
                "setblock 2 " + row + " 7 create:creative_motor[facing=south]",
                "fill 4 " + Y + " 8 5 " + Y + " 9 create_sticky:molten_wax",
                // a trench for the flowing wax
                "fill 7 " + Y + " 8 9 " + Y + " 8 minecraft:air",
                "setblock 7 " + Y + " 8 create_sticky:molten_wax",
                // step 3, drones: the third row (z 16)
                "setblock -6 " + row + " 16 create_sticky:droneport[facing=south]",
                "setblock -4 " + row + " 16 create_sticky:droneport[facing=south,blaze_module=true]",
                "setblock -2 " + row + " 16 create_sticky:droneport[facing=south,chorus_module=true]",
                "setblock 0 " + row + " 16 create_sticky:droneport[facing=south,compass_module=true]",
                "setblock 2 " + row + " 16 create_sticky:droneport[facing=south,blaze_module=true,chorus_module=true,"
                    + "compass_module=true]",
                item(4, row, "wax_drone"), item(6, row, "blaze_module"),
                item(8, row, "chorus_module"), item(10, row, "compass_module"),
                // the syringes: the fourth row (z 24)
                item(-6, row, 24, "grease_syringe"), item(-4, row, 24, "ooze_syringe"),
                // Slimeline power: the fifth row (z 32)
                "setblock -6 " + row + " 32 create_sticky:slime_accumulator",
                "setblock -4 " + row + " 32 create_sticky:slimeline_pylon",
                "setblock -4 " + row + " 33 create_sticky:squeezer[facing=south]",
                "setblock 0 " + row + " 32 create_sticky:slimeline_pylon",
                "setblock 0 " + row + " 33 create_sticky:ooze_engine[facing=south]",
                "setblock 4 " + row + " 32 create_sticky:slimeline_pylon",
                item(6, row, 32, "slimeline")))
                server.runCommand(command);
            for (Object[] label : new Object[][] {
                {-6, row, 0, "Cloning Chamber"}, {-4, row, 0, "Mysterious Ooze bucket"},
                {-6, row, 8, "Recorder"}, {-4, row, 8, "Recorder loaded"}, {-2, row, 8, "Recorder recording"},
                {0, row, 8, "Player"}, {2, row, 8, "Player loaded"}, {4.5, Y, 8.5, "Molten Wax"},
                {7.5, Y, 8, "Molten Wax flowing"},
                {-6, row, 16, "Droneport"}, {-4, row, 16, "Blaze Module"}, {-2, row, 16, "Chorus Module"},
                {0, row, 16, "Compass Module"}, {2, row, 16, "All modules"}, {4, row, 16, "Wax Drone"},
                {6, row, 16, "Blaze Module item"}, {8, row, 16, "Chorus Module item"}, {10, row, 16, "Compass Module item"},
                {-6, row, 24, "Grease Syringe"}, {-4, row, 24, "Ooze Syringe"},
                {-6, row, 32, "Slime Accumulator"}, {-4, row, 32, "Pylon, Squeezer"}, {0, row, 32, "Pylon, Ooze Engine"},
                {4, row, 32, "Pylon"}, {6, row, 32, "Slimeline"}})
                server.runCommand("summon minecraft:text_display " + (((Number) label[0]).doubleValue() + 0.5) + " "
                    + (((Number) label[1]).intValue() + 1.25) + " " + (((Number) label[2]).doubleValue() + 0.5)
                    + " {text:\"" + label[3] + "\",billboard:\"center\",transformation:{left_rotation:[0f,0f,0f,1f],"
                    + "right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.6f,0.6f,0.6f]}}");
            // the ports fill up from left to right: empty, a quarter, half, three quarters, full
            server.runOnServer(s -> {
                for (int i = 0; i < 5; i++)
                    if (s.overworld().getBlockEntity(new BlockPos(-6 + 2 * i, Y + 1, 16)) instanceof DroneportBlockEntity port)
                        port.wax().fill(port.wax().capacityMillibuckets() * i / 4);
            });
            // the accumulator half charged; a full hose and a half-filled one
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(new BlockPos(-6, row, 32))
                    instanceof io.github.soryyyn.sticky.slimeline.SlimeAccumulatorBlockEntity accumulator)
                    accumulator.charge(accumulator.capacity() / 2);
                var left = (io.github.soryyyn.sticky.slimeline.SlimelinePylonBlockEntity) s.overworld()
                    .getBlockEntity(new BlockPos(-4, row, 32));
                var middle = (io.github.soryyyn.sticky.slimeline.SlimelinePylonBlockEntity) s.overworld()
                    .getBlockEntity(new BlockPos(0, row, 32));
                var right = (io.github.soryyyn.sticky.slimeline.SlimelinePylonBlockEntity) s.overworld()
                    .getBlockEntity(new BlockPos(4, row, 32));
                io.github.soryyyn.sticky.slimeline.SlimelinePylonBlockEntity.connect(left, middle);
                io.github.soryyyn.sticky.slimeline.SlimelinePylonBlockEntity.connect(middle, right);
                left.fill(new BlockPos(4, 0, 0), 1000);
                middle.fill(new BlockPos(4, 0, 0), 50);
            });
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(s.overworld(), 0.5, Y + 10.0, 42.5, Set.of(), 180, 24, true);
            });
            context.runOnClient(mc -> {
                // no hotbar or hand: only the blocks
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            context.waitTicks(40);
            clearScreen(context);
            context.takeScreenshot("gallery_all");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 0.5, Y + 1.0,
                6.4, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_honey_row");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 1.0, Y + 1.0,
                14.6, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_wax_row");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -1.5, Y + 2.0,
                21.4, Set.of(), 180, 24, true));
            settle(context);
            context.takeScreenshot("gallery_droneport_row");
            // the full port with all modules, close, from its front left and from above
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 4.3, Y + 1.4,
                18.6, Set.of(), 140, 22, true));
            settle(context);
            context.takeScreenshot("gallery_droneport_close");
            // the half-full port with the Chorus Module, close
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -1.5, Y + 1.6,
                19.2, Set.of(), 180, 30, true));
            settle(context);
            context.takeScreenshot("gallery_droneport_half");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 7.5, Y + 1.0,
                19.8, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_droneport_items");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -4.5, Y + 1.0,
                27.8, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_syringes_row");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -0.5, Y + 1.5,
                38.5, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_slimeline_row");
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        LOGGER.info("Texture gallery done");
    }

    /** An item shown floating over the floor at x, z 16, turned to the camera. */
    private static String item(int x, int y, String id) {
        return item(x, y, 16, id);
    }

    /** An item shown floating over the floor at x, z, turned to the camera. */
    private static String item(int x, int y, int z, String id) {
        return "summon minecraft:item_display " + (x + 0.5) + " " + (y + 0.5) + " " + (z + 0.5) + " {item:{id:\"create_sticky:" + id
            + "\",count:1},billboard:\"center\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
            + "translation:[0f,0f,0f],scale:[0.9f,0.9f,0.9f]}}";
    }

    private static void settle(ClientGameTestContext context) {
        context.waitTicks(12);
    }

    private static void clearScreen(ClientGameTestContext context) {
        context.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            mc.gui.toastManager().clear();
        });
        context.waitTicks(5);
    }
}
