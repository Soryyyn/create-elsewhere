package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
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
 * and the Gloam bucket), Gloam still and flowing, the drones (step 3: five Droneports filling with Gloam from left to right,
 * and the Gloam Drone), the syringes and, behind the cloning row, the End's blocks. Screenshots: everything, each row
 * up close, the full and the half-full Droneport close, and the Umbra wood set behind the End's blocks. Each build
 * step adds its blocks here.
 */
public class TextureGalleryClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    /** The End's blocks, in the creative tab's order. */
    private static final List<String> END_BLOCKS = List.of("umbra_grass", "vestige_block",
        "vestige_stairs", "vestige_slab", "vestige_pillar", "vestige_bricks", "vestige_brick_stairs",
        "vestige_brick_slab", "vestige_brick_wall", "cracked_vestige_bricks", "carved_vestige");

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
                "fill -12 " + (Y - 1) + " -12 14 " + (Y + 12) + " 36 minecraft:air",
                "fill -12 " + (Y - 1) + " -12 14 " + Y + " 36 minecraft:smooth_stone",
                // cloning: the back row (z 0)
                "setblock -6 " + row + " 0 create_elsewhere:cloning_chamber",
                item(-4, row, 0, "gloam_bucket"),
                // Gloam: the front row (z 8)
                "fill 4 " + Y + " 8 5 " + Y + " 9 create_elsewhere:gloam",
                // a trench for the flowing Gloam
                "fill 7 " + Y + " 8 9 " + Y + " 8 minecraft:air",
                "setblock 7 " + Y + " 8 create_elsewhere:gloam",
                // step 3, drones: the third row (z 16)
                "setblock -6 " + row + " 16 create_elsewhere:droneport[facing=south]",
                "setblock -4 " + row + " 16 create_elsewhere:droneport[facing=south]",
                "setblock -2 " + row + " 16 create_elsewhere:droneport[facing=south]",
                "setblock 0 " + row + " 16 create_elsewhere:droneport[facing=south]",
                "setblock 2 " + row + " 16 create_elsewhere:droneport[facing=south]",
                item(4, row, "gloam_drone"),
                // the syringes: the fourth row (z 24)
                item(-4, row, 24, "gloam_syringe")))
                server.runCommand(command);
            // the End's blocks: the back row (z -8), on End stone
            server.runCommand("fill -12 " + Y + " -9 12 " + Y + " -7 minecraft:end_stone");
            for (int i = 0; i < END_BLOCKS.size(); i++) {
                String id = END_BLOCKS.get(i);
                server.runCommand("setblock " + (-11 + 2 * i) + " " + row + " -8 create_elsewhere:" + id
                    + (id.endsWith("_stairs") ? "[facing=west]" : ""));
                server.runCommand(label(-11 + 2 * i, row, -8, id.replace('_', ' ')));
            }
            // the Umbra wood set: behind the End's blocks (z -15), on Umbra Grass, filmed from the north
            server.runCommand("fill -22 " + (Y - 1) + " -20 22 " + (Y + 6) + " -13 minecraft:air");
            server.runCommand("fill -22 " + Y + " -16 22 " + Y + " -14 create_elsewhere:umbra_grass");
            for (int i = 0; i < UmbraWoodClientGameTest.SET.size(); i++) {
                String id = UmbraWoodClientGameTest.SET.get(i);
                int x = -18 + 2 * i;
                if (id.equals("umbra_hanging_sign"))
                    server.runCommand("setblock " + x + " " + (row + 1) + " -15 create_elsewhere:umbra_planks");
                server.runCommand("setblock " + x + " " + row + " -15 create_elsewhere:" + id + switch (id) {
                    case "umbra_stairs" -> "[facing=east]";
                    case "umbra_button" -> "[face=floor]";
                    case "umbra_door" -> "[half=lower,facing=south]";
                    case "umbra_sign" -> "[rotation=8]";
                    case "umbra_hanging_sign" -> "[rotation=8]";
                    default -> "";
                });
                if (id.equals("umbra_door"))
                    server.runCommand("setblock " + x + " " + (row + 1) + " -15 create_elsewhere:umbra_door[half=upper,facing=south]");
                server.runCommand(label(x, row + 1, -15, id.replace('_', ' ')));
            }
            for (Object[] label : new Object[][] {
                {-6, row, 0, "Cloning Chamber"}, {-4, row, 0, "Gloam bucket"},
                {4.5, Y, 8.5, "Gloam"},
                {7.5, Y, 8, "Gloam flowing"},
                {-6, row, 16, "Droneport"}, {-4, row, 16, "1/4 Gloam"}, {-2, row, 16, "1/2 Gloam"},
                {0, row, 16, "3/4 Gloam"}, {2, row, 16, "Full"}, {4, row, 16, "Gloam Drone"},
                {-4, row, 24, "Gloam Syringe"}})
                server.runCommand(label(((Number) label[0]).doubleValue(), ((Number) label[1]).intValue(),
                    ((Number) label[2]).doubleValue(), (String) label[3]));
            // the ports fill up from left to right: empty, a quarter, half, three quarters, full
            server.runOnServer(s -> {
                for (int i = 0; i < 5; i++)
                    if (s.overworld().getBlockEntity(new BlockPos(-6 + 2 * i, Y + 1, 16)) instanceof DroneportBlockEntity port)
                        port.gloam().fill(port.gloam().capacityMillibuckets() * i / 4);
            });
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(s.overworld(), 0.5, Y + 8.0, 34.5, Set.of(), 180, 24, true);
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
            context.takeScreenshot("gallery_cloning_row");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 1.0, Y + 1.0,
                14.6, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_gloam_row");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -1.5, Y + 2.0,
                21.4, Set.of(), 180, 24, true));
            settle(context);
            context.takeScreenshot("gallery_droneport_row");
            // the full port, close, from its front left and from above
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 4.3, Y + 1.4,
                18.6, Set.of(), 140, 22, true));
            settle(context);
            context.takeScreenshot("gallery_droneport_close");
            // the half-full port, close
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
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 0.5, Y + 3.0,
                2.0, Set.of(), 180, 16, true));
            settle(context);
            context.takeScreenshot("gallery_end_row");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 0.5, Y + 6.0,
                -32.0, Set.of(), 0, 14, true));
            settle(context);
            context.takeScreenshot("gallery_umbra_row");
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        LOGGER.info("Texture gallery done");
    }

    /** A label over the block at x, y, z, turned to the camera. */
    private static String label(double x, int y, double z, String text) {
        return "summon minecraft:text_display " + (x + 0.5) + " " + (y + 1.25) + " " + (z + 0.5) + " {text:\"" + text
            + "\",billboard:\"center\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
            + "translation:[0f,0f,0f],scale:[0.6f,0.6f,0.6f]}}";
    }

    /** An item shown floating over the floor at x, z 16, turned to the camera. */
    private static String item(int x, int y, String id) {
        return item(x, y, 16, id);
    }

    /** An item shown floating over the floor at x, z, turned to the camera. */
    private static String item(int x, int y, int z, String id) {
        return "summon minecraft:item_display " + (x + 0.5) + " " + (y + 0.5) + " " + (z + 0.5) + " {item:{id:\"create_elsewhere:" + id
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
