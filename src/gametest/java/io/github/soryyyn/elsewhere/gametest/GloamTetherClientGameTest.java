package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.client.content.logistics.stockTicker.StockKeeperRequestScreen;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerInteractionHandler;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.tether.PlayerAddress;
import io.github.soryyyn.elsewhere.tether.GloamTetherItem;
import io.github.soryyyn.elsewhere.tether.TetherDeliveries;
import io.github.soryyyn.elsewhere.tether.TetherDelivery;
import io.github.soryyyn.elsewhere.client.tether.TetherScreen;
import io.github.soryyyn.elsewhere.client.ticker.DeliverToMe;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlock;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity.Status;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.gullet.GulletDirectory;
import io.github.soryyyn.elsewhere.gullet.GulletInventory;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import io.github.soryyyn.elsewhere.ticker.GulletReach;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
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
 * The Gloam Tether: what a Gullet brings to a player and what it keeps, an order from the Nether to a base nobody is near,
 * and a floating package that outlasts death, a trip and a restart.
 */
public class GloamTetherClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200, Y1 = Y + 1;
    /** The fronts, facing south. */
    private static final BlockPos BASE = new BlockPos(0, Y1, 0), OTHER = new BlockPos(-6, Y1, 0);
    private static final BlockPos PACKAGER = new BlockPos(2, Y1, -1), CHEST = PACKAGER.east(), LINK = PACKAGER.above(),
        TICKER = new BlockPos(6, Y1, 3);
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
            testTuning(context, server);
            testWaiting(context, server);
            testTaking(context, server);
            testRow(context, server);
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
                gullet(s, pos).gloam().fill(ElsewhereConfig.GULLET_TANK_MB);
            gullet(s, OTHER).frequency().setFrequency(true, new ItemStack(Items.ENDER_PEARL));
            gullet(s, OTHER).mode().set(GulletDirection.RECEIVE, GulletSplit.ROUND_ROBIN);
        });
    }

    private void testTuning(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            ServerPlayer player = player(s);
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ElsewhereItems.GLOAM_TETHER));
            useOn(player, BASE.north());
            check(GloamTetherItem.channel(player.getMainHandItem()).isEmpty(), "a Gullet without a frequency gives none");
            gullet(s, BASE).frequency().setFrequency(true, new ItemStack(Items.ENDER_PEARL));
            gullet(s, BASE).mode().set(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
            useOn(player, BASE.north(2).west());
            check(GloamTetherItem.channel(player.getMainHandItem()).equals(gullet(s, BASE).channel()),
                "used on any of its blocks it takes over the frequency");
            player.setShiftKeyDown(true);
            player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
            check(GloamTetherItem.channel(player.getMainHandItem()).isEmpty(), "sneaking clears it");
            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        });
        context.waitTicks(10);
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
            gullet.takeOut(player(s));
            check(count(player(s), Items.COAL) == 8 && gullet.inventory.count(true) == 0,
                "an empty hand takes those that can't leave: " + count(player(s), Items.COAL));
            player(s).getInventory().clearContent();
            GulletDirectory directory = GulletDirectory.get(s);
            GlobalPos gone = GlobalPos.of(Level.OVERWORLD, BASE.above(3));
            directory.update(new GulletDirectory.Entry(gone, gullet.channel(), Status.IDLE, GulletDirection.SEND, false, 1000, 1,
                List.of(), List.of(), List.of(name(s))));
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
            useOn(player(s), BASE);
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player(s).getInventory().setItem(20, tether);
            player(s).setGameMode(GameType.SPECTATOR);
        });
        context.waitTicks(60);
        server.runOnServer(s -> {
            check(TetherDeliveries.get(s).count(player(s)) == 0, "a spectator gets nothing");
            gullet(s, OTHER).frequency().setFrequency(false, new ItemStack(Items.CLOCK));
            gullet(s, OTHER).mode().set(GulletDirection.SEND, GulletSplit.ROUND_ROBIN);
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
            check(gullet(s, OTHER).inventory.count(true) == 1, "a Gullet on another frequency keeps its package");
            gullet(s, OTHER).inventory.clearContent();
            shown(s).getFirst().interact(player(s), InteractionHand.MAIN_HAND, Vec3.ZERO);
            check(count(player(s), Items.DIAMOND) == 1 && TetherDeliveries.get(s).count(player(s)) == 0,
                "a right click takes it");
            check(count(player(s), Items.GOLD_INGOT) == 0, "what wasn't for the player never came");
            gullet(s, BASE).inventory.clearContent();
        });
        waitUntil(context, server, s -> shown(s).isEmpty(), 100, "then the gullet closes");
    }

    /** Three packages in a row: they come out of one gullet, each once the one before is taken. */
    private void testRow(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            for (int i = 0; i < 3; i++)
                gullet(s, BASE).inventory.setItem(i, box(new ItemStack(Items.COAL, 1 + 10 * i), PlayerAddress.of(name(s))));
        });
        waitUntil(context, server, s -> TetherDeliveries.get(s).count(player(s)) == 3, 200, "three packages come");
        int gullet = server.computeOnServer(s -> shown(s).size() == 1 ? shown(s).getFirst().getId() : -1);
        check(gullet >= 0, "out of one gullet");
        int held = server.computeOnServer(s -> count(player(s), Items.COAL));
        for (int i = 0; i < 3; i++) {
            int coal = 1 + 10 * i, before = held;
            waitUntil(context, server, s -> shown(s).size() == 1 && shown(s).getFirst().isPickable()
                && shown(s).getFirst().box().getOrDefault(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.EMPTY)
                .nonEmptyItemCopyStream().anyMatch(stack -> stack.getCount() == coal), 100, "number " + (i + 1) + " floats");
            server.runOnServer(s -> {
                check(shown(s).getFirst().getId() == gullet, "over the same gullet");
                shown(s).getFirst().interact(player(s), InteractionHand.MAIN_HAND, Vec3.ZERO);
                check(count(player(s), Items.COAL) == before + coal, "a right click takes only that one");
            });
            held += coal;
        }
        waitUntil(context, server, s -> shown(s).isEmpty(), 60, "the gullet closes after the last");
        server.runOnServer(s -> {
            for (int i = 0; i < 2; i++)
                gullet(s, BASE).inventory.setItem(i, box(new ItemStack(Items.COAL, 5), PlayerAddress.of(name(s))));
        });
        int all = held + 10;
        waitUntil(context, server, s -> count(player(s), Items.COAL) == all && shown(s).isEmpty(),
            ElsewhereConfig.TETHER_WAIT_TICKS + 200, "left alone, all go into the inventory, one after the other");
    }

    private void testTicker(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            check(GulletReach.forTicker(player(s), TICKER) == GulletReach.Problem.NONE, "a Gullet can bring orders: "
                + GulletReach.forTicker(player(s), TICKER));
            gullet(s, BASE).gloam().setFluid(FluidStack.EMPTY);
            look(player(s), new Vec3(4.5, Y1, 6.5), Vec3.atCenterOf(TICKER));
            StockTickerInteractionHandler.interactWithLogisticsManagerAt(player(s), s.overworld(), TICKER);
        });
        context.waitTicks(20);
        boolean pressed = context.computeOnClient(mc -> {
            if (mc.gui.screen() instanceof StockKeeperRequestScreen screen)
                for (var widget : Screens.getWidgets(screen))
                    if (widget instanceof Button button && "@".equals(button.getMessage().getString())) {
                        button.onPress(new KeyEvent(257, 0, 0));
                        return true;
                    }
            return false;
        });
        check(pressed, "the stock ticker has the @ button");
        waitUntilClient(context, mc -> DeliverToMe.lastText().equals(DeliverToMe.text(GulletReach.Problem.NO_GLOAM)
            .getString()), 60, "which says that the Gullet is out of Gloam");
        server.runOnServer(s -> gullet(s, BASE).gloam().fill(ElsewhereConfig.GULLET_TANK_MB));
        waitUntilClient(context, mc -> DeliverToMe.lastText().equals(DeliverToMe.text(GulletReach.Problem.NONE)
            .getString()), 80, "and that it can bring it once it isn't");
        context.takeScreenshot("gloam_tether_ticker");
        context.runOnClient(mc -> mc.gui.setScreen(null));
    }

    private void testOrderFromNether(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("execute in minecraft:the_nether run tp @a " + NETHER_SPOT.x + " " + NETHER_SPOT.y + " "
            + NETHER_SPOT.z + " 0 25");
        waitUntil(context, server, s -> player(s).level().dimension() == Level.NETHER
            && !s.overworld().isLoaded(BASE), 800, "nobody is near the base and it unloads");
        server.runOnServer(s -> {
            ServerPlayer player = player(s);
            ItemStack tether = player.getInventory().getItem(20);
            player.getInventory().setItem(20, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.MAIN_HAND, tether);
            tether.use(player.level(), player, InteractionHand.MAIN_HAND);
        });
        waitUntilClient(context, mc -> screen(mc) != null
            && screen(mc).shown().stream().anyMatch(entry -> entry.stack().is(Items.EMERALD) && !entry.greyed()), 200,
            "the order screen shows the Overworld stock in the Nether");
        context.runOnClient(mc -> screen(mc).changeOrder(new ItemStack(Items.EMERALD), 3));
        context.waitTicks(5);
        context.takeScreenshot("gloam_tether_order");
        context.runOnClient(mc -> screen(mc).showTab(TetherScreen.GULLETS));
        context.waitTicks(5);
        context.takeScreenshot("gloam_tether_gullets");
        check(context.computeOnClient(mc -> {
            screen(mc).showTab(TetherScreen.ORDER);
            return screen(mc).send();
        }), "the order goes out");
        context.runOnClient(mc -> mc.gui.setScreen(null));
        waitUntil(context, server, s -> shown(s).size() == 1, 400, "and comes to the Nether");
        waitUntil(context, server, s -> count(player(s), Items.EMERALD) == 3, ElsewhereConfig.TETHER_WAIT_TICKS + 40,
            "left alone, it goes into the inventory");
    }

    private void testOutlasting(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> {
            player(s).getInventory().clearContent();
            ItemStack tether = new ItemStack(ElsewhereItems.GLOAM_TETHER);
            player(s).getInventory().setItem(20, tether);
            s.overworld().getChunk(BASE);
            GloamGulletBlockEntity gullet = gullet(s, BASE);
            tether.set(ElsewhereDataComponents.GULLET_CHANNEL, gullet.channel());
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

    private static TetherScreen screen(Minecraft mc) {
        return mc.gui.screen() instanceof TetherScreen screen ? screen : null;
    }

    private static void useOn(ServerPlayer player, BlockPos pos) {
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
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
