package io.github.soryyyn.elsewhere.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.item.BeltConnectorItem;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.elsewhere.client.depths.pressure.voidport.VoidportNameScreen;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.Act;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.VoidportBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * A Voidport in the Overworld takes a package apart and one in the End, called as its address says, puts it together again, for a tenth of
 * its vacuum at each end and one Stabilized Matter there; what is addressed to nobody or to the tunnel itself rides through; it waits in front as long
 * as the other end has no matter, no vacuum, no moving belt, no room or is not loaded, and goes then; broken, saved or unloaded in the
 * middle, nothing is lost; two that hold a package for each other both get theirs;
 * of two with one name each gets one; a tank, a pump and a line fill one, but only with vacuum of strength 10. A name is typed in, matter goes in by hand and by belts.
 */
public class VoidportClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(60, 160, 60), FAR = new BlockPos(197, 100, 200);
    private static final int RPM = 64, HALF = 3;
    /** Ticks in which a package gets to the other end and out of it, with some to spare. */
    private static final int THROUGH = 200;

    /** A Voidport over the middle of a belt with that way along it. */
    private record Site(ResourceKey<Level> dimension, BlockPos at, Direction.Axis axis) {
        ServerLevel level(MinecraftServer server) {
            return server.getLevel(dimension);
        }

        VoidportBlockEntity on(MinecraftServer server) {
            return (VoidportBlockEntity) level(server).getBlockEntity(at);
        }

        BeltBlockEntity belt(MinecraftServer server) {
            return BeltHelper.getSegmentBE(level(server), at.below());
        }
    }

    private final List<String> failures = new ArrayList<>();
    private int row;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "time set noon", "gamemode creative @a", "effect give @a minecraft:night_vision infinite 0 true", "forceload add 40 40 90 170",
                "execute in minecraft:the_end run forceload add 190 190 210 210"))
                server.runCommand(command);
            look(server, Level.OVERWORLD, BASE.offset(1, 1, -4), 10, 25);
            context.waitTicks(60);
            named(context, server);
            byHand(context, server);
            across(context, server);
            ridesThrough(context, server);
            waitsForMatter(context, server);
            waitsForVacuum(context, server);
            waitsForTheBelt(context, server);
            waitsForRoom(context, server);
            waitsForTheChunk(context, server);
            unloaded(context, server);
            brokenHere(context, server);
            brokenThere(context, server);
            saved(context, server);
            twins(context, server);
            bothWays(context, server, false);
            bothWays(context, server, true);
            fromOneBeltToTheNext(context, server);
            onALine(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("VOIDPORT test failed: " + failures);
    }

    private void named(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site site = next();
        server.runOnServer(s -> {
            build(s, site, "", 0, 10);
            s.getPlayerList().getPlayers().getFirst().setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.getDefaultInstance());
        });
        look(server, Level.OVERWORLD, site.at.offset(0, -1, -3), 0, 10);
        context.waitTicks(20);

        // Act
        context.runOnClient(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(site.at), Direction.NORTH, site.at, false)));
        context.waitTicks(5);
        boolean open = context.computeOnClient(mc -> mc.gui.screen() instanceof VoidportNameScreen);
        context.getInput().typeChars("Home Base");
        context.waitTicks(3);
        context.takeScreenshot("voidport_name");
        context.getInput().pressKey(InputConstants.KEY_RETURN);
        context.waitTicks(10);

        // Assert
        check(open, "a click opens the screen for its name");
        String name = server.computeOnServer(s -> site.on(s).name());
        check(name.equals("Home Base"), "it has the name that was typed: " + name);
        check(context.computeOnClient(mc -> mc.gui.screen() == null && ((VoidportBlockEntity) mc.level.getBlockEntity(site.at)).name().equals("Home Base")),
            "and the screen is closed and the client knows it");
        Hud.shot(context, "voidport_goggles");
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
    }

    private void byHand(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site site = next();
        server.runOnServer(s -> build(s, site, "", 0, 10));
        context.waitTicks(2);

        // Act
        int[] counts = server.computeOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(site.at), Direction.UP, site.at, false);
            player.setGameMode(GameType.SURVIVAL);
            ItemStack held = new ItemStack(ElsewhereItems.STABILIZED_MATTER, 5);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            player.gameMode.useItemOn(player, site.level(s), held, InteractionHand.MAIN_HAND, hit);
            int in = site.on(s).pieces(), left = player.getMainHandItem().getCount();
            Storage<ItemVariant> slot = ItemStorage.SIDED.find(site.level(s), site.at, Direction.NORTH);
            long more, other, out;
            try (Transaction all = Transaction.openOuter()) {
                more = slot.insert(ItemVariant.of(ElsewhereItems.STABILIZED_MATTER), 3, all);
                other = slot.insert(ItemVariant.of(Items.COBBLESTONE), 3, all);
                out = slot.extract(ItemVariant.of(ElsewhereItems.STABILIZED_MATTER), 1, all);
                all.commit();
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, site.level(s), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            player.setShiftKeyDown(false);
            int back = player.getInventory().countItem(ElsewhereItems.STABILIZED_MATTER), none = site.on(s).pieces();
            player.getInventory().clearContent();
            player.inventoryMenu.broadcastFullState();
            player.setGameMode(GameType.CREATIVE);
            return new int[] {in, left, (int) more, (int) other, (int) out, back, none};
        });

        // Assert
        check(counts[0] == 5 && counts[1] == 0, "a click with Stabilized Matter puts all of it in: " + counts[0] + ", " + counts[1] + " left");
        check(counts[2] == 3 && counts[3] == 0 && counts[4] == 0,
            "belts and funnels put in more, nothing else, and take none out: " + counts[2] + ", " + counts[3] + ", " + counts[4]);
        check(counts[5] == 8 && counts[6] == 0, "sneaking with an empty hand takes it all out: " + counts[5] + ", " + counts[6]);
    }

    /** From the Overworld to the End, where the belt runs along z. */
    private void across(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), there = new Site(Level.END, FAR, Direction.Axis.Z);
        server.runOnServer(s -> {
            build(s, here, "Home", 0, 10);
            build(s, there, "End Base", 3, 10);
        });
        look(server, Level.OVERWORLD, here.at.offset(2, 0, -3), 35, 15);
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> send(s, here, "End Base", new ItemStack(Items.DIAMOND, 7)));
        int started = until(context, server, s -> here.on(s).act() == Act.SENDS);
        float[] stands = server.computeOnServer(s -> items(s, here).stream().findFirst().map(box -> new float[] {box.sideOffset, box.angle % 90})
            .orElse(new float[] {9, 9}));
        context.waitTicks(3);
        context.takeScreenshot("voidport_falls");
        int shut = until(context, server, s -> here.on(s).tick(Act.SENDS) >= Act.SENDS.still - 3);
        boolean apart = server.computeOnServer(s -> boxes(s, here).isEmpty() && there.on(s).act() == null && there.on(s).pieces() == 3);
        context.takeScreenshot("voidport_sends");
        int gone = until(context, server, s -> here.on(s).tick(Act.SENDS) >= Act.SENDS.opens + 1);
        context.takeScreenshot("voidport_opens");
        look(server, Level.END, there.at.offset(-3, 0, -2), -56, 15);
        int came = until(context, server, s -> there.on(s).tick(Act.GETS) >= Act.GETS.opens + 2);
        context.waitTicks(1);
        context.takeScreenshot("voidport_gets");
        int out = until(context, server, s -> !boxes(s, there).isEmpty());
        context.waitTicks(10);
        context.takeScreenshot("voidport_got");
        context.waitTicks(30);

        // Assert
        check(started >= 0 && shut >= 0 && gone >= 0 && came >= 0 && out >= 0,
            "it goes from the Overworld to the End: " + started + ", " + shut + ", " + gone + ", " + came + ", " + out);
        check(Math.abs(stands[0]) < 0.05F && stands[1] == 0, "it stands straight in the middle of the tunnel: " + stands[0] + ", " + stands[1]);
        check(apart, "while the doors are shut it is on no belt, and the other end has used nothing yet");
        List<ItemStack> boxes = server.computeOnServer(s -> boxes(s, there));
        check(boxes.size() == 1 && PackageItem.getAddress(boxes.getFirst()).equals("End Base") && holds(boxes.getFirst(), 7),
            "one package came with its address and what is in it: " + boxes);
        check(server.computeOnServer(s -> there.on(s).pieces()) == 2, "it used up one Stabilized Matter");
        float[] left = server.computeOnServer(s -> new float[] {here.on(s).amount(), there.on(s).amount()});
        check(Math.abs(left[0] - 9) < 0.02F && Math.abs(left[1] - 9) < 0.02F, "and a tenth of the vacuum at each end: " + left[0] + ", " + left[1]);
        check(server.computeOnServer(s -> here.on(s).act() == null && there.on(s).act() == null && here.on(s).inside().isEmpty()
            && there.on(s).inside().isEmpty()), "and both rest again");
        look(server, Level.OVERWORLD, BASE.offset(1, 1, -4), 10, 25);
        context.waitTicks(20);
    }

    private void ridesThrough(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site site = next();
        server.runOnServer(s -> build(s, site, "Here", 3, 10));
        context.waitTicks(5);

        // Act
        boolean rests = true;
        List<Integer> took = new ArrayList<>();
        for (String address : List.of("Nobody", "", "Here")) {
            server.runOnServer(s -> send(s, site, address, new ItemStack(Items.DIAMOND)));
            for (int tick = 0; tick < 45; tick++) {
                context.waitTicks(1);
                rests &= server.computeOnServer(s -> site.on(s).act() == null && !site.on(s).waits());
            }
            took.add(server.computeOnServer(s -> past(s, site)));
        }
        server.runOnServer(s -> put(s, site, new ItemStack(Items.COBBLESTONE, 4)));
        context.waitTicks(45);

        // Assert
        check(rests && took.equals(List.of(1, 2, 3)), "packages for nobody, without an address and for the tunnel itself ride through: " + took);
        check(server.computeOnServer(s -> items(s, site).size()) == 4 && server.computeOnServer(s -> items(s, site).stream()
            .filter(item -> item.stack.is(Items.COBBLESTONE)).count()) == 1, "and anything else goes in as well");
        check(server.computeOnServer(s -> site.on(s).pieces() == 3 && site.on(s).amount() == 10), "and nothing is used up");
    }

    private void waitsForMatter(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), there = next();
        server.runOnServer(s -> {
            build(s, here, "", 0, 10);
            build(s, there, "Bare", 0, 10);
        });
        context.waitTicks(5);
        server.runOnServer(s -> send(s, here, "Bare", new ItemStack(Items.DIAMOND, 2)));

        // Act
        context.waitTicks(100);
        boolean waits = server.computeOnServer(s -> waits(s, here));
        look(server, Level.OVERWORLD, here.at.offset(3, 0, -3), 45, 15);
        context.waitTicks(10);
        context.takeScreenshot("voidport_waits");
        server.runOnServer(s -> there.on(s).matter().setItem(0, new ItemStack(ElsewhereItems.STABILIZED_MATTER)));
        int came = until(context, server, s -> past(s, there) == 1);

        // Assert
        check(waits, "without matter at the other end the package waits in front");
        check(came >= 0 && server.computeOnServer(s -> there.on(s).pieces() == 0 && boxes(s, here).isEmpty()), "and goes once there is some: " + came);
    }

    private void waitsForVacuum(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), there = next();
        server.runOnServer(s -> {
            build(s, here, "", 0, 0.9F);
            build(s, there, "Slack", 5, 0.9F);
        });
        context.waitTicks(5);
        server.runOnServer(s -> send(s, here, "Slack", new ItemStack(Items.DIAMOND, 2)));

        // Act
        context.waitTicks(100);
        boolean neither = server.computeOnServer(s -> waits(s, here));
        server.runOnServer(s -> here.on(s).fill(Held.BOTTOM, 10, false));
        context.waitTicks(40);
        boolean one = server.computeOnServer(s -> waits(s, here));
        server.runOnServer(s -> there.on(s).fill(Held.BOTTOM, 10, false));
        int came = until(context, server, s -> past(s, there) == 1);

        // Assert
        check(neither, "with too little vacuum for a package at both ends it waits in front");
        check(one, "and with enough at only its own end too");
        check(came >= 0, "and goes once both have enough: " + came);
    }

    private void waitsForTheBelt(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), there = next();
        server.runOnServer(s -> {
            build(s, here, "", 0, 10);
            build(s, there, "Still", 5, 10);
            motor(s, there, 0);
        });
        context.waitTicks(10);
        server.runOnServer(s -> send(s, here, "Still", new ItemStack(Items.DIAMOND, 2)));

        // Act
        context.waitTicks(80);
        boolean waits = server.computeOnServer(s -> waits(s, here));
        server.runOnServer(s -> motor(s, there, RPM));
        int came = until(context, server, s -> past(s, there) == 1);

        // Assert
        check(waits, "while the other belt stands the package waits in front");
        check(came >= 0, "and goes once it runs: " + came);
    }

    /** The belt at the other end is full of cobblestone, up into the tunnel. */
    private void waitsForRoom(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), there = next();
        server.runOnServer(s -> {
            build(s, here, "", 0, 10);
            build(s, there, "Full", 5, 10);
        });
        context.waitTicks(5);
        for (int i = 0; i < 5; i++) {
            server.runOnServer(s -> put(s, there, new ItemStack(Items.COBBLESTONE)));
            context.waitTicks(20);
        }
        server.runOnServer(s -> send(s, here, "Full", new ItemStack(Items.DIAMOND, 2)));

        // Act
        context.waitTicks(100);
        boolean waits = server.computeOnServer(s -> waits(s, here) && there.on(s).pieces() == 5);
        server.runOnServer(s -> items(s, there).clear());
        int came = until(context, server, s -> boxes(s, there).size() == 1 && past(s, there) == 1);

        // Assert
        check(waits, "while the other belt is full the package waits in front");
        check(came >= 0, "and goes once there is room: " + came);
    }

    /** The one in the End is unloaded. The package neither loads it nor rides through. */
    private void waitsForTheChunk(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), there = new Site(Level.END, FAR.east(7), Direction.Axis.Z);
        server.runOnServer(s -> {
            build(s, here, "", 0, 10);
            build(s, there, "Far Base", 3, 10);
        });
        context.waitTicks(10);
        server.runCommand("execute in minecraft:the_end run forceload remove all");
        int unloaded = until(context, server, s -> !s.getLevel(Level.END).isLoaded(there.at));

        // Act
        server.runOnServer(s -> send(s, here, "Far Base", new ItemStack(Items.DIAMOND, 2)));
        context.waitTicks(100);
        boolean waits = server.computeOnServer(s -> waits(s, here) && !s.getLevel(Level.END).isLoaded(there.at));
        server.runCommand("execute in minecraft:the_end run forceload add 190 190 210 210");
        int came = until(context, server, s -> s.getLevel(Level.END).isLoaded(there.at) && past(s, there) == 1);

        // Assert
        check(unloaded >= 0 && waits, "while the other end is not loaded the package waits in front and does not load it: " + unloaded);
        check(came >= 0, "and goes once it is loaded: " + came);
    }

    /** The chunk in the End goes while a package is put together there. */
    private void unloaded(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), there = new Site(Level.END, FAR.east(7), Direction.Axis.Z);
        server.runOnServer(s -> {
            build(s, here, "", 0, 10);
            there.on(s).fill(Held.BOTTOM, 10, false);
            items(s, there).clear();
        });
        context.waitTicks(5);
        server.runOnServer(s -> send(s, here, "Far Base", new ItemStack(Items.DIAMOND, 7)));
        int handed = until(context, server, s -> !there.on(s).inside().isEmpty());

        // Act
        server.runCommand("execute in minecraft:the_end run forceload remove all");
        int gone = until(context, server, s -> !s.getLevel(Level.END).isLoaded(there.at));
        context.waitTicks(40);
        boolean stays = server.computeOnServer(s -> !s.getLevel(Level.END).isLoaded(there.at));
        server.runCommand("execute in minecraft:the_end run forceload add 190 190 210 210");
        int came = until(context, server, s -> s.getLevel(Level.END).isLoaded(there.at) && past(s, there) == 1);

        // Assert
        List<ItemStack> boxes = server.computeOnServer(s -> boxes(s, there));
        check(handed >= 0 && gone >= 0 && gone < Act.GETS.out - Act.GETS.sucked && stays, "its chunk is unloaded before the package is out: " + handed + ", " + gone);
        check(came >= 0 && boxes.size() == 1 && holds(boxes.getFirst(), 7), "and the package comes out once it is loaded again: " + came + ", " + boxes);
    }

    private void brokenHere(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), there = next();
        server.runOnServer(s -> {
            build(s, here, "", 2, 10);
            build(s, there, "Whole", 5, 10);
        });
        context.waitTicks(5);
        server.runOnServer(s -> send(s, here, "Whole", new ItemStack(Items.DIAMOND, 7)));
        int middle = until(context, server, s -> here.on(s).tick(Act.SENDS) >= Act.SENDS.still);

        // Act
        server.runOnServer(s -> here.level(s).destroyBlock(here.at, false));
        until(context, server, s -> matter(dropped(s, here)) > 0 && dropped(s, here).stream().anyMatch(PackageItem::isPackage));
        List<ItemStack> lies = server.computeOnServer(s -> dropped(s, here));
        context.waitTicks(80);

        // Assert
        check(middle >= 0 && lies.stream().filter(PackageItem::isPackage).count() == 1 && lies.stream().anyMatch(stack -> holds(stack, 7)),
            "broken while the package is apart, the first end drops it: " + lies);
        check(matter(lies) == 2, "and its matter: " + matter(lies));
        check(server.computeOnServer(s -> there.on(s).act() == null && there.on(s).pieces() == 5 && !there.on(s).waits() && boxes(s, there).isEmpty()),
            "and the other one opens again and has used nothing");
    }

    private void brokenThere(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), early = next(), again = next(), late = next();
        server.runOnServer(s -> {
            build(s, here, "", 0, 10);
            build(s, early, "Early", 5, 10);
            build(s, again, "", 0, 10);
            build(s, late, "Late", 5, 10);
        });
        context.waitTicks(5);
        server.runOnServer(s -> {
            send(s, here, "Early", new ItemStack(Items.DIAMOND, 7));
            send(s, again, "Late", new ItemStack(Items.DIAMOND, 6));
        });

        // Act
        int apart = until(context, server, s -> here.on(s).tick(Act.SENDS) >= Act.SENDS.knock2);
        server.runOnServer(s -> early.level(s).destroyBlock(early.at, false));
        int handed = until(context, server, s -> !late.on(s).inside().isEmpty());
        context.waitTicks(10);
        server.runOnServer(s -> late.level(s).destroyBlock(late.at, false));
        until(context, server, s -> matter(dropped(s, late)) > 0 && dropped(s, late).stream().anyMatch(PackageItem::isPackage));
        List<ItemStack> lies = server.computeOnServer(s -> dropped(s, late));
        context.waitTicks(80);

        // Assert
        List<ItemStack> back = server.computeOnServer(s -> boxes(s, here));
        check(apart >= 0 && back.size() == 1 && holds(back.getFirst(), 7) && server.computeOnServer(s -> past(s, here) == 1 && here.on(s).act() == null),
            "without another end the package is back on its belt and rides on: " + back);
        check(handed >= 0 && lies.stream().filter(stack -> holds(stack, 6)).count() == 1,
            "broken while it puts one together, the second end drops it: " + lies);
        check(matter(lies) == 4, "and the matter it has left: " + matter(lies));
        check(server.computeOnServer(s -> boxes(s, again).isEmpty()), "and there is only one of it");
    }

    /** Each end is saved and loaded in the middle, as if its chunk was. */
    private void saved(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), there = next();
        server.runOnServer(s -> {
            build(s, here, "", 0, 10);
            build(s, there, "Again", 5, 10);
        });
        context.waitTicks(5);
        server.runOnServer(s -> send(s, here, "Again", new ItemStack(Items.DIAMOND, 7)));
        int middle = until(context, server, s -> here.on(s).tick(Act.SENDS) >= Act.SENDS.knock1);

        // Act
        server.runOnServer(s -> reload(s, here));
        context.waitTicks(20);
        int kept = server.computeOnServer(s -> boxes(s, here).size() + (here.on(s).inside().isEmpty() ? 0 : 1));
        server.runOnServer(s -> here.on(s).fill(Held.BOTTOM, 10, false));
        int handed = until(context, server, s -> !there.on(s).inside().isEmpty());
        context.waitTicks(15);
        server.runOnServer(s -> reload(s, there));
        int came = until(context, server, s -> past(s, there) == 1);
        context.waitTicks(60);

        // Assert
        check(middle >= 0 && kept == 1, "loaded in the middle, the first end still has the package: " + kept);
        List<ItemStack> boxes = server.computeOnServer(s -> boxes(s, there));
        check(handed >= 0 && came >= 0 && boxes.size() == 1 && holds(boxes.getFirst(), 7) && server.computeOnServer(s -> boxes(s, here).isEmpty()),
            "and sends it again, and the second one, loaded in the middle, finishes it: " + handed + ", " + came + ", " + boxes);
        check(server.computeOnServer(s -> there.on(s).pieces()) == 4, "for one Stabilized Matter");
    }

    private void twins(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), one = next(), two = next();
        server.runOnServer(s -> {
            build(s, here, "", 0, 10);
            build(s, one, "Twin", 5, 10);
            build(s, two, "Twin", 5, 10);
        });
        context.waitTicks(5);

        // Act
        for (int i = 0; i < 2; i++) {
            server.runOnServer(s -> {
                for (Site site : List.of(here, one, two))
                    site.on(s).fill(Held.BOTTOM, 10, false);
                send(s, here, "Twin", new ItemStack(Items.DIAMOND));
            });
            context.waitTicks(THROUGH);
        }

        // Assert
        int[] got = server.computeOnServer(s -> new int[] {past(s, one), past(s, two)});
        check(got[0] == 1 && got[1] == 1, "of two with one name each gets one package: " + got[0] + ", " + got[1]);
    }

    /**
     * Two that each lose the end they send to, and then hold a package that only the other one of them can still take. If so, the one that
     * makes room first is saved and loaded while it has set its package aside.
     */
    private void bothWays(ClientGameTestContext context, TestServerContext server, boolean reloaded) {
        // Arrange
        Site one = next(), two = next(), otherOne = next(), otherTwo = next();
        server.runOnServer(s -> {
            build(s, one, "One", 0, 10);
            build(s, two, "Two", 0, 10);
            build(s, otherOne, "One", 5, 10);
            build(s, otherTwo, "Two", 5, 10);
        });
        context.waitTicks(5);
        server.runOnServer(s -> {
            send(s, one, "Two", new ItemStack(Items.DIAMOND, 2));
            send(s, two, "One", new ItemStack(Items.DIAMOND, 1));
        });
        int apart = until(context, server, s -> one.on(s).tick(Act.SENDS) >= Act.SENDS.knock1 && two.on(s).tick(Act.SENDS) >= Act.SENDS.knock1);
        server.runOnServer(s -> {
            for (Site site : List.of(otherOne, otherTwo))
                site.level(s).destroyBlock(site.at, false);
        });
        context.waitTicks(60);
        boolean hold = server.computeOnServer(s -> one.on(s).waits() && two.on(s).waits() && one.on(s).belt().holds() && two.on(s).belt().holds());

        // Act
        server.runOnServer(s -> {
            for (Site site : List.of(one, two)) {
                site.on(s).fill(Held.BOTTOM, 10, false);
                site.on(s).matter().setItem(0, new ItemStack(ElsewhereItems.STABILIZED_MATTER, 5));
            }
        });
        int madeRoom = !reloaded ? 0 : until(context, server, s -> {
            for (Site site : List.of(one, two))
                if (site.on(s).tick(Act.GETS) > Act.GETS.shut && boxes(s, site).isEmpty()) {
                    reload(s, site);
                    return true;
                }
            return false;
        });
        int first = until(context, server, s -> {
            List.of(one, two).forEach(site -> site.on(s).fill(Held.BOTTOM, 10, false));
            return past(s, one) + past(s, two) == 1;
        });
        int both = until(context, server, s -> past(s, one) == 1 && past(s, two) == 1);
        context.waitTicks(40);

        // Assert
        check(apart >= 0 && hold, "two that lose their other ends each hold a package for the other in the middle: " + apart);
        check(madeRoom >= 0 && first >= 0 && both >= 0, "and still get them to each other" + (reloaded ? ", loaded with one set aside: " : ": ") + madeRoom + ", " + first + ", " + both);
        List<ItemStack> ones = server.computeOnServer(s -> boxes(s, one)), twos = server.computeOnServer(s -> boxes(s, two));
        check(ones.size() == 1 && holds(ones.getFirst(), 1) && twos.size() == 1 && holds(twos.getFirst(), 2), "each one package, the right one: " + ones + ", " + twos);
        check(server.computeOnServer(s -> one.on(s).pieces() == 4 && two.on(s).pieces() == 4 && one.on(s).act() == null && two.on(s).act() == null),
            "for one Stabilized Matter each");
        // named alike, they would take the packages of the next two
        server.runOnServer(s -> {
            for (Site site : List.of(one, two))
                site.level(s).destroyBlock(site.at, false);
        });
    }

    /** The tunnel is over the first piece of its belt, so a package has to wait on the belt before that. */
    private void fromOneBeltToTheNext(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), there = next();
        server.runOnServer(s -> {
            build(s, here, "", 0, 10);
            build(s, there, "Next", 0, 10);
        });
        context.waitTicks(5);
        Direction way = server.computeOnServer(s -> here.belt(s).getMovementFacing());
        Site moved = new Site(Level.OVERWORLD, here.at.relative(way, HALF + 1), Direction.Axis.X);
        server.runOnServer(s -> {
            ServerLevel level = here.level(s);
            BlockPos first = moved.at.below(), last = first.relative(way, 2);
            level.destroyBlock(here.at, false);
            level.setBlockAndUpdate(first, Blocks.AIR.defaultBlockState());
            belt(level, way.getStepX() > 0 ? first : last, way.getStepX() > 0 ? last : first);
            level.setBlockAndUpdate(last.relative(way), Blocks.SMOOTH_STONE.defaultBlockState());
            place(level, moved.at, "", 0, 10);
        });
        context.waitTicks(5);

        // Act
        server.runOnServer(s -> send(s, here, "Next", new ItemStack(Items.DIAMOND, 7)));
        context.waitTicks(100);
        boolean waits = server.computeOnServer(s -> moved.on(s).waits() && boxes(s, here).size() == 1 && boxes(s, moved).isEmpty());
        server.runOnServer(s -> there.on(s).matter().setItem(0, new ItemStack(ElsewhereItems.STABILIZED_MATTER)));
        int came = until(context, server, s -> past(s, there) == 1);

        // Assert
        check(waits, "over the first piece of a belt, the package waits at the end of the belt before it");
        check(came >= 0, "and goes from there: " + came);
    }

    /** A tank, a line, a pump turned at 128 RPM and a line, as one has them at home. At first there is vacuum of strength 9 in the tank, then of 10. */
    private void onALine(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = next(), there = next();
        server.runOnServer(s -> {
            build(s, there, "Lined", 8, 10);
            build(s, here, "", 0, 0);
            ServerLevel level = here.level(s);
            BlockPos top = here.at.above(), pump = top.west(1), tank = top.west(3);
            level.setBlockAndUpdate(tank, PressureBlocks.VACUUM_TANK.defaultBlockState());
            PressureHolder.at(level, tank).fill(9, 80, false);
            for (BlockPos pipe : List.of(top, tank.east()))
                level.setBlockAndUpdate(pipe, PressureBlocks.VACUUM_LINE.defaultBlockState());
            level.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
            level.setBlockAndUpdate(pump.north(), AllBlocks.COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            level.setBlockAndUpdate(pump.north().west(), AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
            ((CreativeMotorBlockEntity) level.getBlockEntity(pump.north().west())).generatedSpeed.setValue(-128);
        });

        // Act
        context.waitTicks(200);
        float[] weak = server.computeOnServer(s -> new float[] {here.on(s).amount(), here.on(s).wrong(), PressureHolder.at(here.level(s), here.at.above().west(3)).amount()});
        server.runOnServer(s -> {
            PressureHolder tank = PressureHolder.at(here.level(s), here.at.above().west(3));
            tank.held().clear();
            tank.fill(Held.BOTTOM, 80, false);
        });
        int full = until(context, server, 6 * THROUGH, s -> here.on(s).amount() > 9.99F);
        for (int i = 0; i < 3; i++) {
            server.runOnServer(s -> send(s, here, "Lined", new ItemStack(Items.DIAMOND)));
            context.waitTicks(20);
        }
        int came = 0;
        while (came < 6 * THROUGH && server.computeOnServer(s -> past(s, there)) < 3) {
            server.runOnServer(s -> there.on(s).fill(Held.BOTTOM, 10, false));
            context.waitTicks(5);
            came += 5;
        }
        look(server, Level.OVERWORLD, here.at.offset(2, 1, -5), 22, 15);
        context.waitTicks(10);
        context.takeScreenshot("voidport_line");

        // Assert
        check(weak[0] == 0 && weak[1] == 9 && weak[2] == 80, "vacuum of strength 9 stays in its tank, and the Voidport knows it is too weak: " + Arrays.toString(weak));
        check(full >= 0, "a pump at 128 RPM fills it through a line: " + full + " ticks");
        check(server.computeOnServer(s -> past(s, there)) == 3, "and keeps it at work: three packages in " + came + " ticks");
    }

    /** The next free place in the Overworld for one. */
    private Site next() {
        int at = row++;
        return new Site(Level.OVERWORLD, BASE.offset(at % 2 * 14, 0, at / 2 * 5), Direction.Axis.X);
    }

    /** One over the middle of a running belt that ends at a wall, so that nothing falls off. */
    private static void build(MinecraftServer server, Site site, String name, int matter, float amount) {
        ServerLevel level = site.level(server);
        Direction along = Direction.get(Direction.AxisDirection.POSITIVE, site.axis);
        BlockPos from = site.at.below().relative(along, -HALF), to = site.at.below().relative(along, HALF);
        belt(level, from, to);
        for (BlockPos end : List.of(from.relative(along, -1), to.relative(along)))
            level.setBlockAndUpdate(end, Blocks.SMOOTH_STONE.defaultBlockState());
        place(level, site.at, name, matter, amount);
    }

    private static void belt(ServerLevel level, BlockPos from, BlockPos to) {
        Direction.Axis across = from.getX() == to.getX() ? Direction.Axis.X : Direction.Axis.Z;
        BlockState shaft = AllBlocks.SHAFT.defaultBlockState().setValue(BlockStateProperties.AXIS, across);
        level.setBlockAndUpdate(from, shaft);
        level.setBlockAndUpdate(to, shaft);
        BeltConnectorItem.createBelts(level, from, to);
        BlockPos motor = from.relative(Direction.get(Direction.AxisDirection.NEGATIVE, across));
        level.setBlockAndUpdate(motor, AllBlocks.CREATIVE_MOTOR.defaultBlockState()
            .setValue(BlockStateProperties.FACING, Direction.get(Direction.AxisDirection.POSITIVE, across)));
        ((CreativeMotorBlockEntity) level.getBlockEntity(motor)).generatedSpeed.setValue(RPM);
    }

    private static void motor(MinecraftServer server, Site site, int rpm) {
        BlockPos at = site.at.below().west(HALF).north();
        ((CreativeMotorBlockEntity) site.level(server).getBlockEntity(at)).generatedSpeed.setValue(rpm);
    }

    private static void place(ServerLevel level, BlockPos at, String name, int matter, float amount) {
        level.setBlockAndUpdate(at, Block.updateFromNeighbourShapes(PressureMachines.VOIDPORT.defaultBlockState(), level, at));
        VoidportBlockEntity voidport = (VoidportBlockEntity) level.getBlockEntity(at);
        voidport.fill(Held.BOTTOM, amount, false);
        if (matter > 0)
            voidport.matter().setItem(0, new ItemStack(ElsewhereItems.STABILIZED_MATTER, matter));
        voidport.setName(name);
    }

    /** Puts a package with that address and that in it on the belt's first piece. */
    private static void send(MinecraftServer server, Site site, String address, ItemStack what) {
        ItemStack box = PackageItem.containing(List.of(what));
        PackageItem.addAddress(box, address);
        put(server, site, box);
    }

    private static void put(MinecraftServer server, Site site, ItemStack stack) {
        BlockPos first = site.at.below().relative(site.belt(server).getMovementFacing(), -HALF);
        ItemStack left = BlockEntityBehaviour.get(site.level(server), first, DirectBeltInputBehaviour.TYPE).handleInsertion(stack, Direction.UP, false);
        if (!left.isEmpty())
            throw new IllegalStateException("The belt at " + first + " did not take " + stack);
    }

    private static List<TransportedItemStack> items(MinecraftServer server, Site site) {
        BeltBlockEntity belt = site.belt(server);
        return belt == null || belt.getControllerBE() == null ? List.of() : belt.getControllerBE().getInventory().getTransportedItems();
    }

    private static List<ItemStack> boxes(MinecraftServer server, Site site) {
        return items(server, site).stream().map(item -> item.stack.copy()).filter(PackageItem::isPackage).toList();
    }

    /** How many things are on the belt behind the tunnel. */
    private static int past(MinecraftServer server, Site site) {
        BeltBlockEntity belt = site.belt(server);
        if (belt == null || belt.getControllerBE() == null)
            return 0;
        float way = Math.signum(belt.getDirectionAwareBeltMovementSpeed());
        return (int) items(server, site).stream().filter(item -> (item.beltPosition - belt.index - 0.5F) * way > 0.4F).count();
    }

    /** Whether a package stands right in front of its doors, and those are open. */
    private static boolean waits(MinecraftServer server, Site site) {
        BeltBlockEntity belt = site.belt(server);
        float way = Math.signum(belt.getDirectionAwareBeltMovementSpeed());
        List<TransportedItemStack> items = items(server, site);
        return site.on(server).waits() && site.on(server).act() == null && items.size() == 1
            && Math.abs((items.getFirst().beltPosition - belt.index - 0.5F) * way + 0.875F) < 0.01F;
    }

    /** What was dropped there: it lies about, a package as an entity of Create's own, or fell onto the belt. */
    private static List<ItemStack> dropped(MinecraftServer server, Site site) {
        AABB there = new AABB(site.at).inflate(3, 60, 2);
        List<ItemStack> lies = new ArrayList<>();
        site.level(server).getEntitiesOfClass(ItemEntity.class, there).forEach(item -> lies.add(item.getItem().copy()));
        site.level(server).getEntitiesOfClass(PackageEntity.class, there).forEach(box -> lies.add(box.getBox().copy()));
        items(server, site).forEach(item -> lies.add(item.stack.copy()));
        return lies;
    }

    private static int matter(List<ItemStack> lies) {
        return lies.stream().filter(stack -> stack.is(ElsewhereItems.STABILIZED_MATTER)).mapToInt(ItemStack::getCount).sum();
    }

    private static boolean holds(ItemStack box, int diamonds) {
        return PackageItem.isPackage(box) && PackageItem.getContents(box).getItem(0).is(Items.DIAMOND) && PackageItem.getContents(box).getItem(0).getCount() == diamonds;
    }

    private static void reload(MinecraftServer server, Site site) {
        ServerLevel level = site.level(server);
        CompoundTag saved = site.on(server).saveWithFullMetadata(server.registryAccess());
        level.setBlockEntity(BlockEntity.loadStatic(site.at, level.getBlockState(site.at), saved, server.registryAccess()));
    }

    /** Waits until that is so and says how many ticks that took, or -1 if it took too long. */
    private static int until(ClientGameTestContext context, TestServerContext server, Predicate<MinecraftServer> so) {
        return until(context, server, 2 * THROUGH, so);
    }

    private static int until(ClientGameTestContext context, TestServerContext server, int most, Predicate<MinecraftServer> so) {
        for (int tick = 0; tick < most; tick++) {
            if (server.computeOnServer(so::test))
                return tick;
            context.waitTicks(1);
        }
        return -1;
    }

    private static void look(TestServerContext server, ResourceKey<Level> dimension, BlockPos from, float yaw, float pitch) {
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(s.getLevel(dimension), from.getX() + 0.5, from.getY(), from.getZ() + 0.5, Set.of(), yaw, pitch, true);
        });
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
