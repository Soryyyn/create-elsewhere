package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.animatedContainer.AnimatedContainerBehaviour;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.magma.MagmaBurnerBlockEntity;
import io.github.soryyyn.sticky.magma.MagmaBurnerMode;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;

/**
 * Every block whose look the mod changed or added in the current build steps, labelled, in one place: the Honey Look
 * blocks (step 1: sticky piston and its head, Sticky Mechanical Piston, Sticker, sticky chassis, the Frogport with its
 * mouth open so its honey tongue shows) and the wax blocks (step 2: Wax Recorder empty, loaded and recording, Cylinder
 * Player empty and loaded, Molten Wax still and flowing) and the hive (step 3: the Apiary bare and with each frame,
 * filling with honey from left to right, the Mechanical Bee and the frame items). Screenshots: everything, each row up
 * close, the full and the half-full hive close, the Frogport. Each build step adds its blocks here.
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
                "fill -12 " + (Y - 1) + " -4 14 " + (Y + 12) + " 70 minecraft:air",
                "fill -12 " + (Y - 1) + " -4 14 " + Y + " 70 minecraft:smooth_stone",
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
                "setblock -6 " + row + " 16 create_sticky:apiary[facing=south]",
                "setblock -4 " + row + " 16 create_sticky:apiary[facing=south,blaze_frame=true]",
                "setblock -2 " + row + " 16 create_sticky:apiary[facing=south,chorus_frame=true]",
                "setblock 0 " + row + " 16 create_sticky:apiary[facing=south,compass_frame=true]",
                "setblock 2 " + row + " 16 create_sticky:apiary[facing=south,blaze_frame=true,chorus_frame=true,"
                    + "compass_frame=true]",
                item(4, row, "mechanical_bee"), item(6, row, "blaze_frame"),
                item(8, row, "chorus_frame"), item(10, row, "compass_frame"),
                // step 4, harvest: the fourth row (z 24), Comb Hives with more and more combs in them
                "setblock -6 " + row + " 24 create_sticky:comb_hive[facing=south]",
                "setblock -4 " + row + " 24 create_sticky:comb_hive[facing=south,combs=2]",
                "setblock -2 " + row + " 24 create_sticky:comb_hive[facing=south,combs=4,capped=2]",
                "setblock 0 " + row + " 24 create_sticky:comb_hive[facing=south,combs=4,capped=4]",
                item(2, row, 24, "empty_comb"), item(4, row, 24, "capped_comb"), item(6, row, 24, "uncapped_comb"),
                item(8, row, 24, "wax_cappings"), item(10, row, 24, "wax_grease"),
                // step 5, magma: the fifth row (z 32), burners empty, cold, heated, superheated and dispersing
                "setblock -6 " + row + " 32 create_sticky:empty_magma_burner",
                "setblock -4 " + row + " 32 create_sticky:magma_burner",
                "setblock -2 " + row + " 32 create_sticky:magma_burner",
                "setblock 0 " + row + " 32 create_sticky:magma_burner",
                "setblock 2 " + row + " 32 create_sticky:magma_burner",
                item(4, row, 32, "liquid_magma_bucket"), item(6, row, 32, "brulee_base"),
                item(8, row, 32, "magma_brulee"),
                "fill 10 " + Y + " 32 11 " + Y + " 33 create_sticky:liquid_magma",
                // step 5, heat: the sixth row (z 40), a burner on a pipe of three with a basin on its end: cold,
                // heated, superheated
                "setblock -6 " + (row + 1) + " 40 create_sticky:magma_burner",
                "setblock -4 " + (row + 1) + " 40 create:basin",
                "setblock -2 " + (row + 1) + " 40 create_sticky:magma_burner",
                "setblock 0 " + (row + 1) + " 40 create:basin",
                "setblock 2 " + (row + 1) + " 40 create_sticky:magma_burner",
                "setblock 4 " + (row + 1) + " 40 create:basin",
                item(10, row, 40, "heat_pipe"),
                // step 6a, ooze: the seventh row (z 48), an Ooze Well standing and one turned by a motor behind it
                "setblock -6 " + row + " 48 create_sticky:ooze_well[axis=z]",
                "setblock -3 " + row + " 48 create_sticky:ooze_well[axis=z]",
                "setblock -3 " + row + " 47 create:creative_motor[facing=south]",
                item(0, row, 48, "ooze_well"), item(2, row, 48, "dowsing_rod"), item(4, row, 48, "liquid_slime_bucket"),
                "fill 6 " + Y + " 48 7 " + Y + " 49 create_sticky:liquid_slime",
                // step 6c, the Bendy Shaft on the same row: a motor's shaft up to an upright shaft, and the item
                "setblock 9 " + row + " 48 create:creative_motor[facing=east]",
                "setblock 10 " + row + " 48 create:shaft[axis=x]",
                "setblock 14 " + (row + 2) + " 48 create:shaft[axis=y]",
                "setblock 14 " + (row + 3) + " 48 create:shaft[axis=y]",
                item(16, row, 48, "bendy_shaft"),
                // step 7a, detonation: the eighth row (z 56), a hood over a basin empty, one with a cube, one with a
                // cube and iron in its basin
                "setblock -6 " + row + " 56 create:basin",
                "setblock -6 " + (row + 2) + " 56 create_sticky:detonation_hood[axis=z]",
                "setblock -4 " + row + " 56 create:basin",
                "setblock -4 " + (row + 2) + " 56 create_sticky:detonation_hood[axis=z]",
                "setblock -2 " + row + " 56 create:basin",
                "setblock -2 " + (row + 2) + " 56 create_sticky:detonation_hood[axis=z]",
                item(0, row, 56, "detonation_hood"), item(2, row, 56, "diamond_dust"),
                // step 7b, charges: the ninth row (z 64), facing the camera, one lit
                "setblock -6 " + row + " 64 create_sticky:tunnel_charge[facing=south]",
                "setblock -4 " + row + " 64 create_sticky:layer_charge[facing=south]",
                "setblock -2 " + row + " 64 create_sticky:tunnel_charge[facing=north,lit=true]",
                item(0, row, 64, "tunnel_charge"), item(2, row, 64, "layer_charge")))
                server.runCommand(command);
            for (Object[] label : new Object[][] {
                {-6, row, 0, "Sticky Piston"}, {-4, row, 0, "Sticky Piston Head"}, {-2, row, 0, "Sticky Mech. Piston"},
                {0, row, 0, "Sticker"}, {2, row, 0, "Linear Chassis"}, {4, row, 0, "Radial Chassis"},
                {6, row, 0, "Frogport (mouth open)"},
                {-6, row, 8, "Recorder"}, {-4, row, 8, "Recorder loaded"}, {-2, row, 8, "Recorder recording"},
                {0, row, 8, "Player"}, {2, row, 8, "Player loaded"}, {4.5, Y, 8.5, "Molten Wax"},
                {7.5, Y, 8, "Molten Wax flowing"},
                {-6, row, 16, "Apiary"}, {-4, row, 16, "Blaze Frame"}, {-2, row, 16, "Chorus Frame"},
                {0, row, 16, "Compass Frame"}, {2, row, 16, "All upgrades"}, {4, row, 16, "Mechanical Bee"},
                {6, row, 16, "Blaze Frame item"}, {8, row, 16, "Chorus Frame item"}, {10, row, 16, "Compass Frame item"},
                {-6, row, 24, "Comb Hive"}, {-4, row, 24, "2 empty combs"}, {-2, row, 24, "2 capped, 2 empty"},
                {0, row, 24, "4 capped"}, {2, row, 24, "Empty Comb"}, {4, row, 24, "Capped Comb"},
                {6, row, 24, "Uncapped Comb"}, {8, row, 24, "Wax Cappings"}, {10, row, 24, "Wax Grease"},
                {-6, row, 32, "Empty Magma Burner"}, {-4, row, 32, "Cold, small"}, {-2, row, 32, "Heated, medium"},
                {0, row, 32, "Superheated, large"}, {2, row, 32, "Dispersing"}, {4, row, 32, "Liquid Magma Bucket"},
                {6, row, 32, "Brulee Base"}, {8, row, 32, "Magma Brulee"}, {10.5, Y, 32.5, "Liquid Magma"},
                {-5, row, 40, "Heat Pipe, cold"}, {-1, row, 40, "Heated"}, {3, row, 40, "Superheated"},
                {7, row + 1, 40, "Pipe shapes"}, {10, row, 40, "Heat Pipe item"},
                {-6, row, 48, "Ooze Well"}, {-3, row, 48, "Turning"}, {0, row, 48, "Ooze Well item"},
                {2, row, 48, "Dowsing Rod"}, {4, row, 48, "Liquid Slime Bucket"}, {6.5, Y, 48.5, "Liquid Slime"},
                {10, row, 48, "Bendy Shaft"}, {16, row, 48, "Bendy Shaft item"},
                {-6, row + 2, 56, "Detonation Hood"}, {-4, row + 2, 56, "With a cube"}, {-2, row + 2, 56, "Cube and iron"},
                {0, row, 56, "Hood item"}, {2, row, 56, "Diamond Dust"},
                {-6, row, 64, "Tunnel Charge"}, {-4, row, 64, "Layer Charge"}, {-2, row, 64, "Lit, from the back"},
                {0, row, 64, "Tunnel Charge item"}, {2, row, 64, "Layer Charge item"}})
                server.runCommand("summon minecraft:text_display " + (((Number) label[0]).doubleValue() + 0.5) + " "
                    + (((Number) label[1]).intValue() + 1.25) + " " + (((Number) label[2]).doubleValue() + 0.5)
                    + " {text:\"" + label[3] + "\",billboard:\"center\",transformation:{left_rotation:[0f,0f,0f,1f],"
                    + "right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.6f,0.6f,0.6f]}}");
            // the Bendy Shaft hangs from the motor's shaft up to the upright one
            server.runOnServer(s -> io.github.soryyyn.sticky.bendy.BendyShaftItem.join(s.overworld(),
                new io.github.soryyyn.sticky.bendy.BendyShaftItem.End(new BlockPos(10, Y + 1, 48),
                    net.minecraft.core.Direction.EAST),
                new io.github.soryyyn.sticky.bendy.BendyShaftItem.End(new BlockPos(14, Y + 3, 48),
                    net.minecraft.core.Direction.DOWN), 3));
            // the hoods: a grown sulfur cube in two, 64 iron ingots in the second's basin (no TNT, so it waits)
            server.runOnServer(s -> {
                ItemStack bucket = new ItemStack(Items.SULFUR_CUBE_BUCKET);
                net.minecraft.nbt.CompoundTag age = new net.minecraft.nbt.CompoundTag();
                age.putInt("age", 0);
                bucket.set(net.minecraft.core.component.DataComponents.BUCKET_ENTITY_DATA,
                    net.minecraft.world.item.component.CustomData.of(age));
                for (int x : new int[] {-4, -2})
                    if (s.overworld().getBlockEntity(new BlockPos(x, Y + 3, 56))
                        instanceof io.github.soryyyn.sticky.detonation.DetonationHoodBlockEntity hood)
                        hood.putCube(bucket.copy());
                if (s.overworld().getBlockEntity(new BlockPos(-2, Y + 1, 56))
                    instanceof com.zurrtum.create.content.processing.basin.BasinBlockEntity basin) {
                    basin.itemCapability.setItem(0, new ItemStack(Items.IRON_INGOT, 64));
                    basin.itemCapability.setChanged();
                }
            });
            // the hives fill up from left to right: empty, a quarter, half, three quarters, full
            server.runOnServer(s -> {
                for (int i = 0; i < 5; i++)
                    if (s.overworld().getBlockEntity(new BlockPos(-6 + 2 * i, Y + 1, 16)) instanceof ApiaryBlockEntity hive)
                        hive.honey().fill(hive.honey().capacityMillibuckets() * i / 4);
            });
            // the burners: no fuel (small cube), three coal (medium), a brulee and magma cream (large, superheated)
            server.runOnServer(s -> {
                if (s.overworld().getBlockEntity(new BlockPos(-2, Y + 1, 32)) instanceof MagmaBurnerBlockEntity heated)
                    for (int i = 0; i < 3; i++)
                        heated.feedByHand(new ItemStack(Items.COAL));
                if (s.overworld().getBlockEntity(new BlockPos(0, Y + 1, 32)) instanceof MagmaBurnerBlockEntity hot) {
                    hot.feedByHand(new ItemStack(StickyItems.MAGMA_BRULEE));
                    for (int i = 0; i < 3; i++)
                        hot.feedByHand(new ItemStack(Items.MAGMA_CREAM));
                }
                if (s.overworld().getBlockEntity(new BlockPos(2, Y + 1, 32)) instanceof MagmaBurnerBlockEntity trash)
                    trash.setMode(MagmaBurnerMode.DISPERSE);
                // the pipes, joined to what is around them, and the burners on them fed: none, coal, a brulee
                for (int x : new int[] {-6, -5, -4, -2, -1, 0, 2, 3, 4, 6, 7, 8})
                    HeatClientGameTest.placePipe(s.overworld(), new BlockPos(x, Y + 1, 40));
                HeatClientGameTest.placePipe(s.overworld(), new BlockPos(7, Y + 2, 40));
                HeatClientGameTest.placePipe(s.overworld(), new BlockPos(7, Y + 1, 41));
                if (s.overworld().getBlockEntity(new BlockPos(-2, Y + 2, 40)) instanceof MagmaBurnerBlockEntity heated)
                    heated.feedByHand(new ItemStack(Items.COAL_BLOCK));
                if (s.overworld().getBlockEntity(new BlockPos(2, Y + 2, 40)) instanceof MagmaBurnerBlockEntity hot)
                    hot.feedByHand(new ItemStack(StickyItems.MAGMA_BRULEE));
            });
            server.runOnServer(s -> {
                var player = s.getPlayerList().getPlayers().getFirst();
                player.getInventory().clearContent();
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.teleportTo(s.overworld(), 0.5, Y + 13.0, 59.5, Set.of(), 180, 26, true);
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
            // the full hive with all frames, close, from its front left and from above
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 4.3, Y + 1.4,
                18.6, Set.of(), 140, 22, true));
            settle(context);
            context.takeScreenshot("gallery_hive_close");
            // the half-full hive with the Chorus Frame, close
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -1.5, Y + 1.6,
                19.2, Set.of(), 180, 30, true));
            settle(context);
            context.takeScreenshot("gallery_hive_half");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 7.5, Y + 1.0,
                19.8, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_hive_items");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 6.5, Y + 1.0,
                2.4, Set.of(), 180, 36, true));
            settle(context);
            context.takeScreenshot("gallery_frogport");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 2.0, Y + 1.0,
                30.6, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_harvest_row");
            // the Comb Hives from above their front: the comb tops in the lids
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -2.5, Y + 2.4,
                27.6, Set.of(), 180, 40, true));
            settle(context);
            context.takeScreenshot("gallery_harvest_close");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 2.0, Y + 1.0,
                38.6, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_magma_row");
            // the burners close, from above their front: the cubes in their cages
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -2.0, Y + 2.2,
                35.4, Set.of(), 180, 38, true));
            settle(context);
            context.takeScreenshot("gallery_magma_close");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 3.0, Y + 1.0,
                46.6, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_heat_row");
            // the pipes close, from above their front: plates under the basins, the glow
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -0.5, Y + 2.6,
                44.0, Set.of(), 180, 36, true));
            settle(context);
            context.takeScreenshot("gallery_heat_close");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -1.0, Y + 1.8,
                53.5, Set.of(), 180, 18, true));
            settle(context);
            context.takeScreenshot("gallery_ooze_row");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 13.0, Y + 2.2,
                54.5, Set.of(), 180, 16, true));
            settle(context);
            context.takeScreenshot("gallery_bendy_row");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -2.5, Y + 2.2,
                61.5, Set.of(), 180, 14, true));
            settle(context);
            context.takeScreenshot("gallery_detonation_row");
            // the hoods close, from the front: the cubes in their bells over the basins
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -3.0, Y + 1.4,
                59.2, Set.of(), 180, 10, true));
            settle(context);
            context.takeScreenshot("gallery_detonation_close");
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), -2.5, Y + 1.8,
                68.5, Set.of(), 180, 18, true));
            settle(context);
            context.takeScreenshot("gallery_charge_row");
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
