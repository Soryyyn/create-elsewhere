package io.github.soryyyn.elsewhere.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.client.content.logistics.stockTicker.StockKeeperRequestScreen;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerInteractionHandler;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.client.gullet.GloamGulletTooltipBehaviour;
import io.github.soryyyn.elsewhere.client.tether.TetherLinksScreen;
import io.github.soryyyn.elsewhere.tether.PlayerAddress;
import io.github.soryyyn.elsewhere.tether.GloamTetherItem;
import io.github.soryyyn.elsewhere.tether.TetherDeliveries;
import io.github.soryyyn.elsewhere.tether.TetherDelivery;
import io.github.soryyyn.elsewhere.client.tether.TetherScreen;
import io.github.soryyyn.elsewhere.client.ticker.DeliverToMe;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlock;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity.Status;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.gullet.GulletDirectory;
import io.github.soryyyn.elsewhere.gullet.GulletInventory;
import io.github.soryyyn.elsewhere.gullet.GulletMenu;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import io.github.soryyyn.elsewhere.ticker.GulletReach;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Gloam Tether: what a Gullet brings to a player and what it keeps, an order from the Nether, a base that isn't loaded,
 * and a floating package that outlasts death, a trip and a restart.
 */
public class GloamTetherClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200, Y1 = Y + 1;
    /** The fronts, facing south. */
    private static final BlockPos BASE = new BlockPos(0, Y1, 0), OTHER = new BlockPos(-6, Y1, 0);
    private static final BlockPos PACKAGER = new BlockPos(2, Y1, -1), CHEST = PACKAGER.east(), LINK = PACKAGER.above(),
        TICKER = new BlockPos(6, Y1, 3);
    /** Fronts too: a postbox of the player's own, and one that shares the packager with {@link #BASE}. */
    private static final BlockPos OWN = new BlockPos(-6, Y1, 8), NEAR = new BlockPos(3, Y1, 2);
    private static final int WAITING_FOR_PLAYERS = GulletInventory.WAITING_SLOTS - 1;
    private static final Vec3 NETHER_SPOT = new Vec3(8.5, 101, 8.5);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        TestWorldSave save;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            save = singleplayer.getWorldSave();
            TestServerContext server = singleplayer.getServer();
            build(context, server);
            testLinking(context, server);
            testPages(context, server);
            testWaiting(context, server);
            testTaking(context, server);
            testRow(context, server);
            testPostbox(context, server);
            testSharedPackager(context, server);
            testTicker(context, server);
            testOrderFromNether(context, server);
            testOutlasting(context, server);
        }
        try (TestSingleplayerContext singleplayer = save.open()) {
            TestServerContext server = singleplayer.getServer();
            waitUntil(context, server, s -> shown(s).size() == 1, 100, "after a restart the package floats there again");
            server.runOnServer(s -> {
                check(TetherDeliveries.get(s).count(player(s)) == 1, "once");
                shown(s).getFirst().interact(player(s), InteractionHand.MAIN_HAND, Vec3.ZERO);
                check(count(player(s), Items.DIAMOND) == 3, "with what was in it: " + count(player(s), Items.DIAMOND));
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Gloam Tether test failed: " + failures);
        LOGGER.info("Gloam Tether test passed");
    }

    private void build(ClientGameTestContext context, TestServerContext server) {
        for (String command : List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamerule immediate_respawn true", "gamerule keep_inventory true", "gamemode creative @a",
            "fill -12 " + Y + " -8 12 " + Y + " 12 minecraft:grass_block",
            "fill -12 " + Y1 + " -8 12 " + (Y + 8) + " 12 minecraft:air",
            "setworldspawn 0 " + Y1 + " 6", "tp @a 0.5 " + Y1 + " 5.5 180 20",
            "execute in minecraft:the_nether run forceload add 2 2 14 14"))
            server.runCommand(command);
        waitUntil(context, server, s -> s.getLevel(Level.NETHER).isLoaded(BlockPos.containing(NETHER_SPOT)), 200,
            "the Nether spot loads");
        for (String command : List.of(
            "execute in minecraft:the_nether run fill 2 100 2 14 100 14 minecraft:netherrack",
            "execute in minecraft:the_nether run fill 2 101 2 14 105 14 minecraft:air",
            "execute in minecraft:the_nether run forceload remove all"))
            server.runCommand(command);
        UUID network = UUID.randomUUID();
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                Identifier.parse("create_elsewhere:gloam_tether"))).isPresent(), "the recipe loads");
            for (BlockPos pos : List.of(BASE, OTHER))
                level.setBlockAndUpdate(pos, ElsewhereBlocks.GLOAM_GULLET.defaultBlockState()
                    .setValue(GloamGulletBlock.FACING, Direction.SOUTH));
            level.setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
            ((ChestBlockEntity) level.getBlockEntity(CHEST)).setItem(0, new ItemStack(Items.EMERALD, 32));
            level.setBlockAndUpdate(PACKAGER, block("create:packager").defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
            level.setBlockAndUpdate(LINK, block("create:stock_link").defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
            level.setBlockAndUpdate(TICKER, block("create:stock_ticker").defaultBlockState());
            // the request screen stays open only with a keeper at the ticker
            level.setBlockAndUpdate(TICKER.east(), block("create:blaze_burner").defaultBlockState()
                .setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING));
        });
        context.waitTicks(4);
        server.runOnServer(s -> {
            ((PackagerLinkBlockEntity) s.overworld().getBlockEntity(LINK)).behaviour.freqId = network;
            ((StockTickerBlockEntity) s.overworld().getBlockEntity(TICKER))
                .getBehaviour(LogisticallyLinkedBehaviour.TYPE).freqId = network;
            for (BlockPos pos : List.of(BASE, OTHER))
                gullet(s, pos).activate();
            gullet(s, OTHER).frequency().setFrequency(true, new ItemStack(Items.ENDER_PEARL));
            gullet(s, OTHER).setMode(GulletDirection.RECEIVE, GulletSplit.ROUND_ROBIN);
        });
    }

    private void testLinking(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> packager(s).heldBox = box(new ItemStack(Items.COAL), PlayerAddress.of(name(s))));
        context.waitTicks(30);
        server.runOnServer(s -> {
            check(!packager(s).heldBox.isEmpty() && gullet(s, BASE).inventory.count(true) == 0,
                "a Gullet without a link leaves packages for players in the packager");
            packager(s).heldBox = ItemStack.EMPTY;
        });
        server.runOnServer(s -> {
            ServerPlayer player = player(s);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ElsewhereItems.GLOAM_TETHER));
            click(player, BASE.north());
            check(links(player) == 0 && player.containerMenu instanceof GulletMenu,
                "a Gullet without items gives no link, the click opens its screen");
            player.closeContainer();
            gullet(s, BASE).frequency().setFrequency(true, new ItemStack(Items.ENDER_PEARL));
            gullet(s, BASE).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            click(player, BASE.north(2).west());
            check(links(player) == 1 && GloamTetherItem.carries(player, gullet(s, BASE).channel())
                && player.containerMenu == player.inventoryMenu, "a click on any of its blocks adds its link");
            click(player, BASE);
            check(links(player) == 1 && player.containerMenu instanceof GulletMenu,
                "a second click opens the Gullet's screen");
            player.closeContainer();
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BuiltInRegistries.ITEM.getValue(
                Identifier.parse("create:goggles"))));
            look(player, new Vec3(0.5, Y1, 3.5), Vec3.atCenterOf(BASE));
        });
        context.waitTicks(20);
        check(goggles(context, BASE).contains("Gloam Tether linked"), "goggles show it: " + goggles(context, BASE));
        context.takeScreenshot("gloam_tether_goggles");
        server.runOnServer(s -> gullet(s, BASE).frequency().setFrequency(false, new ItemStack(Items.CLOCK)));
        context.waitTicks(15);
        check(!goggles(context, BASE).contains("Gloam Tether linked"), "not at a Gullet with other items");
        server.runOnServer(s -> {
            gullet(s, BASE).frequency().setFrequency(false, ItemStack.EMPTY);
            player(s).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        });
        context.waitTicks(10);
    }

    private void testPages(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ElsewhereItems.GLOAM_TETHER));
            player(s).getInventory().setItem(9, new ItemStack(Items.ENDER_PEARL, 16));
            player(s).getInventory().setItem(10, new ItemStack(Items.CLOCK, 16));
            player(s).getMainHandItem().use(player(s).level(), player(s), InteractionHand.MAIN_HAND);
        });
        waitUntilClient(context, mc -> screen(mc) != null, 40, "used in the air the Tether opens the order screen");
        context.waitTicks(5);
        context.takeScreenshot("gloam_tether_no_links");
        turn(context, "Links");
        waitUntilClient(context, mc -> mc.gui.screen() instanceof TetherLinksScreen, 40, "its button opens the links page");
        place(context, 12, 0);
        place(context, 12, 4);
        place(context, 13, 5);
        context.waitTicks(10);
        context.takeScreenshot("gloam_tether_links");
        server.runOnServer(s -> check(links(player(s)) == 2
            && GloamTetherItem.carries(player(s), gullet(s, BASE).channel())
            && player(s).getInventory().countItem(Items.ENDER_PEARL) == 16, "items set two links and stay the player's: "
            + links(player(s))));
        turn(context, "Order");
        waitUntilClient(context, mc -> screen(mc) != null && !screen(mc).gullets().isEmpty()
            && mc.player.containerMenu == mc.player.inventoryMenu, 60, "back on the order screen a linked Gullet is there");
        server.runOnServer(s -> check(player(s).containerMenu == player(s).inventoryMenu, "the links page is closed"));
        turn(context, "Links");
        waitUntilClient(context, mc -> mc.gui.screen() instanceof TetherLinksScreen page && page.getMenu().slots.get(4)
            .hasItem(), 40, "the links are still there");
        context.runOnClient(mc -> mc.gameMode.handleContainerInput(
            ((TetherLinksScreen) mc.gui.screen()).getMenu().containerId, 0, 0, ContainerInput.PICKUP, mc.player));
        context.waitTicks(10);
        server.runOnServer(s -> {
            check(links(player(s)) == 1 && !GloamTetherItem.carries(player(s), gullet(s, BASE).channel()),
                "a click with an empty hand clears a link");
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        waitUntilClient(context, mc -> mc.gui.screen() == null, 20, "without the Tether in hand the page closes");
        server.runOnServer(s -> player(s).getInventory().clearContent());
        context.waitTicks(5);
    }

    private static void turn(ClientGameTestContext context, String button) {
        context.runOnClient(mc -> {
            mc.gui.toastManager().clear();
            for (var widget : Screens.getWidgets(mc.gui.screen()))
                if (widget instanceof AbstractButton turn && button.equals(turn.getMessage().getString()))
                    turn.onPress(new KeyEvent(257, 0, 0));
        });
    }

    /** Clicks the inventory's slot, the link slot, and puts the rest back. */
    private static void place(ClientGameTestContext context, int from, int link) {
        for (int slot : new int[] {from, link, from}) {
            context.runOnClient(mc -> mc.gameMode.handleContainerInput(
                ((TetherLinksScreen) mc.gui.screen()).getMenu().containerId, slot, 0, ContainerInput.PICKUP, mc.player));
            context.waitTicks(2);
        }
    }

    private static List<String> goggles(ClientGameTestContext context, BlockPos pos) {
        return context.computeOnClient(mc -> {
            List<Component> lines = new ArrayList<>();
            new GloamGulletTooltipBehaviour((GloamGulletBlockEntity) mc.level.getBlockEntity(pos))
                .addToGoggleTooltip(lines, false);
            return lines.stream().map(line -> line.getString().trim()).toList();
        });
    }

    private static int links(ServerPlayer player) {
        return GloamTetherItem.links(player.getMainHandItem()).size();
    }

    private void testWaiting(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            GloamGulletBlockEntity gullet = gullet(s, BASE);
            for (int i = 0; i < GulletInventory.WAITING_SLOTS; i++)
                gullet.inventory.insertExist(box(new ItemStack(Items.COAL), "@Typo"));
            check(gullet.inventory.freeWaiting() == 1, "packages for a player leave a slot free: "
                + gullet.inventory.freeWaiting());
            check(gullet.inventory.insertExist(box(new ItemStack(Items.COAL), "Storage")) == 1, "for one to a Gullet");
            gullet.inventory.setItem(GulletInventory.WAITING_SLOTS - 1, ItemStack.EMPTY);
            gullet.inventory.clearContent();
            GulletDirectory directory = GulletDirectory.get(s);
            GlobalPos gone = GlobalPos.of(Level.OVERWORLD, BASE.above(3));
            directory.update(new GulletDirectory.Entry(gone, gullet.channel(), "", Status.IDLE, GulletDirection.SEND,
                List.of(), List.of(name(s))));
            directory.dropMissing(s);
            check(directory.get(gone) == null && directory.get(gullet.globalPos()) != null,
                "a Gullet that is gone without being broken leaves the directory");
        });
        server.runOnServer(s -> {
            GulletInventory inventory = gullet(s, BASE).inventory;
            inventory.setItem(0, box(new ItemStack(Items.IRON_INGOT), "@Nobody"));
            inventory.setItem(1, box(new ItemStack(Items.DIAMOND), PlayerAddress.of(name(s))));
            inventory.setItem(2, box(new ItemStack(Items.GOLD_INGOT), "Storage"));
            inventory.setItem(3, PackageItem.containing(List.of(new ItemStack(Items.GOLD_INGOT))));
        });
        waitUntil(context, server, s -> gullet(s, OTHER).inventory.count(false) == 2, 200,
            "other packages go past those for players who can't be reached");
        waitUntil(context, server, s -> gullet(s, BASE).status() == Status.NO_PLAYER, 80, "the Gullet says who it waits for");
        server.runOnServer(s -> {
            check(gullet(s, BASE).inventory.count(true) == 2, "both wait: one is offline, one has no Tether");
            check(TetherDeliveries.get(s).count(player(s)) == 0, "and nothing came");
            check(BlockEntityBehaviour.get(s.overworld(), BASE, DirectBeltInputBehaviour.TYPE).handleInsertion(
                box(new ItemStack(Items.GOLD_INGOT), "Storage"), Direction.NORTH, false).isEmpty(),
                "a belt can still put one in for another Gullet");
        });
        waitUntil(context, server, s -> gullet(s, OTHER).inventory.count(false) == 3, 100, "which gets it");
        server.runOnServer(s -> {
            ItemStack tether = new ItemStack(ElsewhereItems.GLOAM_TETHER);
            player(s).setItemInHand(InteractionHand.MAIN_HAND, tether);
            click(player(s), BASE);
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player(s).getInventory().setItem(20, tether);
            player(s).setGameMode(GameType.SPECTATOR);
        });
        context.waitTicks(60);
        server.runOnServer(s -> {
            check(TetherDeliveries.get(s).count(player(s)) == 0, "a spectator gets nothing");
            gullet(s, OTHER).frequency().setFrequency(false, new ItemStack(Items.CLOCK));
            gullet(s, OTHER).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            gullet(s, OTHER).inventory.clearContent();
            gullet(s, OTHER).inventory.setItem(0, box(new ItemStack(Items.COAL), PlayerAddress.of(name(s))));
            player(s).setGameMode(GameType.CREATIVE);
            look(player(s), new Vec3(0.5, Y1, 5.5), new Vec3(0.5, Y1 + 0.6, 3));
        });
    }

    private void testTaking(ClientGameTestContext context, TestServerContext server) {
        waitUntil(context, server, s -> shown(s).size() == 1, 100, "with the Tether anywhere in the inventory it comes");
        context.waitTicks(60);
        context.takeScreenshot("tether_delivery");
        server.runOnServer(s -> {
            check(count(player(s), Items.DIAMOND) == 0, "it floats until it is taken");
            check(gullet(s, OTHER).inventory.count(true) == 1, "a Gullet on another link keeps its package");
            gullet(s, OTHER).inventory.clearContent();
            shown(s).getFirst().interact(player(s), InteractionHand.MAIN_HAND, Vec3.ZERO);
            check(count(player(s), Items.DIAMOND) == 1 && TetherDeliveries.get(s).count(player(s)) == 0,
                "a right click takes it");
            check(count(player(s), Items.GOLD_INGOT) == 0, "what wasn't for the player never came");
            gullet(s, BASE).inventory.clearContent();
        });
        waitUntil(context, server, s -> shown(s).isEmpty(), 100, "then the pool closes");
        check(context.computeOnClient(mc -> Stream.of(ElsewhereSounds.TETHER_DELIVERY_OPEN,
                ElsewhereSounds.TETHER_DELIVERY_CLOSE, ElsewhereSounds.TETHER_DELIVERY_RECEIVE,
                ElsewhereSounds.TETHER_DELIVERY_TAKE, ElsewhereSounds.GLOAM_TETHER_LINK)
            .map(event -> mc.getSoundManager().getSoundEvent(event.location()))
            .allMatch(sound -> sound != null && sound.getWeight() == 3 && sound.getSubtitle() != null)),
            "the pool opening, closing and bringing a package, taking it and linking each have a sound at three pitches, with a subtitle");
        check(context.computeOnClient(mc -> {
            var sound = mc.getSoundManager().getSoundEvent(ElsewhereSounds.TETHER_DELIVERY_WAIT.location());
            return sound != null && sound.getWeight() == 1 && sound.getSubtitle() != null;
        }), "the pool hums while a package waits, with a subtitle");
    }

    /** Three packages in a row: they come out of one pool, each once the one before is taken. */
    private void testRow(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            for (int i = 0; i < 3; i++)
                gullet(s, BASE).inventory.setItem(i, box(new ItemStack(Items.COAL, 1 + 10 * i), PlayerAddress.of(name(s))));
        });
        waitUntil(context, server, s -> TetherDeliveries.get(s).count(player(s)) == 3, 200, "three packages come");
        int pool = server.computeOnServer(s -> shown(s).size() == 1 ? shown(s).getFirst().getId() : -1);
        check(pool >= 0, "out of one pool");
        int held = server.computeOnServer(s -> count(player(s), Items.COAL));
        for (int i = 0; i < 3; i++) {
            int coal = 1 + 10 * i, before = held;
            waitUntil(context, server, s -> shown(s).size() == 1 && shown(s).getFirst().isPickable()
                && shown(s).getFirst().box().getOrDefault(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.EMPTY)
                .nonEmptyItemCopyStream().anyMatch(stack -> stack.getCount() == coal), 100, "number " + (i + 1) + " floats");
            server.runOnServer(s -> {
                check(shown(s).getFirst().getId() == pool, "over the same pool");
                shown(s).getFirst().interact(player(s), InteractionHand.MAIN_HAND, Vec3.ZERO);
                check(count(player(s), Items.COAL) == before + coal, "a right click takes only that one");
            });
            held += coal;
        }
        waitUntil(context, server, s -> shown(s).isEmpty(), 60, "the pool closes after the last");
        server.runOnServer(s -> {
            for (int i = 0; i < 2; i++)
                gullet(s, BASE).inventory.setItem(i, box(new ItemStack(Items.COAL, 5), PlayerAddress.of(name(s))));
        });
        int all = held + 10;
        waitUntil(context, server, s -> count(player(s), Items.COAL) == all && shown(s).isEmpty(),
            ElsewhereConfig.TETHER_WAIT_TICKS + 200, "left alone, all go into the inventory, one after the other");
    }

    /** Gullets with {@code @*} and the player's name take what can't reach the player, and nothing else. */
    private void testPostbox(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            place(s, OWN);
            gullet(s, OWN).frequency().setFrequency(true, new ItemStack(Items.ENDER_PEARL));
            gullet(s, OWN).setMode(GulletDirection.RECEIVE, GulletSplit.ROUND_ROBIN);
            gullet(s, OWN).setAddress("@Else");
            gullet(s, OTHER).frequency().setFrequency(false, ItemStack.EMPTY);
            gullet(s, OTHER).setMode(GulletDirection.RECEIVE, GulletSplit.ROUND_ROBIN);
            gullet(s, OTHER).setAddress("*");
            for (int i = 0; i < WAITING_FOR_PLAYERS; i++)
                gullet(s, BASE).inventory.insertExist(box(new ItemStack(Items.COAL), "@Nobody"));
            packager(s).heldBox = box(new ItemStack(Items.DIAMOND, 7), PlayerAddress.of(name(s)));
        });
        context.waitTicks(60);
        server.runOnServer(s -> check(gullet(s, BASE).inventory.count(true) == WAITING_FOR_PLAYERS
            && gullet(s, OTHER).inventory.count(false) == 0 && !packager(s).heldBox.isEmpty(),
            "without a postbox 8 packages wait, and the packager with them: a Gullet with * is none"));

        // Act
        server.runOnServer(s -> gullet(s, OTHER).setAddress("@*"));

        // Assert
        waitUntil(context, server, s -> gullet(s, OTHER).inventory.count(false) == WAITING_FOR_PLAYERS, 200,
            "a Gullet with @* takes them");
        waitUntil(context, server, s -> packager(s).heldBox.isEmpty() && shown(s).size() == 1
            && shown(s).getFirst().isPickable(), 200, "and the player gets theirs out of the packager");
        server.runOnServer(s -> {
            shown(s).getFirst().interact(player(s), InteractionHand.MAIN_HAND, Vec3.ZERO);
            check(count(player(s), Items.DIAMOND) >= 7, "directly, not through the postbox");
            check(gullet(s, OWN).inventory.count(false) == 0, "a postbox for someone else took none");
        });

        // Act
        server.runOnServer(s -> {
            gullet(s, OTHER).inventory.clearContent();
            gullet(s, OWN).setAddress("@" + name(s).toUpperCase(Locale.ROOT));
            player(s).getInventory().clearContent();
            for (int i = 0; i < 3; i++)
                gullet(s, BASE).inventory.insertExist(box(new ItemStack(Items.COAL), PlayerAddress.of(name(s))));
        });

        // Assert
        waitUntil(context, server, s -> gullet(s, OWN).inventory.count(false) == 3, 200,
            "without a Tether a player's packages go to the postbox with their name");
        server.runOnServer(s -> check(gullet(s, OTHER).inventory.count(false) == 0, "and none to the shared one"));

        // Act
        server.runOnServer(s -> {
            gullet(s, OWN).inventory.clearContent();
            ItemStack tether = new ItemStack(ElsewhereItems.GLOAM_TETHER);
            GloamTetherItem.link(tether, gullet(s, BASE).channel());
            player(s).getInventory().setItem(20, tether);
            player(s).setGameMode(GameType.SPECTATOR);
            gullet(s, BASE).inventory.insertExist(box(new ItemStack(Items.COAL), PlayerAddress.of(name(s))));
        });

        // Assert
        waitUntil(context, server, s -> gullet(s, OWN).inventory.count(false) == 1, 100, "a spectator's goes there too");

        // Act
        server.runOnServer(s -> {
            player(s).setGameMode(GameType.CREATIVE);
            player(s).getAbilities().flying = true;
            player(s).onUpdateAbilities();
            look(player(s), new Vec3(0.5, Y1 + 12, 5.5), new Vec3(0.5, Y1, 3));
            for (int i = 0; i < WAITING_FOR_PLAYERS; i++)
                gullet(s, BASE).inventory.insertExist(box(new ItemStack(Items.COAL), PlayerAddress.of(name(s))));
        });

        // Assert
        waitUntil(context, server, s -> gullet(s, OWN).inventory.count(false) == 2, 100,
            "without a floor near the player the one too many goes there");
        context.waitTicks(60);
        server.runOnServer(s -> check(gullet(s, OWN).inventory.count(false) == 2
            && gullet(s, BASE).inventory.count(true) == WAITING_FOR_PLAYERS - 1, "and the others wait for the player"));

        // Act
        server.runOnServer(s -> {
            gullet(s, BASE).inventory.clearContent();
            player(s).getAbilities().flying = false;
            player(s).onUpdateAbilities();
            look(player(s), new Vec3(0.5, Y1, 5.5), new Vec3(0.5, Y1 + 0.6, 3));
            for (int i = 0; i < ElsewhereConfig.TETHER_MAX_PACKAGES; i++)
                check(TetherDeliveries.deliver(s, name(s), gullet(s, BASE).channel(), box(new ItemStack(Items.COAL),
                    PlayerAddress.of(name(s)))), "package " + (i + 1) + " comes to the player");
            gullet(s, BASE).inventory.insertExist(box(new ItemStack(Items.COAL), PlayerAddress.of(name(s))));
        });

        // Assert
        waitUntil(context, server, s -> gullet(s, OWN).inventory.count(false) == 3, 100,
            "with 8 at the player the next goes to the postbox");
        waitUntil(context, server, s -> {
            shown(s).stream().filter(TetherDelivery::isPickable)
                .forEach(pool -> pool.interact(player(s), InteractionHand.MAIN_HAND, Vec3.ZERO));
            return TetherDeliveries.get(s).count(player(s)) == 0 && shown(s).isEmpty();
        }, 1200, "the player takes all 8");
        server.runOnServer(s -> {
            gullet(s, OWN).inventory.clearContent();
            player(s).getInventory().clearContent();
            s.overworld().destroyBlock(OWN, false);
        });
    }

    /** Two Gullets with different links at one packager: the one that can do more with a package takes it. */
    private void testSharedPackager(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            place(s, NEAR);
            gullet(s, NEAR).frequency().setFrequency(true, new ItemStack(Items.CLOCK));
            gullet(s, NEAR).setMode(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            ItemStack tether = new ItemStack(ElsewhereItems.GLOAM_TETHER);
            GloamTetherItem.link(tether, gullet(s, NEAR).channel());
            player(s).getInventory().setItem(20, tether);
        });
        context.waitTicks(40);

        // Act & Assert
        server.runOnServer(s -> {
            player(s).setGameMode(GameType.SPECTATOR);
            packager(s).heldBox = box(new ItemStack(Items.COAL), PlayerAddress.of(name(s)));
        });
        waitUntil(context, server, s -> gullet(s, OTHER).inventory.count(false) == 1, 100,
            "a spectator's package goes to the postbox, though the other Gullet is on their link");
        server.runOnServer(s -> {
            gullet(s, OTHER).inventory.clearContent();
            player(s).setGameMode(GameType.CREATIVE);
        });
        for (int i = 1; i <= 3; i++) {
            int packed = i;
            server.runOnServer(s -> packager(s).heldBox = box(new ItemStack(Items.COAL), "@Nobody"));
            waitUntil(context, server, s -> gullet(s, OTHER).inventory.count(false) == packed, 100,
                "the Gullet with a postbox on its link takes number " + i);
        }
        server.runOnServer(s -> packager(s).heldBox = box(new ItemStack(Items.DIAMOND, 5), PlayerAddress.of(name(s))));
        waitUntil(context, server, s -> shown(s).size() == 1 && shown(s).getFirst().isPickable(), 200,
            "the Gullet on the player's link brings them theirs, past the postbox on the other link");
        server.runOnServer(s -> {
            shown(s).getFirst().interact(player(s), InteractionHand.MAIN_HAND, Vec3.ZERO);
            check(count(player(s), Items.DIAMOND) == 5, "all of it");
            gullet(s, OTHER).setAddress("");
            s.overworld().destroyBlock(NEAR, false);
            packager(s).heldBox = box(new ItemStack(Items.COAL), PlayerAddress.of(name(s)));
        });
        waitUntil(context, server, s -> packager(s).heldBox.isEmpty() && gullet(s, BASE).inventory.count(true) == 1, 100,
            "when none can bring it, one still takes it out of the packager");
        server.runOnServer(s -> {
            for (BlockPos pos : List.of(BASE, OTHER))
                gullet(s, pos).inventory.clearContent();
            ItemStack tether = new ItemStack(ElsewhereItems.GLOAM_TETHER);
            GloamTetherItem.link(tether, gullet(s, BASE).channel());
            player(s).getInventory().setItem(20, tether);
        });
        waitUntil(context, server, s -> shown(s).isEmpty(), 100, "the pool closes");
    }

    private static void place(MinecraftServer s, BlockPos front) {
        s.overworld().setBlockAndUpdate(front, ElsewhereBlocks.GLOAM_GULLET.defaultBlockState()
            .setValue(GloamGulletBlock.FACING, Direction.SOUTH));
        gullet(s, front).activate();
    }

    private void testTicker(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            check(GulletReach.forTicker(player(s), TICKER) == GulletReach.Problem.NONE, "a Gullet can bring orders: "
                + GulletReach.forTicker(player(s), TICKER));
            s.overworld().setBlockAndUpdate(BASE.south(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            look(player(s), new Vec3(4.5, Y1, 6.5), Vec3.atCenterOf(TICKER));
            StockTickerInteractionHandler.interactWithLogisticsManagerAt(player(s), s.overworld(), TICKER);
        });
        context.waitTicks(20);
        context.runOnClient(mc -> ticker(mc).addressBox.setFocused(true));
        context.waitTicks(3);
        context.runOnClient(mc -> ticker(mc).charTyped(new CharacterEvent('@')));
        context.waitTicks(3);
        context.takeScreenshot("gloam_tether_players");
        context.runOnClient(mc -> ticker(mc).keyPressed(new KeyEvent(InputConstants.KEY_TAB, 0, 0)));
        context.waitTicks(3);
        String self = server.computeOnServer(s -> PlayerAddress.of(name(s)));
        check(context.computeOnClient(mc -> ticker(mc).addressBox.getValue().equals(self)),
            "after an @ the address field of the stock ticker suggests the player");
        context.runOnClient(mc -> ticker(mc).addressBox.setFocused(false));
        waitUntilClient(context, mc -> DeliverToMe.lastText().equals(DeliverToMe.text(GulletReach.Problem.POWERED)
            .getString()), 60, "and says that redstone closes the Gullet");
        context.takeScreenshot("gloam_tether_ticker_closed");
        server.runOnServer(s -> s.overworld().removeBlock(BASE.south(), false));
        waitUntilClient(context, mc -> DeliverToMe.lastText().isEmpty(), 80, "and nothing once a Gullet can bring the order");
        context.takeScreenshot("gloam_tether_ticker");
        context.runOnClient(mc -> mc.gui.setScreen(null));
    }

    private void testOrderFromNether(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            player(s).getInventory().clearContent();
            gullet(s, BASE).inventory.setItem(0, box(new ItemStack(Items.DIAMOND), PlayerAddress.of(name(s))));
        });
        server.runCommand("execute in minecraft:the_nether run tp @a " + NETHER_SPOT.x + " " + NETHER_SPOT.y + " "
            + NETHER_SPOT.z + " 0 25");
        waitUntil(context, server, s -> player(s).level().dimension() == Level.NETHER
            && !s.overworld().isLoaded(BASE), 800, "nobody is near the base and it unloads");
        server.runOnServer(s -> {
            ItemStack tether = new ItemStack(ElsewhereItems.GLOAM_TETHER);
            GloamTetherItem.link(tether, base(s).channel());
            player(s).setItemInHand(InteractionHand.MAIN_HAND, tether);
            tether.use(player(s).level(), player(s), InteractionHand.MAIN_HAND);
        });
        waitUntilClient(context, mc -> screen(mc) != null
            && DeliverToMe.key(GulletReach.Problem.NOT_LOADED).equals(screen(mc).status()), 60,
            "the order screen says that the base isn't loaded");
        context.waitTicks(100);
        context.takeScreenshot("gloam_tether_not_loaded");
        server.runOnServer(s -> {
            check(!s.overworld().isLoaded(BASE), "neither the open screen nor a waiting package loads it");
            check(TetherDeliveries.get(s).count(player(s)) == 0, "the package waits there");
            check(GulletReach.of(s, base(s)) == GulletReach.Problem.NOT_LOADED, "the stock ticker would say the same");
        });
        server.runCommand("execute in minecraft:overworld run forceload add -16 -16 15 15");
        waitUntil(context, server, s -> shown(s).size() == 1 && shown(s).getFirst().isPickable(), 400,
            "once it is loaded again, the Gullet brings it to the Nether");
        server.runOnServer(s -> shown(s).getFirst().interact(player(s), InteractionHand.MAIN_HAND, Vec3.ZERO));
        waitUntilClient(context, mc -> screen(mc) != null
            && screen(mc).shown().stream().anyMatch(entry -> entry.stack().is(Items.EMERALD) && !entry.greyed()), 200,
            "and the order screen shows the Overworld stock");
        context.runOnClient(mc -> screen(mc).changeOrder(new ItemStack(Items.EMERALD), 3));
        context.waitTicks(5);
        context.takeScreenshot("gloam_tether_order");
        check(context.computeOnClient(mc -> screen(mc).send()), "the order goes out");
        waitUntilClient(context, mc -> "create_elsewhere.tether.result.ordered".equals(screen(mc).status()), 60,
            "and the screen says so");
        context.runOnClient(mc -> mc.gui.setScreen(null));
        waitUntil(context, server, s -> shown(s).size() == 1, 400, "and comes to the Nether");
        waitUntil(context, server, s -> count(player(s), Items.EMERALD) == 3, ElsewhereConfig.TETHER_WAIT_TICKS + 40,
            "left alone, it goes into the inventory");
        server.runCommand("execute in minecraft:overworld run forceload remove all");
    }

    private static PackagerBlockEntity packager(MinecraftServer s) {
        return (PackagerBlockEntity) s.overworld().getBlockEntity(PACKAGER);
    }

    private static GulletDirectory.Entry base(MinecraftServer s) {
        return GulletDirectory.get(s).get(GlobalPos.of(Level.OVERWORLD, BASE));
    }

    private void testOutlasting(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            player(s).getInventory().clearContent();
            ItemStack tether = new ItemStack(ElsewhereItems.GLOAM_TETHER);
            player(s).getInventory().setItem(20, tether);
            s.overworld().getChunk(BASE);
            GloamGulletBlockEntity gullet = gullet(s, BASE);
            GloamTetherItem.link(tether, gullet.channel());
            check(TetherDeliveries.deliver(s, name(s), gullet.channel(), box(new ItemStack(Items.DIAMOND, 3),
                PlayerAddress.of(name(s)))), "a package comes");
        });
        context.waitTicks(20);
        server.runCommand("kill @a");
        waitUntil(context, server, s -> player(s).isAlive() && player(s).level().dimension() == Level.OVERWORLD
            && shown(s).size() == 1, 200, "after a death it floats at the player again");
        server.runCommand("execute in minecraft:the_nether run tp @a " + NETHER_SPOT.x + " " + NETHER_SPOT.y + " "
            + NETHER_SPOT.z);
        waitUntil(context, server, s -> player(s).level().dimension() == Level.NETHER && shown(s).size() == 1, 100,
            "and in another dimension");
        server.runOnServer(s -> check(count(player(s), Items.DIAMOND) == 0, "not taken yet"));
    }

    private static StockKeeperRequestScreen ticker(Minecraft mc) {
        return (StockKeeperRequestScreen) mc.gui.screen();
    }

    private static TetherScreen screen(Minecraft mc) {
        return mc.gui.screen() instanceof TetherScreen screen ? screen : null;
    }

    private static void click(ServerPlayer player, BlockPos pos) {
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    /** The packages that float at the player. */
    private static List<TetherDelivery> shown(MinecraftServer s) {
        ServerPlayer player = player(s);
        return player == null ? List.of() : player.level().getEntitiesOfClass(TetherDelivery.class,
            new AABB(player.blockPosition()).inflate(5));
    }

    private static ItemStack box(ItemStack stack, String address) {
        ItemStack box = PackageItem.containing(List.of(stack));
        PackageItem.addAddress(box, address);
        return box;
    }

    /** How many of {@code item} the player has, loose or in packages. */
    private static int count(Player player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory())
            if (stack.is(item))
                count += stack.getCount();
            else if (PackageItem.isPackage(stack))
                count += stack.getOrDefault(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.EMPTY)
                    .nonEmptyItemCopyStream().filter(inside -> inside.is(item)).mapToInt(ItemStack::getCount).sum();
        return count;
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private static GloamGulletBlockEntity gullet(MinecraftServer s, BlockPos pos) {
        return (GloamGulletBlockEntity) s.overworld().getBlockEntity(pos);
    }

    private static ServerPlayer player(MinecraftServer s) {
        List<ServerPlayer> players = s.getPlayerList().getPlayers();
        return players.isEmpty() ? null : players.getFirst();
    }

    private static String name(MinecraftServer s) {
        return player(s).getGameProfile().name();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 d = target.subtract(feet.add(0, player.getEyeHeight(), 0));
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(),
            (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG),
            (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG), true);
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }

    private void waitUntil(ClientGameTestContext context, TestServerContext server,
        Function<MinecraftServer, Boolean> condition, int maxTicks, String what) {
        waitFor(context, () -> server.computeOnServer(condition::apply), maxTicks, what);
    }

    private void waitUntilClient(ClientGameTestContext context, Function<Minecraft, Boolean> condition, int maxTicks,
        String what) {
        waitFor(context, () -> context.computeOnClient(condition::apply), maxTicks, what);
    }

    private void waitFor(ClientGameTestContext context, BooleanSupplier condition, int maxTicks,
        String what) {
        for (int waited = 0; waited <= maxTicks; waited += 2) {
            if (condition.getAsBoolean()) {
                check(true, what + " (" + waited + " ticks)");
                return;
            }
            context.waitTicks(2);
        }
        check(false, what + " (not within " + maxTicks + " ticks)");
    }
}
