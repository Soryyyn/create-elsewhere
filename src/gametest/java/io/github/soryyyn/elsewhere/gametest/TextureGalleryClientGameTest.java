package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.end.EndLand;
import io.github.soryyyn.elsewhere.registry.EndBlocks;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBedBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;

/**
 * Every block and item the mod added in the current build steps, labelled, in one place: cloning (the Cloning Chamber
 * and the Bucket of Gloam), Gloam still and flowing, the syringes, and the blocks of the Ruins on two shelves. Screenshots: everything, each row up
 * close. Each build step adds its blocks here.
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
                "fill -12 " + (Y - 1) + " -4 14 " + (Y + 12) + " 36 minecraft:air",
                "fill -12 " + (Y - 1) + " -4 14 " + Y + " 36 minecraft:smooth_stone",
                // cloning: the back row (z 0)
                "setblock -8 " + row + " 0 create_elsewhere:abyssal_pulley[facing=south]",
                "setblock -6 " + row + " 0 create_elsewhere:cloning_chamber",
                item(-4, row, 0, "bucket_of_gloam"),
                // Gloam: the front row (z 8)
                "fill 4 " + Y + " 8 5 " + Y + " 9 create_elsewhere:gloam",
                // a trench for the flowing Gloam
                "fill 7 " + Y + " 8 9 " + Y + " 8 minecraft:air",
                "setblock 7 " + Y + " 8 create_elsewhere:gloam",
                item(-8, row, 24, "sampling_syringe"), syringe(-6, row, 24, 8), syringe(-4, row, 24, 15),
                syringe(-2, row, 24, 23), syringe(0, row, 24, 30)))
                server.runCommand(command);
            endBiomes(server, row);
            for (Object[] label : new Object[][] {
                {-6, row, 0, "Cloning Chamber"}, {-4, row, 0, "Bucket of Gloam"},
                {4.5, Y, 8.5, "Gloam"},
                {7.5, Y, 8, "Gloam flowing"},
                {-8, row, 24, "Sampling Syringe"}, {-6, row, 24, "8 samples"}, {-4, row, 24, "15 samples"},
                {-2, row, 24, "23 samples"}, {0, row, 24, "30 samples"}})
                server.runCommand("summon minecraft:text_display " + (((Number) label[0]).doubleValue() + 0.5) + " "
                    + (((Number) label[1]).intValue() + 1.25) + " " + (((Number) label[2]).doubleValue() + 0.5)
                    + " {text:\"" + label[3] + "\",billboard:\"center\",transformation:{left_rotation:[0f,0f,0f,1f],"
                    + "right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.6f,0.6f,0.6f]}}");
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
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -3.5, Y + 1.0,
                29.8, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_syringes_row");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 0.5, Y + 4.5,
                27.5, Set.of(), 180, 0, true));
            settle(context);
            context.takeScreenshot("gallery_end_biomes");
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        LOGGER.info("Texture gallery done");
    }

    /** Two shelves for each biome: its stone, and what grows there on its turf. */
    private static void endBiomes(TestServerContext server, int row) {
        server.runOnServer(s -> {
            int y = row;
            for (EndLand land : EndLand.values()) {
                int stone = -10, plant = -10;
                for (Block block : land.blocks.all()) {
                    BlockState state = block.defaultBlockState();
                    if (block instanceof VegetationBlock) {
                        s.overworld().setBlockAndUpdate(new BlockPos(plant, y + 2, 16), land.blocks.turf().defaultBlockState());
                        s.overworld().setBlockAndUpdate(new BlockPos(plant, y + 3, 16), state.trySetValue(FlowerBedBlock.AMOUNT, 4));
                        plant += 2;
                    } else {
                        boolean grown = List.of(land.blocks.turf(), land.blocks.leaves(), land.blocks.bloom()).contains(block);
                        s.overworld().setBlockAndUpdate(grown ? new BlockPos(plant, y + 2, 16) : new BlockPos(stone, y, 16), state);
                        plant += grown ? 2 : 0;
                        stone += grown ? 0 : 2;
                    }
                }
                y += 4;
            }
            s.overworld().setBlockAndUpdate(new BlockPos(10, row + 2, 16), EndBlocks.UPWELL.defaultBlockState());
            s.overworld().setBlockAndUpdate(new BlockPos(12, row, 16), EndBlocks.GLOAMTHORN.defaultBlockState());
        });
    }

    /** An item shown floating over the floor at x, z, turned to the camera. */
    private static String item(int x, int y, int z, String id) {
        return "summon minecraft:item_display " + (x + 0.5) + " " + (y + 0.5) + " " + (z + 0.5) + " {item:{id:\"create_elsewhere:" + id
            + "\",count:1},billboard:\"center\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
            + "translation:[0f,0f,0f],scale:[0.9f,0.9f,0.9f]}}";
    }

    private static String syringe(int x, int y, int z, int samples) {
        return item(x, y, z, "sampling_syringe").replace("count:1}", "count:1,components:{"
            + "\"create_elsewhere:clone_samples\":{type:\"minecraft:cow\",count:" + samples + "}}}");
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
