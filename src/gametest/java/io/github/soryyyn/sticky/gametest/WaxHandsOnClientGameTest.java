package io.github.soryyyn.sticky.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.content.redstone.link.controller.LinkedControllerClientHandler;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.redstone.link.RedstoneLinkBlockEntity;
import com.zurrtum.create.content.redstone.link.ServerLinkBehaviour;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.wax.CylinderPlayerBlock;
import io.github.soryyyn.sticky.wax.CylinderPlayerBlockEntity;
import io.github.soryyyn.sticky.wax.WaxRecorderBlock;
import io.github.soryyyn.sticky.wax.WaxRecorderBlockEntity;
import io.github.soryyyn.sticky.wax.WaxRecording;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.slf4j.Logger;

/**
 * The Wax Recorder and Cylinder Player used by hand, as a player does: real right clicks, the Linked Controller turned
 * on in the air and its keys held, the recorded cylinder taken out and put into a Player that drives a Redstone Link.
 * Also places a Cylinder Player beside a running shaft, approached from the side.
 */
public class WaxHandsOnClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final BlockPos RECORDER = new BlockPos(0, Y + 1, 0);
    private static final BlockPos PLAYER = new BlockPos(4, Y + 1, 0);
    private static final BlockPos PLAYER_MOTOR = new BlockPos(4, Y + 1, -1);
    private static final BlockPos LINK = new BlockPos(6, Y + 1, 0);
    private static final BlockPos SIDE_SHAFT = new BlockPos(11, Y + 1, 0);
    private static final BlockPos SIDE_PLAYER = new BlockPos(10, Y + 1, 0);
    private static final Item RED_WOOL = BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:red_wool"));
    private static final Item BLUE_WOOL = BuiltInRegistries.ITEM.getValue(Identifier.parse("minecraft:blue_wool"));

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        List<String> failures = new ArrayList<>();
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode survival @a",
                "fill -4 " + (Y - 1) + " -6 14 " + (Y + 6) + " 6 minecraft:air",
                "fill -4 " + (Y - 1) + " -6 14 " + Y + " 6 minecraft:smooth_stone",
                "setblock " + pos(RECORDER) + " create_sticky:wax_recorder[facing=south]",
                "setblock " + pos(PLAYER) + " create_sticky:cylinder_player[facing=south]",
                "setblock " + pos(PLAYER_MOTOR) + " create:creative_motor[facing=south]",
                "setblock " + pos(LINK) + " create:redstone_link[facing=up,receiver=true]{}",
                "setblock " + pos(SIDE_SHAFT.east()) + " create:creative_motor[facing=west]",
                "setblock " + pos(SIDE_SHAFT) + " create:shaft[axis=x]"))
                server.runCommand(command);
            context.waitTicks(5);
            server.runOnServer(s -> {
                motor(s, PLAYER_MOTOR).generatedSpeed.setValue(32);
                motor(s, SIDE_SHAFT.east()).generatedSpeed.setValue(32);
                ServerLinkBehaviour link = BlockEntityBehaviour.get(s.overworld(), LINK, ServerLinkBehaviour.TYPE);
                link.setFrequency(true, new ItemStack(RED_WOOL));
                link.setFrequency(false, new ItemStack(RED_WOOL));
            });

            // a controller: W (button 0) on red, Space (button 4) on blue
            ItemStack controller = new ItemStack(BuiltInRegistries.ITEM.getValue(
                Identifier.parse("create:linked_controller")));
            List<ItemStack> slots = new ArrayList<>();
            for (int slot = 0; slot < 12; slot++)
                slots.add(slot < 2 ? new ItemStack(RED_WOOL) : slot == 8 || slot == 9 ? new ItemStack(BLUE_WOOL)
                    : ItemStack.EMPTY);
            controller.set(AllDataComponents.LINKED_CONTROLLER_ITEMS, ItemContainerContents.fromItems(slots));

            // stand in front of the Recorder
            stand(context, server, RECORDER.getX() + 0.5, RECORDER.getZ() + 2.5);
            context.getInput().lookAt(RECORDER);

            hold(context, server, new ItemStack(StickyItems.BLANK_WAX_CYLINDER));
            rightClick(context);
            String loaded = server.computeOnServer(s -> recorder(s).cylinder().getItem().toString());
            check(failures, loaded.contains("blank_wax_cylinder"), "right click puts the blank in: " + loaded);

            hold(context, server, controller.copy());
            rightClick(context);
            String armed = server.computeOnServer(s -> recorder(s).armed() + " "
                + s.overworld().getBlockState(RECORDER).getValue(WaxRecorderBlock.RECORDING));
            String modeAfterArm = context.computeOnClient(mc -> LinkedControllerClientHandler.MODE.name());
            check(failures, armed.equals("true true") && modeAfterArm.equals("IDLE"),
                "right click with the controller arms the Recorder and leaves the controller off: " + armed
                + " (controller " + modeAfterArm + ")");

            // turn the controller on, still aiming at the Recorder and holding the click: it must stay armed
            context.getInput().holdMouseFor(InputConstants.MOUSE_BUTTON_RIGHT, 10);
            context.waitTicks(3);
            String mode = context.computeOnClient(mc -> LinkedControllerClientHandler.MODE.name());
            String stillWaiting = server.computeOnServer(s -> recorder(s).armed() + " " + recorder(s).cylinder()
                .getItem() + " " + player(s).getOffhandItem());
            check(failures, mode.equals("ACTIVE") && stillWaiting.startsWith("true create_sticky:blank_wax_cylinder"),
                "a held click on the armed Recorder turns the controller on, the Recorder stays armed: controller "
                + mode + ", " + stillWaiting);

            context.getInput().holdKeyFor(options -> options.keyUp, 10);
            context.waitTicks(15);
            context.getInput().holdKeyFor(options -> options.keyJump, 10);
            context.waitTicks(15);
            String during = server.computeOnServer(s -> recorder(s).recording() + "");
            check(failures, during.equals("true"), "the first key press starts the recording: " + during);

            // while the controller is on, the player uses it and no click reaches a block
            context.getInput().lookAt(RECORDER);
            rightClick(context);
            String stillArmed = server.computeOnServer(s -> recorder(s).recording() + "");
            check(failures, stillArmed.equals("true"), "with the controller on, a click doesn't stop: " + stillArmed);

            // put the controller away (an empty slot), then click the Recorder
            context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
            context.waitTicks(3);
            String off = context.computeOnClient(mc -> LinkedControllerClientHandler.MODE.name());
            check(failures, off.equals("IDLE"), "switching slots turns the controller off: " + off);
            rightClick(context);
            String recorded = server.computeOnServer(s -> {
                WaxRecording recording = recorder(s).cylinder().get(StickyDataComponents.WAX_RECORDING);
                return recording == null ? "none " + recorder(s).cylinder() + " armed " + recorder(s).armed()
                    : recording.presses() + " " + recording.length() + " " + recording.changes();
            });
            check(failures, recorded.startsWith("2 "), "right click stops: two presses on the cylinder: " + recorded);

            rightClick(context);
            String taken = server.computeOnServer(s -> player(s).getMainHandItem().getItem() + " "
                + player(s).getMainHandItem().has(StickyDataComponents.WAX_RECORDING));
            check(failures, taken.endsWith("wax_cylinder true"), "empty hand takes the recorded cylinder: " + taken);

            // put it in the Cylinder Player
            stand(context, server, PLAYER.getX() + 0.5, PLAYER.getZ() + 2.5);
            context.getInput().lookAt(PLAYER);
            context.waitTicks(2);
            rightClick(context);
            String inserted = server.computeOnServer(s -> cylinderPlayer(s).cylinder().getItem() + " "
                + s.overworld().getBlockState(PLAYER).getValue(CylinderPlayerBlock.LOADED) + " speed "
                + cylinderPlayer(s).getSpeed());
            check(failures, inserted.contains("wax_cylinder true"), "right click loads the Player: " + inserted);
            boolean plays = waitOnServer(context, server, s -> signal(s, LINK) > 0, 100);
            boolean releases = plays && waitOnServer(context, server, s -> signal(s, LINK) == 0, 100);
            check(failures, plays && releases, "the Player presses and lets go of W on the link (on " + plays
                + ", off " + releases + ")");

            // a Cylinder Player placed beside a running shaft, from the side
            stand(context, server, SIDE_PLAYER.getX() + 0.5, SIDE_PLAYER.getZ() + 2.5);
            hold(context, server, new ItemStack(StickyItems.CYLINDER_PLAYER));
            context.getInput().lookAt(SIDE_PLAYER.below());
            context.waitTicks(2);
            rightClick(context);
            String placed = server.computeOnServer(s -> {
                BlockState state = s.overworld().getBlockState(SIDE_PLAYER);
                if (!state.is(io.github.soryyyn.sticky.registry.StickyBlocks.CYLINDER_PLAYER))
                    return "not placed: " + state;
                Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
                return "facing " + facing + " speed "
                    + ((CylinderPlayerBlockEntity) s.overworld().getBlockEntity(SIDE_PLAYER)).getSpeed();
            });
            check(failures, placed.startsWith("facing west") && !placed.endsWith("speed 0.0"),
                "placed beside a shaft, it takes the shaft at its back: " + placed);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Wax hands-on test failed: " + failures);
        LOGGER.info("Wax hands-on test passed");
    }

    private static void stand(ClientGameTestContext context, TestServerContext server, double x, double z) {
        server.runOnServer(s -> player(s).teleportTo(s.overworld(), x, Y + 1, z, Set.of(), 180, 30, true));
        context.waitTicks(3);
    }

    private static void hold(ClientGameTestContext context, TestServerContext server, ItemStack stack) {
        server.runOnServer(s -> {
            player(s).getInventory().setSelectedSlot(0);
            player(s).getInventory().setItem(0, stack);
        });
        context.waitTicks(3);
    }

    private static void rightClick(ClientGameTestContext context) {
        context.waitTicks(2);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
        context.waitTicks(5);
    }

    private static String pos(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static WaxRecorderBlockEntity recorder(MinecraftServer server) {
        return (WaxRecorderBlockEntity) server.overworld().getBlockEntity(RECORDER);
    }

    private static CylinderPlayerBlockEntity cylinderPlayer(MinecraftServer server) {
        return (CylinderPlayerBlockEntity) server.overworld().getBlockEntity(PLAYER);
    }

    private static CreativeMotorBlockEntity motor(MinecraftServer server, BlockPos pos) {
        return (CreativeMotorBlockEntity) server.overworld().getBlockEntity(pos);
    }

    private static int signal(MinecraftServer server, BlockPos link) {
        return ((RedstoneLinkBlockEntity) server.overworld().getBlockEntity(link)).getReceivedSignal();
    }

    private static boolean waitOnServer(ClientGameTestContext context, TestServerContext server,
        Predicate<MinecraftServer> done, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            if (server.computeOnServer(done::test))
                return true;
            context.waitTick();
        }
        return false;
    }

    private static void check(List<String> failures, boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
