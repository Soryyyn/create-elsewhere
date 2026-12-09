package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.animatedContainer.AnimatedContainerBehaviour;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;

/**
 * Every block whose look the mod changed or added in the current build steps, labelled, in one place: the Honey Look
 * blocks (step 1: sticky piston and its head, Sticky Mechanical Piston, Sticker, sticky chassis, the Frogport with its
 * mouth open so its honey tongue shows) and the wax blocks (step 2: Wax Recorder empty, loaded and recording, Cylinder
 * Player empty and loaded, Molten Wax still and flowing) and the hive (step 3: the Apiary bare and with each upgrade, the
 * Mechanical Bee and the upgrade items). Screenshots: everything, each row up close, the Frogport. Each build step adds
 * its blocks here.
 */
public class TextureGalleryClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final BlockPos FROG = new BlockPos(6, Y + 1, 0);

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
                "fill -12 " + (Y - 1) + " -4 12 " + (Y + 8) + " 30 minecraft:air",
                "fill -12 " + (Y - 1) + " -4 12 " + Y + " 30 minecraft:smooth_stone",
                // step 1, Honey Look: the back row (z 0)
                "setblock -6 " + row + " 0 minecraft:sticky_piston[facing=south]",
                "setblock -4 " + row + " -1 minecraft:sticky_piston[facing=south,extended=true]",
                "setblock -4 " + row + " 0 minecraft:piston_head[facing=south,type=sticky]",
                "setblock -2 " + row + " 0 create:sticky_mechanical_piston[facing=south]",
                "setblock 0 " + row + " 0 create:sticker[facing=south]",
                "setblock 2 " + row + " 0 create:linear_chassis[axis=z,sticky_top=true,sticky_bottom=true]",
                "setblock 4 " + row + " 0 create:radial_chassis[axis=y,sticky_south=true,sticky_west=true]",
                "setblock " + FROG.getX() + " " + row + " " + FROG.getZ() + " create:package_frogport",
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
                // step 3, hive: the third row (z 16)
                "setblock -6 " + row + " 16 create_sticky:apiary",
                "setblock -4 " + row + " 16 create_sticky:apiary[fire_wings=true]",
                "setblock -2 " + row + " 16 create_sticky:apiary[gravity_wings=true]",
                "setblock 0 " + row + " 16 create_sticky:apiary[antennae=true]",
                "setblock 2 " + row + " 16 create_sticky:apiary[fire_wings=true,gravity_wings=true,antennae=true]",
                item(4, row, "mechanical_bee"), item(6, row, "fire_resistant_wings"),
                item(8, row, "low_gravity_wings"), item(10, row, "homing_antennae")))
                server.runCommand(command);
            for (Object[] label : new Object[][] {
                {-6, row, 0, "Sticky Piston"}, {-4, row, 0, "Sticky Piston Head"}, {-2, row, 0, "Sticky Mech. Piston"},
                {0, row, 0, "Sticker"}, {2, row, 0, "Linear Chassis"}, {4, row, 0, "Radial Chassis"},
                {6, row, 0, "Frogport (mouth open)"},
                {-6, row, 8, "Recorder"}, {-4, row, 8, "Recorder loaded"}, {-2, row, 8, "Recorder recording"},
                {0, row, 8, "Player"}, {2, row, 8, "Player loaded"}, {4.5, Y, 8.5, "Molten Wax"},
                {7.5, Y, 8, "Molten Wax flowing"},
                {-6, row, 16, "Apiary"}, {-4, row, 16, "Fire Resistant Wings"}, {-2, row, 16, "Low Gravity Wings"},
                {0, row, 16, "Homing Antennae"}, {2, row, 16, "All upgrades"}, {4, row, 16, "Mechanical Bee"},
                {6, row, 16, "Fire Wings item"}, {8, row, 16, "Gravity Wings item"}, {10, row, 16, "Antennae item"}})
                server.runCommand("summon minecraft:text_display " + (((Number) label[0]).doubleValue() + 0.5) + " "
                    + (((Number) label[1]).intValue() + 1.25) + " " + (((Number) label[2]).doubleValue() + 0.5)
                    + " {text:\"" + label[3] + "\",billboard:\"center\",transformation:{left_rotation:[0f,0f,0f,1f],"
                    + "right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.6f,0.6f,0.6f]}}");
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(s.overworld(), 0.5, Y + 6.0, 26.5, Set.of(), 180, 22, true);
            });
            context.runOnClient(mc -> {
                // no hotbar or hand: only the blocks
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            // the Frogport opens its mouth (as when someone looks inside), facing the camera
            for (int tick = 0; tick < 40; tick++) {
                openFrogs(context);
                context.waitTick();
            }
            clearScreen(context);
            openFrogs(context);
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
            context.takeScreenshot("gallery_hive_row");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 7.5, Y + 1.0,
                19.8, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_hive_items");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 6.5, Y + 1.0,
                2.4, Set.of(), 180, 36, true));
            settle(context);
            context.takeScreenshot("gallery_frogport");
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        LOGGER.info("Texture gallery done");
    }

    /** An item shown floating over the floor at x, z 16, turned to the camera. */
    private static String item(int x, int y, String id) {
        return "summon minecraft:item_display " + (x + 0.5) + " " + (y + 0.5) + " 16.5 {item:{id:\"create_sticky:" + id
            + "\",count:1},billboard:\"center\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
            + "translation:[0f,0f,0f],scale:[0.9f,0.9f,0.9f]}}";
    }

    private static void settle(ClientGameTestContext context) {
        for (int tick = 0; tick < 12; tick++) {
            openFrogs(context);
            context.waitTick();
        }
    }

    /** Client side only: the mouth open (as with a player inside), facing south (yaw 180), at the camera. */
    private static void openFrogs(ClientGameTestContext context) {
        context.runOnClient(mc -> {
            if (mc.level.getBlockEntity(FROG) instanceof FrogportBlockEntity frog) {
                AnimatedContainerBehaviour<?> tracker = BlockEntityBehaviour.get(frog, AnimatedContainerBehaviour.TYPE);
                if (tracker != null)
                    tracker.openCount = 1;
                frog.passiveYaw = 180;
            }
        });
    }

    private static void clearScreen(ClientGameTestContext context) {
        context.runOnClient(mc -> {
            mc.gui.hud.getChat().clearMessages(false);
            mc.gui.toastManager().clear();
        });
        context.waitTicks(5);
    }
}
