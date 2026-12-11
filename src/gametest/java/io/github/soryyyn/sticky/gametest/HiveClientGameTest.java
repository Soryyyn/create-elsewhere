package io.github.soryyyn.sticky.gametest;

import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.client.content.logistics.stockTicker.StockKeeperRequestScreen;
import com.zurrtum.create.content.logistics.BigItemStack;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.packagerLink.LogisticallyLinkedBehaviour;
import com.zurrtum.create.content.logistics.packagerLink.LogisticsManager;
import com.zurrtum.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.zurrtum.create.content.logistics.redstoneRequester.RedstoneRequesterBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.zurrtum.create.content.logistics.stockTicker.StockTickerInteractionHandler;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.infrastructure.component.PackageOrderWithCrafts;
import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.client.hive.ApiaryScreen;
import io.github.soryyyn.sticky.client.buzzer.BuzzerScreen;
import io.github.soryyyn.sticky.client.ticker.DeliverToMe;
import io.github.soryyyn.sticky.flight.BeeFlights;
import io.github.soryyyn.sticky.flight.BeeRoutes;
import io.github.soryyyn.sticky.flight.CourierBee;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.hive.ApiaryInventory;
import io.github.soryyyn.sticky.hive.ApiaryMenu;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.hive.HiveUpgrade;
import io.github.soryyyn.sticky.buzzer.BuzzerItem;
import io.github.soryyyn.sticky.buzzer.LinkedHive;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyItems;
import io.github.soryyyn.sticky.ticker.HiveEta;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Apiary end to end: Mechanical Bees and upgrades go in (and show on the hive), honey goes in, the screen names
 * the hive, and bees fly one stack each: to another hive (a package bigger than the bees waits for them), back home
 * when that hive is full, to the player (with Compass Frame), into the Nether (with Blaze Frame). Then the
 * stock ticker's "@" button, the Buzzer, a redstone requester, a pickup from a far packager, redstone closing a
 * hive, goggles, the screen with everything in it and breaking a hive. Screenshots along the way.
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

            server.runOnServer(s -> {
                ApiaryBlockEntity main = hive(s, MAIN);
                check(main != null && main.bees() == 0 && main.honey().millibuckets() == 0
                    && main.honey().capacityMillibuckets() == ApiaryBlockEntity.HONEY_MB, "a new hive is empty");
            });

            // in survival: bees move in (4 at most), honey from a bottle, each upgrade fits its slot once and shows
            server.runOnServer(s -> {
                player(s).setGameMode(GameType.SURVIVAL);
                ItemStack bees = new ItemStack(StickyItems.MECHANICAL_BEE, 6);
                InteractionResult last = InteractionResult.PASS;
                for (int i = 0; i < 5; i++)
                    last = use(s, STORAGE, bees, Direction.UP);
                check(hive(s, STORAGE).bees() == 4 && bees.getCount() == 2 && !last.consumesAction(),
                    "4 bees move in, the 5th doesn't: home " + hive(s, STORAGE).bees() + ", left " + bees.getCount());
                ItemStack two = new ItemStack(StickyItems.MECHANICAL_BEE, 2);
                use(s, MAIN, two, Direction.UP);
                use(s, MAIN, two, Direction.UP);
                check(hive(s, MAIN).bees() == 2 && two.isEmpty(), "2 bees move into the main hive");

                use(s, MAIN, new ItemStack(Items.HONEY_BOTTLE), Direction.UP);
                check(hive(s, MAIN).honey().millibuckets() == 250, "honey bottle: " + hive(s, MAIN).honey().millibuckets());
                check(player(s).getMainHandItem().is(Items.GLASS_BOTTLE), "honey bottle comes back empty");

                for (HiveUpgrade upgrade : HiveUpgrade.values()) {
                    ItemStack item = new ItemStack(upgrade.item());
                    InteractionResult fitted = use(s, STORAGE, item, Direction.UP);
                    check(fitted.consumesAction() && item.isEmpty() && hive(s, STORAGE).has(upgrade)
                        && s.overworld().getBlockState(STORAGE).getValue(upgrade.property()),
                        upgrade + " fits and shows on the hive");
                    ItemStack again = new ItemStack(upgrade.item());
                    use(s, STORAGE, again, Direction.UP);
                    check(again.getCount() == 1, upgrade + " fits only once");
                }
                // a named name tag names a hive
                ItemStack tag = new ItemStack(Items.NAME_TAG);
                tag.set(DataComponents.CUSTOM_NAME, Component.literal("Storage"));
                use(s, STORAGE, tag, Direction.UP);
                check("Storage".equals(hive(s, STORAGE).ownAddress()), "name tag names the hive");
                player(s).setGameMode(GameType.CREATIVE);
                player(s).getInventory().clearContent();
            });
            shot(context, server, "hive_upgrades", new Vec3(22.6, Y1, 3.1), new Vec3(20.5, Y1 + 0.7, 0.5));

            // the screen: an empty hand opens it, the address typed in names the hive
            // (within reach: the menu closes when the player is too far from the hive)
            server.runOnServer(s -> {
                look(player(s), new Vec3(0.5, Y1, 3.5), new Vec3(0.5, Y1 + 0.5, 0.5));
                use(s, MAIN, ItemStack.EMPTY, Direction.UP);
            });
            waitUntilClient(context, mc -> mc.gui.screen() instanceof ApiaryScreen, 20, "an empty hand opens the screen");
            boolean typed = context.computeOnClient(mc -> {
                if (!(mc.gui.screen() instanceof ApiaryScreen screen))
                    return false;
                for (var widget : Screens.getWidgets(screen))
                    if (widget instanceof EditBox box) {
                        box.setValue("Main");
                        screen.onClose();
                        return true;
                    }
                return false;
            });
            check(typed, "the screen has an address box");
            waitUntil(context, server, s -> "Main".equals(hive(s, MAIN).ownAddress()), 20,
                "the address typed in the screen names the hive");

            // hive to hive: 4 stacks, 2 bees: each bee takes one stack, the rest waits for them
            server.runOnServer(s -> {
                ApiaryBlockEntity main = hive(s, MAIN);
                main.honey().fill(4000);
                check(HiveDirectory.get(s).find("Storage", main.globalPos()).isPresent(), "directory finds Storage");
                List<ItemStack> stacks = new ArrayList<>();
                for (int i = 0; i < 4; i++)
                    stacks.add(new ItemStack(Items.COBBLESTONE, 64));
                main.inventory.wait(box(stacks, "Storage"));
            });
            server.runOnServer(s -> look(player(s), new Vec3(-7, Y + 4, 14), new Vec3(1, Y + 7, 1)));
            waitUntil(context, server, s -> BeeFlights.get(s).size() == 2, 40, "two bees leave");
            context.waitTicks(10);
            server.runOnServer(s -> {
                ApiaryBlockEntity main = hive(s, MAIN);
                List<CourierBee> bees = s.overworld().getEntitiesOfClass(CourierBee.class, new AABB(MAIN).inflate(20));
                check(bees.size() == 2, "two Mechanical Bees taking off: " + bees.size());
                check(bees.stream().allMatch(bee -> bee.cargo().is(Items.COBBLESTONE) && bee.cargo().getCount() == 64),
                    "each carries one stack");
                check(main.packagesWaiting() == 1 && waiting(main) == 2, "the other 2 stacks wait: " + waiting(main));
                int cost = BeeRoutes.resolve(s.overworld(), main, "Storage").trip(Level.OVERWORLD, main.launchPoint())
                    .honeyMb(1);
                check(main.honey().millibuckets() == 4000 - 2 * cost, "honey paid, " + cost + " mB a bee: "
                    + main.honey().millibuckets());
                check(main.bees() == 0, "both bees out: home " + main.bees());
            });
            context.takeScreenshot("takeoff");
            server.runOnServer(s -> look(player(s), new Vec3(17.2, Y + 3.5, 4.2), new Vec3(20.5, Y + 5, 0.5)));
            context.waitTicks(16);
            context.takeScreenshot("carry");
            waitUntil(context, server, s -> arrived(hive(s, STORAGE), Items.COBBLESTONE) == 128, 160,
                "the first two stacks arrive at Storage");
            waitUntil(context, server, s -> hive(s, MAIN).bees() == 2, 160, "both bees fly home");
            server.runOnServer(s -> check(hive(s, MAIN).readyBees() == 0, "bees home rest before flying again"));
            waitUntil(context, server, s -> arrived(hive(s, STORAGE), Items.COBBLESTONE) == 256, 520,
                "the rest follows once the bees rested");
            server.runOnServer(s -> check(hive(s, MAIN).packagesWaiting() == 0, "nothing left waiting"));
            waitUntil(context, server, s -> hive(s, MAIN).readyBees() == 2, 400, "bees home and rested");

            // a full hive: the bee takes the stack home, and it goes again later
            server.runOnServer(s -> {
                ApiaryBlockEntity storage = hive(s, STORAGE);
                for (int slot = ApiaryInventory.ARRIVED; slot < ApiaryInventory.SIZE; slot++)
                    if (storage.inventory.getItem(slot).isEmpty())
                        storage.inventory.setItem(slot, new ItemStack(Items.DIRT, 64));
                hive(s, MAIN).inventory.wait(box(List.of(new ItemStack(Items.APPLE, 5)), "Storage"));
            });
            waitUntil(context, server, s -> BeeFlights.get(s).size() == 1, 40, "a bee leaves for the full hive");
            waitUntil(context, server, s -> BeeFlights.get(s).size() == 0 && hive(s, MAIN).packagesWaiting() == 1, 320,
                "the bee brings the stack back home");
            server.runOnServer(s -> {
                check(waitingItem(hive(s, MAIN), Items.APPLE) == 5, "the apples wait at home again, addressed as before");
                ApiaryBlockEntity storage = hive(s, STORAGE);
                for (int slot = ApiaryInventory.ARRIVED; slot < ApiaryInventory.SIZE; slot++)
                    storage.inventory.setItem(slot, ItemStack.EMPTY);
            });
            waitUntil(context, server, s -> arrived(hive(s, STORAGE), Items.APPLE) == 5, 600,
                "once there is room, they go again");
            waitUntil(context, server, s -> BeeFlights.get(s).size() == 0, 200, "the bee is back home");

            // to the player: not without Compass Frame
            server.runOnServer(s -> {
                look(player(s), new Vec3(10.5, Y1, 12.5), new Vec3(10.5, Y + 12, 6));
                hive(s, MAIN).inventory.wait(box(List.of(new ItemStack(Items.DIAMOND, 3)),
                    "@" + player(s).getGameProfile().name()));
            });
            context.waitTicks(40);
            server.runOnServer(s -> {
                check(BeeFlights.get(s).size() == 0 && hive(s, MAIN).packagesWaiting() == 1,
                    "no bee flies to a player without Compass Frame");
                HiveEta.Estimate eta = HiveEta.estimate(hive(s, MAIN), player(s));
                check(eta.problem() == HiveEta.Problem.NO_UPGRADE && eta.needed() == HiveUpgrade.COMPASS_FRAME,
                    "the time shown asks for Compass Frame: " + eta);
                use(s, MAIN, new ItemStack(StickyItems.COMPASS_FRAME), Direction.UP);
            });
            waitUntil(context, server, s -> BeeFlights.get(s).size() == 1, 260, "with them, a bee leaves for the player");
            waitUntil(context, server, s -> !s.overworld().getEntitiesOfClass(CourierBee.class,
                new AABB(new BlockPos(10, Y1, 12)).inflate(3, 5, 3)).isEmpty(), 160, "bee comes down to the player");
            // the bee flies to the player, so the camera stays where the player stands
            beeShot(context, server, new AABB(new BlockPos(10, Y1, 12)).inflate(3, 5, 3), new Vec3(10.5, Y1, 12.5),
                "landing");
            // it waits in front of the player until they take the stack with an empty hand
            AABB atPlayer = new AABB(new BlockPos(10, Y1, 12)).inflate(4, 5, 4);
            waitUntil(context, server, s -> waitingBee(s, atPlayer) != null, 60, "the bee waits in front of the player");
            context.waitTicks(8);
            context.takeScreenshot("bee_waiting");
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                CourierBee bee = waitingBee(s, atPlayer);
                check(count(p, Items.DIAMOND) == 0, "the bee keeps the diamonds until they are taken");
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
                check(bee.mobInteract(p, InteractionHand.MAIN_HAND) == InteractionResult.PASS
                    && count(p, Items.DIAMOND) == 0, "not with something in hand");
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                check(bee.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "the bee takes the click");
                check(count(p, Items.DIAMOND) == 3, "an empty hand takes the diamonds from the bee: "
                    + count(p, Items.DIAMOND));
            });
            waitUntil(context, server, s -> hive(s, MAIN).bees() == 2, 160, "bee flies home from the player");

            // two stacks for the player: the bees leave half a second apart, each on its own curve, and wait side by
            // side, not in one spot
            long[] launched = new long[2];
            server.runOnServer(s -> hive(s, MAIN).inventory.wait(box(List.of(new ItemStack(Items.LAPIS_LAZULI, 2),
                new ItemStack(Items.REDSTONE, 4)), "@" + player(s).getGameProfile().name())));
            waitUntil(context, server, s -> {
                long now = s.overworld().getGameTime();
                if (BeeFlights.get(s).size() >= 1 && launched[0] == 0)
                    launched[0] = now;
                if (BeeFlights.get(s).size() >= 2 && launched[1] == 0)
                    launched[1] = now;
                return launched[1] != 0;
            }, 120, "both bees leave for the player");
            check(launched[1] - launched[0] >= 8, "the second bee leaves after the first, not with it: "
                + (launched[1] - launched[0]) + " ticks apart");
            context.waitTicks(10);
            // (the test may run without a sound device: the buzz is ticked by hand to see how loud it gets)
            String buzzing = context.computeOnClient(mc -> io.github.soryyyn.sticky.client.CourierBeeSound.sounds()
                .stream().filter(sound -> !sound.bee().isRemoved()).map(sound -> {
                    for (int i = 0; i < 20; i++)
                        sound.tick();
                    return String.format(java.util.Locale.ROOT, "%.2f", sound.loudness());
                }).toList().toString());
            check(buzzing.split(",").length == 2 && !buzzing.contains("0.00"),
                "both bees buzz as they fly (volumes): " + buzzing);
            // a glance round as the bees come in (90 degrees away and back) doesn't swing their way in: no jumps
            context.waitFor(mc -> !approachingBees(mc, 4).isEmpty(), 200);
            java.util.Map<Integer, Vec3> lastSeen = new java.util.HashMap<>();
            double[] worstStep = new double[1];
            for (int tick = 0; tick < 12; tick++) {
                if (tick == 1 || tick == 5) {
                    float turn = tick == 1 ? 90 : -90;
                    server.runOnServer(s -> {
                        ServerPlayer p = player(s);
                        p.teleportTo(s.overworld(), p.getX(), p.getY(), p.getZ(), Set.of(), p.getYRot() + turn,
                            p.getXRot(), true);
                    });
                }
                context.runOnClient(mc -> {
                    for (CourierBee bee : approachingBees(mc, 100)) {
                        Vec3 before = lastSeen.put(bee.getId(), bee.position());
                        if (before != null)
                            worstStep[0] = Math.max(worstStep[0], before.distanceTo(bee.position()));
                    }
                });
                context.waitTick();
            }
            check(worstStep[0] < 0.6, "a glance round doesn't swing the bees coming in (biggest step a tick): "
                + String.format(java.util.Locale.ROOT, "%.2f", worstStep[0]));
            AABB twoAtPlayer = new AABB(new BlockPos(10, Y1, 12)).inflate(5, 5, 5);
            waitUntil(context, server, s -> waitingBees(s, twoAtPlayer).size() == 2, 400, "both bees wait at the player");
            // a bee goes to where the player looked when it came (give or take the glance above): turning while it
            // settles doesn't move its spot (quick: the test's bees wait only 3 seconds)
            float[] cameFacing = new float[1];
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                cameFacing[0] = p.getYRot();
                p.teleportTo(s.overworld(), p.getX(), p.getY(), p.getZ(), Set.of(), p.getYRot() - 35, p.getXRot(),
                    true);
            });
            context.waitTicks(20);
            String offSpot = context.computeOnClient(mc -> {
                List<String> off = new ArrayList<>();
                for (var entity : mc.level.entitiesForRendering())
                    if (entity instanceof CourierBee bee && bee.path() != null
                        && bee.path().has(io.github.soryyyn.sticky.flight.FlightPath.WAITING)) {
                        Vec3 spot = io.github.soryyyn.sticky.flight.FlightPath.hoverPoint(mc.player, bee.path().slot(),
                            bee.facing());
                        double gap = Math.hypot(bee.getX() - spot.x, bee.getZ() - spot.z);
                        float turned = net.minecraft.util.Mth.wrapDegrees(bee.facing() - cameFacing[0]);
                        if (gap > 0.15 || Math.abs(turned) > 10)
                            off.add(bee.getId() + String.format(java.util.Locale.ROOT, " %.2f off, turned %.1f", gap,
                                turned));
                    }
                return off.toString();
            });
            check(offSpot.equals("[]"), "the bees settle where the player looked when they came: " + offSpot);
            // turning to a bee at the side leaves both where they hover: they don't slip away from the crosshair
            String beforeTurn = hoverSpots(context);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.teleportTo(s.overworld(), p.getX(), p.getY(), p.getZ(), Set.of(), p.getYRot() + 35, p.getXRot(),
                    true);
            });
            context.waitTicks(8);
            String afterTurn = hoverSpots(context);
            check(beforeTurn.equals(afterTurn) && beforeTurn.contains(","), "the bees hold still as the player turns: "
                + beforeTurn + " -> " + afterTurn);
            context.takeScreenshot("bees_waiting_two");
            server.runOnServer(s -> {
                List<CourierBee> bees = waitingBees(s, twoAtPlayer);
                double apart = bees.get(0).position().distanceTo(bees.get(1).position());
                check(apart >= 0.9, "the two bees hover apart: " + String.format(java.util.Locale.ROOT, "%.2f", apart));
                ServerPlayer p = player(s);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                // an empty hand for each: the first stack goes into the hand that took it
                InteractionResult[] results = new InteractionResult[bees.size()];
                for (int i = 0; i < bees.size(); i++) {
                    p.getInventory().setSelectedSlot(8 - i);
                    results[i] = bees.get(i).mobInteract(p, InteractionHand.MAIN_HAND);
                }
                check(count(p, Items.LAPIS_LAZULI) == 2 && count(p, Items.REDSTONE) == 4, "both stacks taken: "
                    + java.util.Arrays.toString(results) + ", lapis " + count(p, Items.LAPIS_LAZULI) + ", redstone "
                    + count(p, Items.REDSTONE) + ", cargo " + bees.stream().map(bee -> bee.cargo().toString()).toList()
                    + ", hand " + p.getMainHandItem());
            });
            waitUntil(context, server, s -> hive(s, MAIN).bees() == 2 && BeeFlights.get(s).size() == 0, 200,
                "both bees fly home");
            server.runOnServer(s -> player(s).getInventory().setSelectedSlot(0));

            // into the Nether, to a hive nobody is near: not without Blaze Frame
            server.runOnServer(s -> {
                ServerLevel nether = s.getLevel(Level.NETHER);
                nether.getChunk(NETHER);
                nether.setBlockAndUpdate(NETHER.below(), Blocks.NETHERRACK.defaultBlockState());
                nether.setBlockAndUpdate(NETHER, StickyBlocks.APIARY.defaultBlockState());
                ApiaryBlockEntity far = nether.getBlockEntity(NETHER) instanceof ApiaryBlockEntity h ? h : null;
                check(far != null, "nether hive placed");
                if (far != null)
                    far.setAddress("Fortress");
                hive(s, MAIN).inventory.wait(box(List.of(new ItemStack(Items.GOLD_INGOT, 5)), "Fortress"));
                look(player(s), new Vec3(2.6, Y1 + 0.6, 2.6), new Vec3(0.5, Y1 + 1.4, 0.5));
            });
            context.waitTicks(40);
            server.runOnServer(s -> check(BeeFlights.get(s).size() == 0 && hive(s, MAIN).packagesWaiting() == 1,
                "no bee flies to the Nether without Blaze Frame: flights " + BeeFlights.get(s).size()));
            server.runOnServer(s -> use(s, MAIN, new ItemStack(StickyItems.BLAZE_FRAME), Direction.UP));
            waitUntil(context, server, s -> BeeFlights.get(s).size() == 1, 260, "with them, a bee leaves for the Nether");
            long[] left = new long[1];
            server.runOnServer(s -> left[0] = BeeFlights.now(s));
            beeShot(context, server, new AABB(MAIN).inflate(8, 30, 8), null, "bee_close");
            waitUntil(context, server, s -> {
                ServerLevel nether = s.getLevel(Level.NETHER);
                nether.getChunk(NETHER);
                return nether.getBlockEntity(NETHER) instanceof ApiaryBlockEntity h && arrived(h, Items.GOLD_INGOT) == 5;
            }, 640, "the gold arrives in the Nether hive");
            server.runOnServer(s -> {
                long took = BeeFlights.now(s) - left[0];
                int trip = StickyConfig.NETHER_TICKS;
                check(took >= trip - 10 && took <= trip + 20, "Nether trip takes " + trip + " ticks: " + took);
            });

            // ordering to yourself at a stock ticker: the "@" button, what the hive lacks, the time, the delivery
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
                level.setBlockAndUpdate(SHOP_HIVE, StickyBlocks.APIARY.defaultBlockState());
            });
            context.waitTicks(4);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ((PackagerLinkBlockEntity) level.getBlockEntity(PACKAGER.above())).behaviour.freqId = network;
                ((StockTickerBlockEntity) level.getBlockEntity(TICKER)).getBehaviour(LogisticallyLinkedBehaviour.TYPE).freqId = network;
                hive(s, SHOP_HIVE).honey().fill(1000);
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
            server.runOnServer(s -> hive(s, SHOP_HIVE).inventory.putBee());
            context.waitTicks(30);
            String needs = context.computeOnClient(mc -> DeliverToMe.lastText());
            check(needs.contains("Compass Frame"), "screen says the hive needs Compass Frame: " + needs);
            context.takeScreenshot("ticker_no_upgrade");
            server.runOnServer(s -> fit(hive(s, SHOP_HIVE), HiveUpgrade.COMPASS_FRAME));
            context.waitTicks(30);
            context.takeScreenshot("ticker");
            String eta = context.computeOnClient(mc -> DeliverToMe.lastText());
            check(eta.contains("arrives"), "screen shows when the bee arrives: " + eta);
            context.runOnClient(mc -> mc.gui.setScreen(null));
            server.runOnServer(s -> LogisticsManager.broadcastPackageRequest(network,
                LogisticallyLinkedBehaviour.RequestType.PLAYER,
                PackageOrderWithCrafts.simple(List.of(new BigItemStack(new ItemStack(Items.EMERALD), 5))), null,
                "@" + player(s).getGameProfile().name()));
            // left alone, the bee puts the stack in the player's inventory itself
            waitUntil(context, server, s -> count(player(s), Items.EMERALD) == 5, 300, "ordered emeralds arrive by bee");

            // the Buzzer links hives, shows their network's stock and orders from it
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.getInventory().clearContent();
                hive(s, SHOP_HIVE).setAddress("Shop");
                hive(s, SHOP_HIVE).inventory.putBee();
                ItemStack link = new ItemStack(StickyItems.BUZZER);
                p.setItemInHand(InteractionHand.MAIN_HAND, link);
                for (BlockPos pos : List.of(SHOP_HIVE, STORAGE, SHOP_HIVE))
                    StickyItems.BUZZER.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
                List<LinkedHive> hives = BuzzerItem.hives(p.getMainHandItem());
                check(hives.size() == 2 && hives.getFirst().pos().pos().equals(SHOP_HIVE),
                    "Buzzer links two hives, once each: " + hives);
                check(hive(s, SHOP_HIVE).network() != null, "hive finds its network from the stock link");
                check(hive(s, STORAGE).network() == null, "lone hive has no network");
                p.getMainHandItem().use(s.overworld(), p, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(20);
            String[] link = context.computeOnClient(mc -> {
                if (!(mc.gui.screen() instanceof BuzzerScreen screen) || screen.state() == null)
                    return new String[] {"no screen", "", ""};
                screen.showTab(BuzzerScreen.ORDER);
                screen.changeOrder(new ItemStack(Items.EMERALD), 3);
                return new String[] {screen.hives().stream().map(h -> h.name() + ":" + h.network()).toList().toString(),
                    screen.shown().stream().map(e -> e.stack().getItem() + " " + e.orderable()).toList().toString(),
                    screen.etaText()};
            });
            check("[Shop:0, Storage:-1]".equals(link[0]), "Buzzer screen knows both hives, the Shop's network: "
                + link[0]);
            check(link[1].toLowerCase(java.util.Locale.ROOT).contains("emerald"),
                "it lists the stock of all the hives together: " + link[1]);
            check(link[2].contains("arrives"), "it shows when the bee arrives: " + link[2]);
            context.takeScreenshot("buzzer");
            // the bee buzzes and turns toward the mouse as it circles the screen
            for (int i = 0; i < 12; i++) {
                double angle = i * Math.PI * 2 / 12;
                context.getInput().setCursorPos(427 + 300 * Math.cos(angle), 250 + 170 * Math.sin(angle));
                context.waitTick();
                context.takeScreenshot("buzzer_buzz");
            }
            // the player's own buttons: Use adds to the order and Attack takes away, so with Use on the left button
            // and Attack on the right a left click adds and a right click takes away
            String swapped = context.computeOnClient(mc -> {
                if (!(mc.gui.screen() instanceof BuzzerScreen screen))
                    return "no screen";
                InputConstants.Key attack = KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack);
                InputConstants.Key use = KeyMappingHelper.getBoundKeyOf(mc.options.keyUse);
                mc.options.keyAttack.setKey(InputConstants.Type.MOUSE.getOrCreate(1));
                mc.options.keyUse.setKey(InputConstants.Type.MOUSE.getOrCreate(0));
                KeyMapping.resetMapping();
                // the first stock slot, as the screen lays it out
                double x = (screen.width - 256) / 2 + 39 + 8, y = (screen.height - 196 + 18) / 2 + 40 + 8;
                ItemStack first = screen.shown().getFirst().stack();
                int before = orderOf(screen, first);
                screen.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0)), false);
                int added = orderOf(screen, first);
                screen.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(1, 0)), false);
                int taken = orderOf(screen, first);
                mc.options.keyAttack.setKey(attack);
                mc.options.keyUse.setKey(use);
                KeyMapping.resetMapping();
                return before + " " + added + " " + taken;
            });
            String[] counts = swapped.split(" ");
            check(counts.length == 3 && Integer.parseInt(counts[1]) == Integer.parseInt(counts[0]) + 1
                && counts[2].equals(counts[0]), "Use adds and Attack takes away, as bound (before, left, right): "
                + swapped);
            boolean sent = context.computeOnClient(mc -> mc.gui.screen() instanceof BuzzerScreen screen
                && screen.order().size() == 1 && screen.order().getFirst().count == 3 && screen.send());
            check(sent, "order of 3 emeralds sent from the screen");
            // the In flight tab: the linked hives' bees out and what they carry
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof BuzzerScreen screen)
                    screen.showTab(BuzzerScreen.FLIGHTS);
            });
            boolean listed = false;
            for (int waited = 0; waited < 100 && !listed; waited += 2) {
                listed = context.computeOnClient(mc -> mc.gui.screen() instanceof BuzzerScreen screen
                    && screen.flights().stream().anyMatch(f -> f.cargo().is(Items.EMERALD) && f.cargo().getCount() == 3
                    && f.hive().equals("Shop")));
                if (!listed)
                    context.waitTicks(2);
            }
            check(listed, "the In flight tab lists the Shop bee bringing 3 emeralds");
            context.getInput().setCursorPos(427, 190);
            context.waitTicks(3);
            context.takeScreenshot("buzzer_flights");
            waitUntil(context, server, s -> count(player(s), Items.EMERALD) == 3, 500, "Buzzer order arrives by bee");
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof BuzzerScreen screen)
                    screen.showTab(BuzzerScreen.HIVES);
            });
            context.getInput().setCursorPos(120, 440);
            context.waitTicks(5);
            context.takeScreenshot("buzzer_hives");
            context.getInput().setCursorPos(500, 160);
            context.waitTicks(2);
            context.takeScreenshot("buzzer_hives_tooltip");
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof BuzzerScreen screen)
                    screen.unlink(GlobalPos.of(Level.OVERWORLD, STORAGE));
            });
            context.waitTicks(10);
            server.runOnServer(s -> check(BuzzerItem.hives(player(s).getMainHandItem()).size() == 1,
                "the Hives tab unlinks a hive from afar: " + BuzzerItem.hives(player(s).getMainHandItem())));
            int stillLinked = context.computeOnClient(mc -> mc.gui.screen() instanceof BuzzerScreen screen
                ? screen.hives().size() : -1);
            check(stillLinked == 1, "the screen stays open with the other hive: " + stillLinked);
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof BuzzerScreen screen)
                    screen.showTab(BuzzerScreen.ORDER);
                mc.gui.setScreen(null);
            });

            // worker bees on a schedule: a redstone requester sends a fixed order to a hive on each pulse
            server.runOnServer(s -> {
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
            waitUntil(context, server, s -> arrived(hive(s, STORAGE), Items.EMERALD) > 0, 600,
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
            waitUntil(context, server, s -> BeeFlights.get(s).fetching(GlobalPos.of(Level.OVERWORLD, farPackager)) > 0,
                260, "a bee flies to the far packager to pick up");
            context.takeScreenshot("pickup");
            waitUntil(context, server, s -> count(player(s), Items.DIAMOND) == 4, 700,
                "the picked up diamonds reach the player");

            // redstone power closes a hive to what bees bring
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(STORAGE.east(), Blocks.REDSTONE_BLOCK.defaultBlockState()));
            waitUntil(context, server, s -> HiveDirectory.get(s).find("Storage", hive(s, MAIN).globalPos()).isEmpty(), 60,
                "a powered hive takes no packages");
            server.runOnServer(s -> s.overworld().removeBlock(STORAGE.east(), false));
            waitUntil(context, server, s -> HiveDirectory.get(s).find("Storage", hive(s, MAIN).globalPos()).isPresent(), 60,
                "unpowered, it takes them again");

            // goggles on the main hive: bees, honey, upgrades
            List<String> goggles = context.computeOnClient(mc -> {
                List<Component> lines = new ArrayList<>();
                if (com.zurrtum.create.api.behaviour.BlockEntityBehaviour.get(mc.level, MAIN,
                    com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour.TYPE)
                    instanceof com.zurrtum.create.client.api.goggles.IHaveGoggleInformation info)
                    info.addToGoggleTooltip(lines, false);
                return lines.stream().map(Component::getString).toList();
            });
            check(goggles.stream().anyMatch(l -> l.contains("Bees home:"))
                && goggles.stream().anyMatch(l -> l.contains("Honey:"))
                && goggles.stream().anyMatch(l -> l.contains("Compass Frame")), "goggles on the hive " + goggles);

            // the screen with everything in it: bees, upgrades, honey, a package waiting, what arrived
            server.runOnServer(s -> {
                ApiaryBlockEntity storage = hive(s, STORAGE);
                storage.honey().fill(2600);
                storage.inventory.wait(box(List.of(new ItemStack(Items.IRON_INGOT, 16)), "Nowhere"));
                storage.inventory.arrive(new ItemStack(Items.OAK_LOG, 48));
                look(player(s), new Vec3(20.5, Y1, 3.5), new Vec3(20.5, Y1 + 0.5, 0.5));
                player(s).openMenu(storage);
            });
            waitUntilClient(context, mc -> mc.gui.screen() instanceof ApiaryScreen, 20, "the Storage screen opens");
            context.getInput().setCursorPos(10, 10);
            context.waitTicks(10);
            String slots = context.computeOnClient(mc -> {
                if (!(mc.player.containerMenu instanceof ApiaryMenu menu))
                    return "no menu";
                int bees = 0, upgrades = 0;
                for (int slot = ApiaryInventory.BEES; slot < ApiaryInventory.WAITING; slot++)
                    if (menu.getSlot(slot).getItem().is(StickyItems.MECHANICAL_BEE))
                        bees++;
                    else if (!menu.getSlot(slot).getItem().isEmpty())
                        upgrades++;
                return bees + " bees, " + upgrades + " upgrades, " + menu.honeyMb() + " mB";
            });
            check(slots.equals("4 bees, 3 upgrades, 2600 mB"), "the screen shows the hive: " + slots);
            context.takeScreenshot("apiary_screen");
            context.runOnClient(mc -> mc.player.closeContainer());

            // breaking a hive drops its bees, upgrades and packages
            server.runOnServer(s -> {
                hive(s, MAIN).inventory.wait(box(List.of(new ItemStack(Items.APPLE)), "Nowhere"));
                s.overworld().destroyBlock(MAIN, false);
            });
            context.waitTicks(4);
            server.runOnServer(s -> {
                List<ItemEntity> drops = s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(MAIN).inflate(3));
                // packages drop as Create's package entities, not item entities
                int boxes = s.overworld().getEntitiesOfClass(PackageEntity.class, new AABB(MAIN).inflate(3)).size();
                check(drops.stream().anyMatch(e -> e.getItem().is(StickyItems.MECHANICAL_BEE))
                    && drops.stream().anyMatch(e -> e.getItem().is(StickyItems.COMPASS_FRAME)) && boxes == 1,
                    "breaking the hive drops what it held: " + drops.stream().map(e -> e.getItem().toString()).toList()
                    + ", packages " + boxes);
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

    private void waitUntilClient(ClientGameTestContext context, Function<Minecraft, Boolean> condition, int maxTicks,
        String what) {
        for (int waited = 0; waited <= maxTicks; waited += 2) {
            if (context.computeOnClient(condition::apply)) {
                check(true, what + " (" + waited + " ticks)");
                return;
            }
            context.waitTicks(2);
        }
        check(false, what + " (not within " + maxTicks + " ticks)");
    }

    private static List<String> scene() {
        return List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -6 " + Y + " -6 30 " + Y + " 20 minecraft:smooth_stone",
            "fill -6 " + Y1 + " -6 30 " + (Y + 16) + " 20 minecraft:air",
            "setblock " + MAIN.getX() + " " + MAIN.getY() + " " + MAIN.getZ() + " create_sticky:apiary",
            "setblock " + STORAGE.getX() + " " + STORAGE.getY() + " " + STORAGE.getZ() + " create_sticky:apiary",
            "tp @a 5 " + Y1 + " 10");
    }

    private static ItemStack box(List<ItemStack> stacks, String address) {
        ItemStack box = PackageItem.containing(stacks);
        PackageItem.addAddress(box, address);
        return box;
    }

    private static void fit(ApiaryBlockEntity hive, HiveUpgrade upgrade) {
        hive.inventory.setItem(ApiaryInventory.slotOf(upgrade), new ItemStack(upgrade.item()));
    }

    /** How many of {@code item} are in the hive's arrived slots. */
    private static int arrived(ApiaryBlockEntity hive, Item item) {
        int count = 0;
        for (int slot = ApiaryInventory.ARRIVED; slot < ApiaryInventory.SIZE; slot++)
            if (hive.inventory.getItem(slot).is(item))
                count += hive.inventory.getItem(slot).getCount();
        return count;
    }

    /** How many stacks wait in the hive's packages. */
    private static int waiting(ApiaryBlockEntity hive) {
        int stacks = 0;
        for (int slot = ApiaryInventory.WAITING; slot < ApiaryInventory.ARRIVED; slot++)
            stacks += contents(hive.inventory.getItem(slot)).size();
        return stacks;
    }

    /** How many of {@code item} wait in the hive's packages. */
    private static int waitingItem(ApiaryBlockEntity hive, Item item) {
        int count = 0;
        for (int slot = ApiaryInventory.WAITING; slot < ApiaryInventory.ARRIVED; slot++)
            for (ItemStack stack : contents(hive.inventory.getItem(slot)))
                if (stack.is(item))
                    count += stack.getCount();
        return count;
    }

    /** How many of {@code item} the player has, loose or in packages. */
    /** A bee waiting in {@code box} for a player to take its stack, or null. */
    private static List<CourierBee> waitingBees(MinecraftServer server, AABB box) {
        return server.overworld().getEntitiesOfClass(CourierBee.class, box, bee -> bee.path() != null
            && bee.path().has(io.github.soryyyn.sticky.flight.FlightPath.WAITING));
    }

    /** Where the waiting bees hover on the client, across (x, z, to a hundredth: they bob up and down). */
    /**
     * The bees flying to (or hovering for) the client's player, on the client; with {@code near} below 100, only those
     * still flying, within {@code near} blocks of where they end.
     */
    private static List<CourierBee> approachingBees(Minecraft mc, double near) {
        List<CourierBee> bees = new ArrayList<>();
        for (var entity : mc.level.entitiesForRendering())
            if (entity instanceof CourierBee bee && bee.path() != null && bee.path().follow() == mc.player.getId()) {
                float t = bee.path().progress(mc.level.getGameTime(), 0);
                if (near >= 100 || !bee.path().hovering(t) && bee.position().distanceTo(bee.path().end(mc.level)) < near)
                    bees.add(bee);
            }
        return bees;
    }

    private static String hoverSpots(ClientGameTestContext context) {
        return context.computeOnClient(mc -> {
            List<String> spots = new ArrayList<>();
            for (var entity : mc.level.entitiesForRendering())
                if (entity instanceof CourierBee bee && bee.path() != null
                    && bee.path().has(io.github.soryyyn.sticky.flight.FlightPath.WAITING))
                    spots.add(bee.getId() + String.format(java.util.Locale.ROOT, "@%.2f,%.2f", bee.getX(),
                        bee.getZ()));
            spots.sort(null);
            return spots.toString();
        });
    }

    private static CourierBee waitingBee(MinecraftServer server, AABB box) {
        for (CourierBee bee : server.overworld().getEntitiesOfClass(CourierBee.class, box))
            if (bee.path() != null && bee.path().has(io.github.soryyyn.sticky.flight.FlightPath.WAITING))
                return bee;
        return null;
    }

    private static int count(ServerPlayer player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory())
            if (stack.is(item))
                count += stack.getCount();
            else if (PackageItem.isPackage(stack))
                for (ItemStack inside : contents(stack))
                    if (inside.is(item))
                        count += inside.getCount();
        return count;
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

    /**
     * The camera on a flying bee in {@code area} for a few ticks, then a screenshot: from {@code feet}, or (null) close
     * beside the bee, following it.
     */
    private static void beeShot(ClientGameTestContext context, TestServerContext server, AABB area, Vec3 feet,
        String name) {
        for (int i = 0; i < 4; i++) {
            server.runOnServer(s -> {
                List<CourierBee> bees = s.overworld().getEntitiesOfClass(CourierBee.class, area);
                if (bees.isEmpty())
                    return;
                Vec3 bee = bees.getFirst().position().add(0, 0.25, 0);
                look(player(s), feet != null ? feet : bee.add(1.6, -1.9, 1.6), bee);
            });
            context.waitTick();
        }
        context.takeScreenshot(name);
    }

    /** How many of {@code stack} the Buzzer screen's order has. */
    private static int orderOf(BuzzerScreen screen, ItemStack stack) {
        return screen.order().stream().filter(entry -> ItemStack.isSameItemSameComponents(entry.stack, stack))
            .mapToInt(entry -> entry.count).sum();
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
