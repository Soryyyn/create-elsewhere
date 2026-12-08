package io.github.soryyyn.sticky.gametest;

import com.zurrtum.create.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import io.github.soryyyn.sticky.client.link.HiveLinkScreen;
import io.github.soryyyn.sticky.link.LinkedHive;
import io.github.soryyyn.sticky.link.HiveLinkItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.content.logistics.stockTicker.StockKeeperRequestScreen;
import com.zurrtum.create.content.logistics.BigItemStack;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.LogisticsManager;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerInteractionHandler;
import com.zurrtum.create.infrastructure.component.PackageOrderWithCrafts;
import io.github.soryyyn.sticky.client.ticker.DeliverToMe;
import java.util.UUID;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.content.logistics.box.PackageItem;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.Bees;
import io.github.soryyyn.sticky.bee.CagedBeeItem;
import io.github.soryyyn.sticky.flight.BeeFlights;
import io.github.soryyyn.sticky.flight.CourierBee;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.honey.StickyFluids;
import io.github.soryyyn.sticky.hive.HoneyTank;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Apiary end to end: hive blocks join into one hive, bees go in and out in bottles, fungus and chorus
 * fruit change bees, honey goes in, and bees fly packages to another hive (splitting a big one), to the player, and
 * into the Nether (to a hive whose chunk isn't loaded). Screenshots of the hive, bees and a delivery.
 */
public class HiveClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos MAIN = new BlockPos(0, Y1, 0);
    private static final BlockPos STORAGE = new BlockPos(20, Y1, 0);
    private static final BlockPos NETHER = new BlockPos(4000, 100, 4000);
    private static final BlockPos CHEST = new BlockPos(2, Y1, 10);
    private static final BlockPos PACKAGER = CHEST.east();
    private static final BlockPos SHOP_HIVE = PACKAGER.east();
    private static final BlockPos TICKER = new BlockPos(6, Y1, 10);

    private final List<String> failures = new ArrayList<>();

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
            for (String command : scene())
                server.runCommand(command);
            context.waitTicks(20);

            // a 2x2x2 hive and a single one join up as two hives
            server.runOnServer(s -> {
                ApiaryBlockEntity main = hive(s, MAIN);
                check(main != null && main.isController(), "main hive controller at its corner");
                check(main != null && main.getWidth() == 2 && main.getHeight() == 2,
                    "main hive is 2x2x2: " + (main == null ? "none" : main.getWidth() + "x" + main.getHeight()));
                check(main != null && main.beeCapacity() == 24, "8 blocks house 24 bees: "
                    + (main == null ? 0 : main.beeCapacity()));
                check(main != null && main.honey().capacityMillibuckets() == 16000, "8 blocks hold 16000 mB honey: "
                    + (main == null ? 0 : main.honey().capacityMillibuckets()));
                ApiaryBlockEntity top = hive(s, MAIN.offset(1, 1, 1));
                check(top != null && top.getControllerBE() == main, "top corner belongs to the main hive");
                ApiaryBlockEntity storage = hive(s, STORAGE);
                check(storage != null && storage.isController() && storage.getWidth() == 1, "storage hive alone");
            });

            // bees: in from a cage, out into a cage; fungus and chorus fruit change them (in survival, where
            // cages are used up and given back)
            server.runOnServer(s -> {
                player(s).setGameMode(GameType.SURVIVAL);
                InteractionResult in = use(s, MAIN, CagedBeeItem.of(BeeVariant.COMMON), Direction.UP);
                check(in.consumesAction() && hive(s, MAIN).bees(null) == 1, "caged bee moves in: " + in);
                check(player(s).getMainHandItem().is(StickyItems.BEE_CAGE), "cage comes back: "
                    + player(s).getMainHandItem());
                use(s, MAIN.offset(1, 1, 0), new ItemStack(StickyItems.BEE_CAGE), Direction.EAST);
                check(hive(s, MAIN).bees(null) == 0 && player(s).getMainHandItem().is(StickyItems.CAGED_BEE),
                    "a bee cage takes the bee out: " + player(s).getMainHandItem());
                use(s, MAIN.offset(1, 1, 0), new ItemStack(Items.GLASS_BOTTLE), Direction.EAST);
                check(player(s).getMainHandItem().is(Items.GLASS_BOTTLE), "a glass bottle doesn't take a bee: "
                    + player(s).getMainHandItem());

                ServerLevel level = s.overworld();
                Bee nether = spawnBee(level, new Vec3(6, Y + 2, 6));
                Bee end = spawnBee(level, new Vec3(7, Y + 2, 6));
                Bee plain = spawnBee(level, new Vec3(8, Y + 2, 6));
                Bee warped = spawnBee(level, new Vec3(9, Y + 2, 6));
                feed(s, nether, new ItemStack(Items.CRIMSON_FUNGUS));
                feed(s, end, new ItemStack(Items.CHORUS_FRUIT));
                feed(s, warped, new ItemStack(Items.WARPED_FUNGUS));
                check(Bees.variant(nether) == BeeVariant.CRIMSON, "crimson fungus makes a crimson bee");
                check(Bees.variant(warped) == BeeVariant.WARPED && BeeVariant.WARPED.kind() == BeeVariant.Kind.NETHER,
                    "warped fungus makes a warped bee, a Nether bee too");
                check(Bees.variant(end) == BeeVariant.END, "chorus fruit makes an End bee");
                check(Bees.variant(plain) == BeeVariant.COMMON, "unfed bee stays common");
                feed(s, plain, new ItemStack(Items.GLASS_BOTTLE));
                check(!plain.isRemoved(), "a glass bottle doesn't catch a bee");
                feed(s, nether, new ItemStack(StickyItems.BEE_CAGE));
                check(nether.isRemoved() && CagedBeeItem.variant(player(s).getMainHandItem()) == BeeVariant.CRIMSON,
                    "caging a Nether bee keeps it one: " + player(s).getMainHandItem());

                // honey from a bottle
                use(s, MAIN, new ItemStack(Items.HONEY_BOTTLE), Direction.UP);
                check(hive(s, MAIN).honey().millibuckets() == 250, "honey bottle: " + hive(s, MAIN).honey().millibuckets());
                check(player(s).getMainHandItem().is(Items.GLASS_BOTTLE), "honey bottle comes back empty");
                player(s).setGameMode(GameType.CREATIVE);
            });
            context.waitTicks(10);
            shot(context, server, "hive", new Vec3(5.5, Y + 3, 9), new Vec3(4, Y + 2, 3));

            // hive to hive, with a package too big for one bee
            server.runOnServer(s -> {
                ApiaryBlockEntity main = hive(s, MAIN);
                main.addBee(BeeVariant.COMMON);
                main.addBee(BeeVariant.COMMON);
                main.honey().fill(4000);
                main.addressFilter = "Main";
                main.filterChanged();
                ApiaryBlockEntity storage = hive(s, STORAGE);
                storage.addressFilter = "Storage";
                storage.filterChanged();
                check(HiveDirectory.get(s).find("Storage", main.globalPos()).isPresent(), "directory finds Storage");
                List<ItemStack> stacks = new ArrayList<>();
                for (int i = 0; i < 4; i++)
                    stacks.add(new ItemStack(Items.COBBLESTONE, 64));
                main.receive(box(stacks, "Storage"), true);
            });
            server.runOnServer(s -> look(player(s), new Vec3(-7, Y + 4, 14), new Vec3(1, Y + 7, 1)));
            waitUntil(context, server, s -> BeeFlights.get(s).size() == 2, 40, "two bees leave with the split package");
            context.waitTicks(10);
            server.runOnServer(s -> {
                List<CourierBee> bees = s.overworld().getEntitiesOfClass(CourierBee.class, new AABB(MAIN).inflate(20));
                check(bees.size() == 2, "two courier bees taking off: " + bees.size());
                check(bees.stream().allMatch(bee -> PackageItem.isPackage(bee.cargo())), "both carry a package");
                // each bee: 25 mB for under 200 blocks, 25 mB for each of its 2 stacks
                check(hive(s, MAIN).honey().millibuckets() == 4250 - 150, "honey paid: " + hive(s, MAIN).honey().millibuckets());
            });
            context.takeScreenshot("takeoff");
            server.runOnServer(s -> look(player(s), new Vec3(17.2, Y + 3.5, 4.2), new Vec3(20.5, Y + 5, 0.5)));
            context.waitTicks(16);
            context.takeScreenshot("carry");
            waitUntil(context, server, s -> packages(hive(s, STORAGE)) == 2, 160, "both halves arrive at Storage");
            server.runOnServer(s -> {
                ApiaryBlockEntity storage = hive(s, STORAGE);
                int stacks = 0;
                for (int slot = 0; slot < storage.inventory.getContainerSize(); slot++) {
                    ItemStack box = storage.inventory.getItem(slot);
                    if (PackageItem.isPackage(box))
                        stacks += contents(box).size();
                }
                check(stacks == 4, "all 4 stacks arrived: " + stacks);
                check(packages(hive(s, MAIN)) == 0, "main hive sent everything");
            });
            waitUntil(context, server, s -> hive(s, MAIN).bees(null) == 2, 160, "both bees fly home");
            server.runOnServer(s -> check(hive(s, MAIN).readyBees(null) == 0 && hive(s, MAIN).restingBees() == 2,
                "bees home rest before flying again: ready " + hive(s, MAIN).readyBees(null)));
            waitUntil(context, server, s -> hive(s, MAIN).readyBees(null) == 2, 220, "bees rested");

            // to the player, who stands a bit away
            server.runOnServer(s -> {
                look(player(s), new Vec3(10.5, Y1, 12.5), new Vec3(10.5, Y + 12, 6));
                hive(s, MAIN).receive(box(List.of(new ItemStack(Items.DIAMOND, 3)), "@" + player(s).getGameProfile().name()), true);
            });
            waitUntil(context, server, s -> BeeFlights.get(s).size() == 1, 40, "a bee leaves for the player");
            waitUntil(context, server, s -> !s.overworld().getEntitiesOfClass(CourierBee.class,
                new AABB(new BlockPos(10, Y1, 12)).inflate(6, 16, 6)).isEmpty(), 120, "bee comes down to the player");
            context.waitTicks(10);
            context.takeScreenshot("landing");
            waitUntil(context, server, s -> holds(player(s), Items.DIAMOND), 60, "player gets the package");
            waitUntil(context, server, s -> hive(s, MAIN).bees(null) == 2, 160, "bee flies home from the player");

            // into the Nether: a common bee can't, a Nether bee can, to a hive nobody is near
            server.runOnServer(s -> {
                ServerLevel nether = s.getLevel(Level.NETHER);
                nether.getChunk(NETHER);
                nether.setBlockAndUpdate(NETHER.below(), net.minecraft.world.level.block.Blocks.NETHERRACK.defaultBlockState());
                nether.setBlockAndUpdate(NETHER, io.github.soryyyn.sticky.registry.StickyBlocks.APIARY.defaultBlockState());
                ApiaryBlockEntity far = nether.getBlockEntity(NETHER) instanceof ApiaryBlockEntity h ? h : null;
                check(far != null, "nether hive placed");
                if (far != null) {
                    far.addressFilter = "Fortress";
                    far.filterChanged();
                    HiveDirectory.get(s).update(far);
                }
                hive(s, MAIN).receive(box(List.of(new ItemStack(Items.GOLD_INGOT, 5)), "Fortress"), true);
            });
            context.waitTicks(40);
            server.runOnServer(s -> check(BeeFlights.get(s).size() == 0 && packages(hive(s, MAIN)) == 1,
                "common bees don't fly to the Nether: flights " + BeeFlights.get(s).size()));
            server.runOnServer(s -> hive(s, MAIN).addBee(BeeVariant.WARPED));
            waitUntil(context, server, s -> BeeFlights.get(s).size() == 1, 40, "the Nether bee leaves");
            long[] left = new long[1];
            server.runOnServer(s -> left[0] = BeeFlights.now(s));
            waitUntil(context, server, s -> {
                ServerLevel nether = s.getLevel(Level.NETHER);
                nether.getChunk(NETHER);
                return nether.getBlockEntity(NETHER) instanceof ApiaryBlockEntity h && packages(h) == 1;
            }, 640, "package arrives in the Nether hive");
            server.runOnServer(s -> {
                long took = BeeFlights.now(s) - left[0];
                check(took >= 590 && took <= 620, "Nether trip takes 30 s: " + took + " ticks");
            });

            // the bee looks: plain, Nether and End bees side by side
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                for (Bee bee : level.getEntitiesOfClass(Bee.class, new AABB(new BlockPos(6, Y1, 6)).inflate(8)))
                    if (!(bee instanceof CourierBee))
                        bee.discard();
                BeeVariant[] variants = BeeVariant.values();
                for (int i = 0; i < variants.length; i++) {
                    Bee bee = spawnBee(level, new Vec3(13.5 + i * 1.2, Y1 + 0.2, 6.5));
                    bee.setNoAi(true);
                    bee.setYRot(180);
                    bee.yBodyRot = 180;
                    bee.yHeadRot = 180;
                    Bees.setVariant(bee, variants[i]);
                }
            });
            shot(context, server, "bee_variants", new Vec3(14.7, Y1, 3.2), new Vec3(14.7, Y1 + 0.4, 6.5));

            // ordering to yourself at a stock ticker: the "@" button, the time shown, and the bee bringing it
            UUID network = UUID.randomUUID();
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
                if (level.getBlockEntity(CHEST) instanceof ChestBlockEntity chest)
                    chest.setItem(0, new ItemStack(Items.EMERALD, 32));
                level.setBlockAndUpdate(PACKAGER, block("create:packager").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST));
                level.setBlockAndUpdate(PACKAGER.above(), block("create:stock_link").defaultBlockState()
                    .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
                level.setBlockAndUpdate(TICKER, block("create:stock_ticker").defaultBlockState());
                // the request screen stays open only with a keeper at the ticker: a seated mob or a blaze burner
                level.setBlockAndUpdate(TICKER.east(), block("create:blaze_burner").defaultBlockState()
                    .setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING));
                level.setBlockAndUpdate(SHOP_HIVE, io.github.soryyyn.sticky.registry.StickyBlocks.APIARY.defaultBlockState());
            });
            context.waitTicks(4);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ((PackagerLinkBlockEntity) level.getBlockEntity(PACKAGER.above())).behaviour.freqId = network;
                ((StockTickerBlockEntity) level.getBlockEntity(TICKER)).getBehaviour(LogisticallyLinkedBehaviour.TYPE).freqId = network;
                ApiaryBlockEntity shop = hive(s, SHOP_HIVE);
                shop.honey().fill(1000);
            });
            context.waitTicks(30);
            server.runOnServer(s -> {
                look(player(s), new Vec3(6.5, Y1, 14.5), new Vec3(4.5, Y1, 10.5));
                StockTickerInteractionHandler.interactWithLogisticsManagerAt(player(s), s.overworld(), TICKER);
            });
            context.waitTicks(20);
            boolean[] pressed = {false};
            context.runOnClient(mc -> {
                if (!(mc.gui.screen() instanceof StockKeeperRequestScreen screen))
                    return;
                for (var widget : Screens.getWidgets(screen))
                    if (widget instanceof Button button && "@".equals(button.getMessage().getString())) {
                        button.onPress(new KeyEvent(257, 0, 0));
                        pressed[0] = true;
                    }
            });
            check(pressed[0], "request screen has the @ button");
            context.waitTicks(30);
            String[] shown = {""};
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof StockKeeperRequestScreen screen)
                    shown[0] = screen.addressBox.getValue();
            });
            check(shown[0].equals("@" + context.computeOnClient(mc -> mc.getUser().getName())),
                "@ button addresses the order to me: " + shown[0]);
            context.takeScreenshot("ticker_no_bee");
            server.runOnServer(s -> hive(s, SHOP_HIVE).addBee(BeeVariant.COMMON));
            context.waitTicks(30);
            context.takeScreenshot("ticker");
            String eta = context.computeOnClient(mc -> DeliverToMe.lastText());
            check(eta.contains("arrives"), "screen shows when the bee arrives: " + eta);
            context.runOnClient(mc -> mc.gui.setScreen(null));
            server.runOnServer(s -> LogisticsManager.broadcastPackageRequest(network,
                LogisticallyLinkedBehaviour.RequestType.PLAYER,
                PackageOrderWithCrafts.simple(List.of(new BigItemStack(new ItemStack(Items.EMERALD), 5))), null,
                "@" + player(s).getGameProfile().name()));
            waitUntil(context, server, s -> holds(player(s), Items.EMERALD), 200, "ordered emeralds arrive by bee");

            // the hive has no screen: a name tag names it, a Hive Link links it (and another) and orders from it
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.getInventory().clearContent();
                ItemStack tag = new ItemStack(Items.NAME_TAG);
                tag.set(DataComponents.CUSTOM_NAME, Component.literal("Shop"));
                p.setItemInHand(InteractionHand.MAIN_HAND, tag);
                hive(s, SHOP_HIVE).useItem(p, InteractionHand.MAIN_HAND, tag);
                // a bee of each kind at home, so each of the screen's bee cells has a bee buzzing in it
                for (BeeVariant variant : List.of(BeeVariant.COMMON, BeeVariant.CRIMSON, BeeVariant.END))
                    hive(s, SHOP_HIVE).addBee(variant);
                check("Shop".equals(hive(s, SHOP_HIVE).ownAddress()), "name tag names the hive: "
                    + hive(s, SHOP_HIVE).ownAddress());
                ItemStack link = new ItemStack(StickyItems.HIVE_LINK);
                p.setItemInHand(InteractionHand.MAIN_HAND, link);
                for (BlockPos pos : List.of(SHOP_HIVE, STORAGE, SHOP_HIVE))
                    StickyItems.HIVE_LINK.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
                List<LinkedHive> hives = HiveLinkItem.hives(p.getMainHandItem());
                check(hives.size() == 2 && hives.getFirst().pos().pos().equals(SHOP_HIVE),
                    "Hive Link links two hives, once each: " + hives);
                check(hive(s, SHOP_HIVE).network() != null, "hive finds its network from the stock link");
                check(hive(s, STORAGE).network() == null, "lone hive has no network");
                p.getMainHandItem().use(s.overworld(), p, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(20);
            String[] link = context.computeOnClient(mc -> {
                if (!(mc.gui.screen() instanceof HiveLinkScreen screen) || screen.state() == null)
                    return new String[] {"no screen", "", ""};
                var state = screen.state();
                screen.changeOrder(new ItemStack(Items.EMERALD), 3);
                return new String[] {state.name(), state.stock().toString() + " tabs " + screen.links().size(),
                    screen.etaText()};
            });
            check("Shop".equals(link[0]), "Hive Link screen opens on the Shop hive: " + link[0]);
            check(link[1].toLowerCase(java.util.Locale.ROOT).contains("emerald") && link[1].endsWith("tabs 2"),
                "it lists the network stock: " + link[1]);
            check(link[2].contains("arrives"), "it shows when the bee arrives: " + link[2]);
            context.takeScreenshot("hive_link");
            // the bees buzz and turn toward the mouse as it circles the screen (frames for a look at it moving)
            for (int i = 0; i < 30; i++) {
                double angle = i * Math.PI * 2 / 30;
                context.getInput().setCursorPos(427 + 300 * Math.cos(angle), 250 + 170 * Math.sin(angle));
                context.waitTick();
                context.takeScreenshot("hive_link_buzz");
            }
            boolean sent = context.computeOnClient(mc -> mc.gui.screen() instanceof HiveLinkScreen screen
                && screen.order().size() == 1 && screen.order().getFirst().count == 3 && screen.send());
            check(sent, "order of 3 emeralds sent from the screen");
            waitUntil(context, server, s -> holds(player(s), Items.EMERALD), 500, "Hive Link order arrives by bee");
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof HiveLinkScreen screen)
                    screen.select(GlobalPos.of(Level.OVERWORLD, STORAGE));
            });
            context.waitTicks(20);
            String other = context.computeOnClient(mc -> mc.gui.screen() instanceof HiveLinkScreen screen
                && screen.state() != null ? screen.state().name() + " network " + screen.state().hasNetwork() : "none");
            check(other.equals("Storage network false"), "second tab shows the other hive: " + other);
            context.takeScreenshot("hive_link_tab");
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof HiveLinkScreen screen)
                    screen.unlink(GlobalPos.of(Level.OVERWORLD, STORAGE));
            });
            context.waitTicks(10);
            server.runOnServer(s -> check(HiveLinkItem.hives(player(s).getMainHandItem()).size() == 1,
                "right click on a tab unlinks that hive: " + HiveLinkItem.hives(player(s).getMainHandItem())));
            boolean back = context.computeOnClient(mc -> mc.gui.screen() instanceof HiveLinkScreen screen
                && screen.hive().pos().equals(SHOP_HIVE));
            check(back, "screen moves back to the Shop hive");
            // Royal Jelly in the hive: the tank shows it (then the honey goes back)
            int[] honey = new int[1];
            server.runOnServer(s -> {
                HoneyTank tank = hive(s, SHOP_HIVE).honey();
                honey[0] = tank.millibuckets();
                tank.drain(honey[0]);
                tank.fill(StickyFluids.ROYAL_JELLY, tank.capacityMillibuckets() * 2 / 3);
            });
            context.waitTicks(45);
            check(context.computeOnClient(mc -> mc.gui.screen() instanceof HiveLinkScreen screen
                && screen.state() != null && screen.state().royal()), "the screen sees the Royal Jelly");
            context.takeScreenshot("hive_link_jelly");
            server.runOnServer(s -> {
                HoneyTank tank = hive(s, SHOP_HIVE).honey();
                tank.drain(tank.millibuckets());
                tank.fill(honey[0]);
            });
            context.runOnClient(mc -> mc.gui.setScreen(null));

            // worker bees on a schedule: a redstone requester sends a fixed order to a hive on each pulse
            int[] before = new int[1];
            server.runOnServer(s -> {
                before[0] = packages(hive(s, STORAGE));
                ServerLevel level = s.overworld();
                BlockPos requester = TICKER.south(2);
                level.setBlockAndUpdate(requester, block("create:redstone_requester").defaultBlockState());
                if (level.getBlockEntity(requester) instanceof RedstoneRequesterBlockEntity r) {
                    r.getBehaviour(LogisticallyLinkedBehaviour.TYPE).freqId = network;
                    r.encodedRequest = PackageOrderWithCrafts.simple(List.of(new BigItemStack(new ItemStack(Items.EMERALD), 2)));
                    r.encodedTargetAdress = "Storage";
                }
                level.setBlockAndUpdate(requester.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            });
            waitUntil(context, server, s -> packages(hive(s, STORAGE)) > before[0], 600,
                "redstone requester's order flies to the Storage hive");

            // stock at a packager no hive is next to: a bee flies there to pick it up, then on to the player
            BlockPos farChest = new BlockPos(2, Y1, 18);
            BlockPos farPackager = farChest.east();
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.setBlockAndUpdate(farChest, Blocks.CHEST.defaultBlockState());
                if (level.getBlockEntity(farChest) instanceof ChestBlockEntity chest)
                    chest.setItem(0, new ItemStack(Items.DIAMOND, 8));
                level.setBlockAndUpdate(farPackager, block("create:packager").defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.EAST));
                level.setBlockAndUpdate(farPackager.above(), block("create:stock_link").defaultBlockState()
                    .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
            });
            context.waitTicks(5);
            server.runOnServer(s -> {
                ((PackagerLinkBlockEntity) s.overworld().getBlockEntity(farPackager.above())).behaviour.freqId = network;
                player(s).getInventory().clearContent();
            });
            context.waitTicks(30);
            server.runOnServer(s -> LogisticsManager.broadcastPackageRequest(network,
                LogisticallyLinkedBehaviour.RequestType.PLAYER,
                PackageOrderWithCrafts.simple(List.of(new BigItemStack(new ItemStack(Items.DIAMOND), 4))), null,
                "@" + player(s).getGameProfile().name()));
            // up to 10 s: the hive's bees may still rest from the last order
            waitUntil(context, server, s -> BeeFlights.get(s).fetching(GlobalPos.of(Level.OVERWORLD, farPackager)), 260,
                "a bee flies to the far packager to pick up");
            context.takeScreenshot("pickup");
            waitUntil(context, server, s -> holds(player(s), Items.DIAMOND), 700,
                "the picked up package reaches the player");

            // redstone power closes a hive to packages coming in
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(STORAGE.east(), Blocks.REDSTONE_BLOCK.defaultBlockState()));
            waitUntil(context, server, s -> HiveDirectory.get(s).find("Storage", hive(s, MAIN).globalPos()).isEmpty(), 60,
                "a powered hive takes no packages");
            server.runOnServer(s -> s.overworld().removeBlock(STORAGE.east(), false));
            waitUntil(context, server, s -> HiveDirectory.get(s).find("Storage", hive(s, MAIN).globalPos()).isPresent(), 60,
                "unpowered, it takes them again");

            // goggles on the main hive: bees, honey
            List<String> goggles = context.computeOnClient(mc -> {
                List<Component> lines = new java.util.ArrayList<>();
                if (com.zurrtum.create.api.behaviour.BlockEntityBehaviour.get(mc.level, MAIN,
                    com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour.TYPE)
                    instanceof com.zurrtum.create.client.api.goggles.IHaveGoggleInformation info)
                    info.addToGoggleTooltip(lines, false);
                return lines.stream().map(Component::getString).toList();
            });
            check(goggles.stream().anyMatch(l -> l.contains("Bees home:"))
                && goggles.stream().anyMatch(l -> l.contains("Honey:")), "goggles on the hive " + goggles);

            // breaking the controller keeps the hive's packages and address in what's left
            server.runOnServer(s -> {
                hive(s, MAIN).receive(box(List.of(new ItemStack(Items.APPLE)), "Nowhere"), true);
                s.overworld().destroyBlock(MAIN, false);
            });
            context.waitTicks(4);
            server.runOnServer(s -> {
                int found = 0;
                boolean address = false;
                for (BlockPos pos : BlockPos.betweenClosed(MAIN, MAIN.offset(1, 1, 1))) {
                    ApiaryBlockEntity part = hive(s, pos);
                    if (part == null)
                        continue;
                    found += packages(part);
                    address |= part.isController() && "Main".equals(part.ownAddress());
                }
                check(found == 1, "package kept after breaking the controller: " + found);
                check(address, "address kept after breaking the controller");
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Hive test failed: " + failures);
        LOGGER.info("Hive test passed");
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
        for (int waited = 0; waited <= maxTicks; waited += 2) {
            if (server.computeOnServer(condition::apply)) {
                check(true, what + " (" + waited + " ticks)");
                return;
            }
            context.waitTicks(2);
        }
        check(false, what + " (not within " + maxTicks + " ticks)");
    }

    private static List<String> scene() {
        List<String> c = new ArrayList<>(List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -6 " + Y + " -6 30 " + Y + " 20 minecraft:smooth_stone",
            "fill -6 " + Y1 + " -6 30 " + (Y + 16) + " 20 minecraft:air"));
        for (BlockPos pos : BlockPos.betweenClosed(MAIN, MAIN.offset(1, 1, 1)))
            c.add("setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " create_sticky:apiary");
        c.add("setblock " + STORAGE.getX() + " " + STORAGE.getY() + " " + STORAGE.getZ() + " create_sticky:apiary");
        c.add("tp @a 5 " + Y1 + " 10");
        return c;
    }

    private static ItemStack box(List<ItemStack> stacks, String address) {
        ItemStack box = PackageItem.containing(stacks);
        PackageItem.addAddress(box, address);
        return box;
    }

    private static int packages(ApiaryBlockEntity hive) {
        int count = 0;
        for (int slot = 0; slot < hive.inventory.getContainerSize(); slot++)
            if (PackageItem.isPackage(hive.inventory.getItem(slot)))
                count++;
        return count;
    }

    private static boolean holds(ServerPlayer player, Item item) {
        for (ItemStack stack : player.getInventory())
            if (PackageItem.isPackage(stack) && contents(stack).stream().anyMatch(s -> s.is(item)))
                return true;
        return false;
    }

    private static List<ItemStack> contents(ItemStack box) {
        return box.getOrDefault(AllDataComponents.PACKAGE_CONTENTS, ItemContainerContents.EMPTY)
            .nonEmptyItemCopyStream().toList();
    }

    private static net.minecraft.world.level.block.Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private static ApiaryBlockEntity hive(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockEntity(pos) instanceof ApiaryBlockEntity hive ? hive : null;
    }

    private static Bee spawnBee(ServerLevel level, Vec3 pos) {
        Bee bee = EntityTypes.BEE.create(level, EntitySpawnReason.COMMAND);
        bee.snapTo(pos.x, pos.y, pos.z, 0, 0);
        level.addFreshEntity(bee);
        return bee;
    }

    private static void feed(MinecraftServer s, Bee bee, ItemStack stack) {
        ServerPlayer player = player(s);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        UseEntityCallback.EVENT.invoker().interact(player, player.level(), InteractionHand.MAIN_HAND, bee, null);
    }

    private static InteractionResult use(MinecraftServer s, BlockPos pos, ItemStack stack, Direction face) {
        ServerPlayer player = player(s);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 at = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        BlockHitResult hit = new BlockHitResult(at, face, pos, false);
        return player.gameMode.useItemOn(player, s.overworld(), stack, InteractionHand.MAIN_HAND, hit);
    }

    private static void shot(ClientGameTestContext context, TestServerContext server, String name, Vec3 feet,
        Vec3 target) {
        server.runOnServer(s -> look(player(s), feet, target));
        context.waitTicks(30);
        context.takeScreenshot(name);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
    }
}
