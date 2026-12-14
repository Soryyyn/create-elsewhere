package io.github.soryyyn.elsewhere.gametest;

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
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.client.droneport.DroneportScreen;
import io.github.soryyyn.elsewhere.client.buzzer.BuzzerScreen;
import io.github.soryyyn.elsewhere.client.ticker.DeliverToMe;
import io.github.soryyyn.elsewhere.flight.DroneFlights;
import io.github.soryyyn.elsewhere.flight.DroneRoutes;
import io.github.soryyyn.elsewhere.flight.WaxDrone;
import io.github.soryyyn.elsewhere.droneport.DroneportBlockEntity;
import io.github.soryyyn.elsewhere.droneport.DroneportInventory;
import io.github.soryyyn.elsewhere.droneport.DroneportMenu;
import io.github.soryyyn.elsewhere.droneport.PortDirectory;
import io.github.soryyyn.elsewhere.droneport.PortModule;
import io.github.soryyyn.elsewhere.buzzer.BuzzerItem;
import io.github.soryyyn.elsewhere.buzzer.LinkedPort;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.honey.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.ticker.PortEta;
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
 * The Droneport end to end: Wax Drones and modules go in (and show on the port), wax goes in, the screen names
 * the port, and drones fly one stack each: to another port (a package bigger than the drones waits for them), back home
 * when that port is full, to the player (with Compass Module), into the Nether (with Blaze Module). Then the
 * stock ticker's "@" button, the Buzzer, a redstone requester, a pickup from a far packager, redstone closing a
 * port, goggles, the screen with everything in it and breaking a port. Screenshots along the way.
 */
public class DroneportClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos MAIN = new BlockPos(0, Y1, 0);
    private static final BlockPos STORAGE = new BlockPos(20, Y1, 0);
    private static final BlockPos NETHER = new BlockPos(4000, 100, 4000);
    private static final BlockPos CHEST = new BlockPos(2, Y1, 10);
    private static final BlockPos PACKAGER = CHEST.east();
    private static final BlockPos SHOP_PORT = PACKAGER.east();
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
                DroneportBlockEntity main = port(s, MAIN);
                check(main != null && main.drones() == 0 && main.wax().millibuckets() == 0
                    && main.wax().capacityMillibuckets() == DroneportBlockEntity.WAX_MB, "a new port is empty");
            });

            // in survival: drones move in (4 at most), wax from a bottle, each module fits its slot once and shows
            server.runOnServer(s -> {
                player(s).setGameMode(GameType.SURVIVAL);
                ItemStack drones = new ItemStack(ElsewhereItems.WAX_DRONE, 6);
                InteractionResult last = InteractionResult.PASS;
                for (int i = 0; i < 5; i++)
                    last = use(s, STORAGE, drones, Direction.UP);
                check(port(s, STORAGE).drones() == 4 && drones.getCount() == 2 && !last.consumesAction(),
                    "4 drones move in, the 5th doesn't: home " + port(s, STORAGE).drones() + ", left " + drones.getCount());
                ItemStack two = new ItemStack(ElsewhereItems.WAX_DRONE, 2);
                use(s, MAIN, two, Direction.UP);
                use(s, MAIN, two, Direction.UP);
                check(port(s, MAIN).drones() == 2 && two.isEmpty(), "2 drones move into the main port");

                use(s, MAIN, new ItemStack(ElsewhereFluids.MOLTEN_WAX_BUCKET), Direction.UP);
                check(port(s, MAIN).wax().millibuckets() == 1000, "wax bucket: " + port(s, MAIN).wax().millibuckets());
                check(player(s).getMainHandItem().is(Items.BUCKET), "wax bucket comes back empty");
                use(s, MAIN, new ItemStack(Items.HONEY_BOTTLE), Direction.UP);
                check(port(s, MAIN).wax().millibuckets() == 1000, "honey doesn't go in: " + port(s, MAIN).wax().millibuckets());

                for (PortModule module : PortModule.values()) {
                    ItemStack item = new ItemStack(module.item());
                    InteractionResult fitted = use(s, STORAGE, item, Direction.UP);
                    check(fitted.consumesAction() && item.isEmpty() && port(s, STORAGE).has(module)
                        && s.overworld().getBlockState(STORAGE).getValue(module.property()),
                        module + " fits and shows on the port");
                    ItemStack again = new ItemStack(module.item());
                    use(s, STORAGE, again, Direction.UP);
                    check(again.getCount() == 1, module + " fits only once");
                }
                // a named name tag names a port
                ItemStack tag = new ItemStack(Items.NAME_TAG);
                tag.set(DataComponents.CUSTOM_NAME, Component.literal("Storage"));
                use(s, STORAGE, tag, Direction.UP);
                check("Storage".equals(port(s, STORAGE).ownAddress()), "name tag names the port");
                player(s).setGameMode(GameType.CREATIVE);
                player(s).getInventory().clearContent();
            });
            shot(context, server, "port_modules", new Vec3(22.6, Y1, 3.1), new Vec3(20.5, Y1 + 0.7, 0.5));

            // the screen: an empty hand opens it, the address typed in names the port
            // (within reach: the menu closes when the player is too far from the port)
            server.runOnServer(s -> {
                look(player(s), new Vec3(0.5, Y1, 3.5), new Vec3(0.5, Y1 + 0.5, 0.5));
                use(s, MAIN, ItemStack.EMPTY, Direction.UP);
            });
            waitUntilClient(context, mc -> mc.gui.screen() instanceof DroneportScreen, 20, "an empty hand opens the screen");
            boolean typed = context.computeOnClient(mc -> {
                if (!(mc.gui.screen() instanceof DroneportScreen screen))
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
            waitUntil(context, server, s -> "Main".equals(port(s, MAIN).ownAddress()), 20,
                "the address typed in the screen names the port");

            // port to port: 4 stacks, 2 drones: each drone takes one stack, the rest waits for them
            server.runOnServer(s -> {
                DroneportBlockEntity main = port(s, MAIN);
                main.wax().fill(4000);
                check(PortDirectory.get(s).find("Storage", main.globalPos()).isPresent(), "directory finds Storage");
                List<ItemStack> stacks = new ArrayList<>();
                for (int i = 0; i < 4; i++)
                    stacks.add(new ItemStack(Items.COBBLESTONE, 64));
                main.inventory.wait(box(stacks, "Storage"));
            });
            server.runOnServer(s -> look(player(s), new Vec3(-7, Y + 4, 14), new Vec3(1, Y + 7, 1)));
            waitUntil(context, server, s -> DroneFlights.get(s).size() == 2, 40, "two drones leave");
            context.waitTicks(10);
            server.runOnServer(s -> {
                DroneportBlockEntity main = port(s, MAIN);
                List<WaxDrone> drones = s.overworld().getEntitiesOfClass(WaxDrone.class, new AABB(MAIN).inflate(20));
                check(drones.size() == 2, "two Wax Drones taking off: " + drones.size());
                check(drones.stream().allMatch(drone -> drone.cargo().is(Items.COBBLESTONE) && drone.cargo().getCount() == 64),
                    "each carries one stack");
                check(main.packagesWaiting() == 1 && waiting(main) == 2, "the other 2 stacks wait: " + waiting(main));
                int cost = DroneRoutes.resolve(s.overworld(), main, "Storage").trip(Level.OVERWORLD, main.launchPoint())
                    .waxMb(1);
                check(main.wax().millibuckets() == 4000 - 2 * cost, "wax paid, " + cost + " mB a drone: "
                    + main.wax().millibuckets());
                check(main.drones() == 0, "both drones out: home " + main.drones());
            });
            context.takeScreenshot("takeoff");
            server.runOnServer(s -> look(player(s), new Vec3(17.2, Y + 3.5, 4.2), new Vec3(20.5, Y + 5, 0.5)));
            context.waitTicks(16);
            context.takeScreenshot("carry");
            waitUntil(context, server, s -> arrived(port(s, STORAGE), Items.COBBLESTONE) == 128, 200,
                "the first two stacks arrive at Storage");
            waitUntil(context, server, s -> port(s, MAIN).drones() == 2, 200, "both drones fly home");
            server.runOnServer(s -> check(port(s, MAIN).readyDrones() == 0, "drones home rest before flying again"));
            waitUntil(context, server, s -> arrived(port(s, STORAGE), Items.COBBLESTONE) == 256, 520,
                "the rest follows once the drones rested");
            server.runOnServer(s -> check(port(s, MAIN).packagesWaiting() == 0, "nothing left waiting"));
            waitUntil(context, server, s -> port(s, MAIN).readyDrones() == 2, 400, "drones home and rested");

            // a full port: the drone takes the stack home, and it goes again later
            server.runOnServer(s -> {
                DroneportBlockEntity storage = port(s, STORAGE);
                for (int slot = DroneportInventory.ARRIVED; slot < DroneportInventory.SIZE; slot++)
                    if (storage.inventory.getItem(slot).isEmpty())
                        storage.inventory.setItem(slot, new ItemStack(Items.DIRT, 64));
                port(s, MAIN).inventory.wait(box(List.of(new ItemStack(Items.APPLE, 5)), "Storage"));
            });
            waitUntil(context, server, s -> DroneFlights.get(s).size() == 1, 40, "a drone leaves for the full port");
            waitUntil(context, server, s -> DroneFlights.get(s).size() == 0 && port(s, MAIN).packagesWaiting() == 1, 400,
                "the drone brings the stack back home");
            server.runOnServer(s -> {
                check(waitingItem(port(s, MAIN), Items.APPLE) == 5, "the apples wait at home again, addressed as before");
                DroneportBlockEntity storage = port(s, STORAGE);
                for (int slot = DroneportInventory.ARRIVED; slot < DroneportInventory.SIZE; slot++)
                    storage.inventory.setItem(slot, ItemStack.EMPTY);
            });
            waitUntil(context, server, s -> arrived(port(s, STORAGE), Items.APPLE) == 5, 600,
                "once there is room, they go again");
            waitUntil(context, server, s -> DroneFlights.get(s).size() == 0, 200, "the drone is back home");

            // to the player: not without Compass Module
            server.runOnServer(s -> {
                look(player(s), new Vec3(10.5, Y1, 12.5), new Vec3(10.5, Y + 12, 6));
                port(s, MAIN).inventory.wait(box(List.of(new ItemStack(Items.DIAMOND, 3)),
                    "@" + player(s).getGameProfile().name()));
            });
            context.waitTicks(40);
            server.runOnServer(s -> {
                check(DroneFlights.get(s).size() == 0 && port(s, MAIN).packagesWaiting() == 1,
                    "no drone flies to a player without Compass Module");
                PortEta.Estimate eta = PortEta.estimate(port(s, MAIN), player(s));
                check(eta.problem() == PortEta.Problem.NO_MODULE && eta.needed() == PortModule.COMPASS_MODULE,
                    "the time shown asks for Compass Module: " + eta);
                use(s, MAIN, new ItemStack(ElsewhereItems.COMPASS_MODULE), Direction.UP);
            });
            waitUntil(context, server, s -> DroneFlights.get(s).size() == 1, 260, "with them, a drone leaves for the player");
            waitUntil(context, server, s -> !s.overworld().getEntitiesOfClass(WaxDrone.class,
                new AABB(new BlockPos(10, Y1, 12)).inflate(3, 5, 3)).isEmpty(), 160, "drone comes down to the player");
            // the drone flies to the player, so the camera stays where the player stands
            droneShot(context, server, new AABB(new BlockPos(10, Y1, 12)).inflate(3, 5, 3), new Vec3(10.5, Y1, 12.5),
                "landing");
            // it waits in front of the player until they take the stack with an empty hand
            AABB atPlayer = new AABB(new BlockPos(10, Y1, 12)).inflate(4, 5, 4);
            waitUntil(context, server, s -> waitingDrone(s, atPlayer) != null, 60, "the drone waits in front of the player");
            context.waitTicks(8);
            context.takeScreenshot("drone_waiting");
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                WaxDrone drone = waitingDrone(s, atPlayer);
                check(count(p, Items.DIAMOND) == 0, "the drone keeps the diamonds until they are taken");
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
                check(drone.mobInteract(p, InteractionHand.MAIN_HAND) == InteractionResult.PASS
                    && count(p, Items.DIAMOND) == 0, "not with something in hand");
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                check(drone.mobInteract(p, InteractionHand.MAIN_HAND).consumesAction(), "the drone takes the click");
                check(count(p, Items.DIAMOND) == 3, "an empty hand takes the diamonds from the drone: "
                    + count(p, Items.DIAMOND));
            });
            waitUntil(context, server, s -> port(s, MAIN).drones() == 2, 160, "drone flies home from the player");

            // two stacks for the player: the drones leave half a second apart, each on its own curve, and wait side by
            // side, not in one spot
            long[] launched = new long[2];
            server.runOnServer(s -> port(s, MAIN).inventory.wait(box(List.of(new ItemStack(Items.LAPIS_LAZULI, 2),
                new ItemStack(Items.REDSTONE, 4)), "@" + player(s).getGameProfile().name())));
            waitUntil(context, server, s -> {
                long now = s.overworld().getGameTime();
                if (DroneFlights.get(s).size() >= 1 && launched[0] == 0)
                    launched[0] = now;
                if (DroneFlights.get(s).size() >= 2 && launched[1] == 0)
                    launched[1] = now;
                return launched[1] != 0;
            }, 120, "both drones leave for the player");
            check(launched[1] - launched[0] >= 8, "the second drone leaves after the first, not with it: "
                + (launched[1] - launched[0]) + " ticks apart");
            context.waitTicks(10);
            // (the test may run without a sound device: the buzz is ticked by hand to see how loud it gets)
            String buzzing = context.computeOnClient(mc -> io.github.soryyyn.elsewhere.client.WaxDroneSound.sounds()
                .stream().filter(sound -> !sound.drone().isRemoved()).map(sound -> {
                    for (int i = 0; i < 20; i++)
                        sound.tick();
                    return String.format(java.util.Locale.ROOT, "%.2f", sound.loudness());
                }).toList().toString());
            check(buzzing.split(",").length == 2 && !buzzing.contains("0.00"),
                "both drones buzz as they fly (volumes): " + buzzing);
            // a glance round as the drones come in (90 degrees away and back) doesn't swing their way in: no jumps
            context.waitFor(mc -> !approachingDrones(mc, 4).isEmpty(), 200);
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
                    for (WaxDrone drone : approachingDrones(mc, 100)) {
                        Vec3 before = lastSeen.put(drone.getId(), drone.position());
                        if (before != null)
                            worstStep[0] = Math.max(worstStep[0], before.distanceTo(drone.position()));
                    }
                });
                context.waitTick();
            }
            check(worstStep[0] < 0.6, "a glance round doesn't swing the drones coming in (biggest step a tick): "
                + String.format(java.util.Locale.ROOT, "%.2f", worstStep[0]));
            AABB twoAtPlayer = new AABB(new BlockPos(10, Y1, 12)).inflate(5, 5, 5);
            waitUntil(context, server, s -> waitingDrones(s, twoAtPlayer).size() == 2, 400, "both drones wait at the player");
            // a drone goes to where the player looked when it came (give or take the glance above): turning while it
            // settles doesn't move its spot (quick: the test's drones wait only 3 seconds)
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
                    if (entity instanceof WaxDrone drone && drone.path() != null
                        && drone.path().has(io.github.soryyyn.elsewhere.flight.FlightPath.WAITING)) {
                        Vec3 spot = io.github.soryyyn.elsewhere.flight.FlightPath.hoverPoint(mc.player, drone.path().slot(),
                            drone.facing());
                        double gap = Math.hypot(drone.getX() - spot.x, drone.getZ() - spot.z);
                        float turned = net.minecraft.util.Mth.wrapDegrees(drone.facing() - cameFacing[0]);
                        if (gap > 0.15 || Math.abs(turned) > 10)
                            off.add(drone.getId() + String.format(java.util.Locale.ROOT, " %.2f off, turned %.1f", gap,
                                turned));
                    }
                return off.toString();
            });
            check(offSpot.equals("[]"), "the drones settle where the player looked when they came: " + offSpot);
            // turning to a drone at the side leaves both where they hover: they don't slip away from the crosshair
            String beforeTurn = hoverSpots(context);
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.teleportTo(s.overworld(), p.getX(), p.getY(), p.getZ(), Set.of(), p.getYRot() + 35, p.getXRot(),
                    true);
            });
            context.waitTicks(8);
            String afterTurn = hoverSpots(context);
            check(beforeTurn.equals(afterTurn) && beforeTurn.contains(","), "the drones hold still as the player turns: "
                + beforeTurn + " -> " + afterTurn);
            context.takeScreenshot("drones_waiting_two");
            server.runOnServer(s -> {
                List<WaxDrone> drones = waitingDrones(s, twoAtPlayer);
                double apart = drones.get(0).position().distanceTo(drones.get(1).position());
                check(apart >= 0.9, "the two drones hover apart: " + String.format(java.util.Locale.ROOT, "%.2f", apart));
                ServerPlayer p = player(s);
                p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                // an empty hand for each: the first stack goes into the hand that took it
                InteractionResult[] results = new InteractionResult[drones.size()];
                for (int i = 0; i < drones.size(); i++) {
                    p.getInventory().setSelectedSlot(8 - i);
                    results[i] = drones.get(i).mobInteract(p, InteractionHand.MAIN_HAND);
                }
                check(count(p, Items.LAPIS_LAZULI) == 2 && count(p, Items.REDSTONE) == 4, "both stacks taken: "
                    + java.util.Arrays.toString(results) + ", lapis " + count(p, Items.LAPIS_LAZULI) + ", redstone "
                    + count(p, Items.REDSTONE) + ", cargo " + drones.stream().map(drone -> drone.cargo().toString()).toList()
                    + ", hand " + p.getMainHandItem());
            });
            waitUntil(context, server, s -> port(s, MAIN).drones() == 2 && DroneFlights.get(s).size() == 0, 200,
                "both drones fly home");
            server.runOnServer(s -> player(s).getInventory().setSelectedSlot(0));

            // into the Nether, to a port nobody is near: not without Blaze Module
            server.runOnServer(s -> {
                ServerLevel nether = s.getLevel(Level.NETHER);
                nether.getChunk(NETHER);
                nether.setBlockAndUpdate(NETHER.below(), Blocks.NETHERRACK.defaultBlockState());
                nether.setBlockAndUpdate(NETHER, ElsewhereBlocks.DRONEPORT.defaultBlockState());
                DroneportBlockEntity far = nether.getBlockEntity(NETHER) instanceof DroneportBlockEntity h ? h : null;
                check(far != null, "nether port placed");
                if (far != null)
                    far.setAddress("Fortress");
                port(s, MAIN).inventory.wait(box(List.of(new ItemStack(Items.GOLD_INGOT, 5)), "Fortress"));
                look(player(s), new Vec3(2.6, Y1 + 0.6, 2.6), new Vec3(0.5, Y1 + 1.4, 0.5));
            });
            context.waitTicks(40);
            server.runOnServer(s -> check(DroneFlights.get(s).size() == 0 && port(s, MAIN).packagesWaiting() == 1,
                "no drone flies to the Nether without Blaze Module: flights " + DroneFlights.get(s).size()));
            server.runOnServer(s -> use(s, MAIN, new ItemStack(ElsewhereItems.BLAZE_MODULE), Direction.UP));
            waitUntil(context, server, s -> DroneFlights.get(s).size() == 1, 260, "with them, a drone leaves for the Nether");
            long[] left = new long[2];
            server.runOnServer(s -> {
                left[0] = DroneFlights.now(s);
                left[1] = DroneFlights.get(s).from(GlobalPos.of(Level.OVERWORLD, MAIN)).getFirst().end() - left[0];
            });
            droneShot(context, server, new AABB(MAIN).inflate(8, 30, 8), null, "drone_close");
            waitUntil(context, server, s -> {
                ServerLevel nether = s.getLevel(Level.NETHER);
                nether.getChunk(NETHER);
                return nether.getBlockEntity(NETHER) instanceof DroneportBlockEntity h && arrived(h, Items.GOLD_INGOT) == 5;
            }, 640, "the gold arrives in the Nether port");
            server.runOnServer(s -> {
                long took = DroneFlights.now(s) - left[0];
                int trip = ElsewhereConfig.NETHER_TICKS;
                check(CrossDimensionClientGameTest.onTime(trip, left[1], took), "Nether trip takes " + trip
                    + " ticks (this drone " + left[1] + "): " + took);
            });

            // ordering to yourself at a stock ticker: the "@" button, what the port lacks, the time, the delivery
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
                level.setBlockAndUpdate(SHOP_PORT, ElsewhereBlocks.DRONEPORT.defaultBlockState());
            });
            context.waitTicks(4);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ((PackagerLinkBlockEntity) level.getBlockEntity(PACKAGER.above())).behaviour.freqId = network;
                ((StockTickerBlockEntity) level.getBlockEntity(TICKER)).getBehaviour(LogisticallyLinkedBehaviour.TYPE).freqId = network;
                port(s, SHOP_PORT).wax().fill(1000);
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
            context.takeScreenshot("ticker_no_drone");
            server.runOnServer(s -> port(s, SHOP_PORT).inventory.putDrone());
            context.waitTicks(30);
            String needs = context.computeOnClient(mc -> DeliverToMe.lastText());
            check(needs.contains("Compass Module"), "screen says the port needs Compass Module: " + needs);
            context.takeScreenshot("ticker_no_module");
            server.runOnServer(s -> fit(port(s, SHOP_PORT), PortModule.COMPASS_MODULE));
            context.waitTicks(30);
            context.takeScreenshot("ticker");
            String eta = context.computeOnClient(mc -> DeliverToMe.lastText());
            check(eta.contains("arrives"), "screen shows when the drone arrives: " + eta);
            context.runOnClient(mc -> mc.gui.setScreen(null));
            server.runOnServer(s -> LogisticsManager.broadcastPackageRequest(network,
                LogisticallyLinkedBehaviour.RequestType.PLAYER,
                PackageOrderWithCrafts.simple(List.of(new BigItemStack(new ItemStack(Items.EMERALD), 5))), null,
                "@" + player(s).getGameProfile().name()));
            // left alone, the drone puts the stack in the player's inventory itself
            waitUntil(context, server, s -> count(player(s), Items.EMERALD) == 5, 300, "ordered emeralds arrive by drone");

            // the Buzzer links ports, shows their network's stock and orders from it
            server.runOnServer(s -> {
                ServerPlayer p = player(s);
                p.getInventory().clearContent();
                port(s, SHOP_PORT).setAddress("Shop");
                port(s, SHOP_PORT).inventory.putDrone();
                ItemStack link = new ItemStack(ElsewhereItems.BUZZER);
                p.setItemInHand(InteractionHand.MAIN_HAND, link);
                for (BlockPos pos : List.of(SHOP_PORT, STORAGE, SHOP_PORT))
                    ElsewhereItems.BUZZER.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
                List<LinkedPort> ports = BuzzerItem.ports(p.getMainHandItem());
                check(ports.size() == 2 && ports.getFirst().pos().pos().equals(SHOP_PORT),
                    "Buzzer links two ports, once each: " + ports);
                check(port(s, SHOP_PORT).network() != null, "port finds its network from the stock link");
                check(port(s, STORAGE).network() == null, "lone port has no network");
                p.getMainHandItem().use(s.overworld(), p, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(20);
            String[] link = context.computeOnClient(mc -> {
                if (!(mc.gui.screen() instanceof BuzzerScreen screen) || screen.state() == null)
                    return new String[] {"no screen", "", ""};
                screen.showTab(BuzzerScreen.ORDER);
                screen.changeOrder(new ItemStack(Items.EMERALD), 3);
                return new String[] {screen.ports().stream().map(h -> h.name() + ":" + h.network()).toList().toString(),
                    screen.shown().stream().map(e -> e.stack().getItem() + " " + e.orderable()).toList().toString(),
                    screen.etaText()};
            });
            check("[Shop:0, Storage:-1]".equals(link[0]), "Buzzer screen knows both ports, the Shop's network: "
                + link[0]);
            check(link[1].toLowerCase(java.util.Locale.ROOT).contains("emerald"),
                "it lists the stock of all the ports together: " + link[1]);
            check(link[2].contains("arrives"), "it shows when the drone arrives: " + link[2]);
            context.takeScreenshot("buzzer");
            // the drone buzzes and turns toward the mouse as it circles the screen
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
            // the In flight tab: the linked ports' drones out and what they carry
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof BuzzerScreen screen)
                    screen.showTab(BuzzerScreen.FLIGHTS);
            });
            boolean listed = false;
            for (int waited = 0; waited < 100 && !listed; waited += 2) {
                listed = context.computeOnClient(mc -> mc.gui.screen() instanceof BuzzerScreen screen
                    && screen.flights().stream().anyMatch(f -> f.cargo().is(Items.EMERALD) && f.cargo().getCount() == 3
                    && f.port().equals("Shop")));
                if (!listed)
                    context.waitTicks(2);
            }
            check(listed, "the In flight tab lists the Shop drone bringing 3 emeralds");
            context.getInput().setCursorPos(427, 190);
            context.waitTicks(3);
            context.takeScreenshot("buzzer_flights");
            waitUntil(context, server, s -> count(player(s), Items.EMERALD) == 3, 500, "Buzzer order arrives by drone");
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof BuzzerScreen screen)
                    screen.showTab(BuzzerScreen.PORTS);
            });
            context.getInput().setCursorPos(120, 440);
            context.waitTicks(5);
            context.takeScreenshot("buzzer_ports");
            context.getInput().setCursorPos(500, 160);
            context.waitTicks(2);
            context.takeScreenshot("buzzer_ports_tooltip");
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof BuzzerScreen screen)
                    screen.unlink(GlobalPos.of(Level.OVERWORLD, STORAGE));
            });
            context.waitTicks(10);
            server.runOnServer(s -> check(BuzzerItem.ports(player(s).getMainHandItem()).size() == 1,
                "the Ports tab unlinks a port from afar: " + BuzzerItem.ports(player(s).getMainHandItem())));
            int stillLinked = context.computeOnClient(mc -> mc.gui.screen() instanceof BuzzerScreen screen
                ? screen.ports().size() : -1);
            check(stillLinked == 1, "the screen stays open with the other port: " + stillLinked);
            context.runOnClient(mc -> {
                if (mc.gui.screen() instanceof BuzzerScreen screen)
                    screen.showTab(BuzzerScreen.ORDER);
                mc.gui.setScreen(null);
            });

            // worker drones on a schedule: a redstone requester sends a fixed order to a port on each pulse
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
            waitUntil(context, server, s -> arrived(port(s, STORAGE), Items.EMERALD) > 0, 600,
                "redstone requester's order flies to the Storage port");

            // stock at a packager no port is next to: a drone flies there to pick it up, then on to the player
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
            // up to 10 s: the port's drones may still rest from the last order
            waitUntil(context, server, s -> DroneFlights.get(s).fetching(GlobalPos.of(Level.OVERWORLD, farPackager)) > 0,
                260, "a drone flies to the far packager to pick up");
            context.takeScreenshot("pickup");
            waitUntil(context, server, s -> count(player(s), Items.DIAMOND) == 4, 700,
                "the picked up diamonds reach the player");

            // redstone power closes a port to what drones bring
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(STORAGE.east(), Blocks.REDSTONE_BLOCK.defaultBlockState()));
            waitUntil(context, server, s -> PortDirectory.get(s).find("Storage", port(s, MAIN).globalPos()).isEmpty(), 60,
                "a powered port takes no packages");
            server.runOnServer(s -> s.overworld().removeBlock(STORAGE.east(), false));
            waitUntil(context, server, s -> PortDirectory.get(s).find("Storage", port(s, MAIN).globalPos()).isPresent(), 60,
                "unpowered, it takes them again");

            // a block on the hatch: the port takes nothing and sends nothing, and says why
            server.runOnServer(s -> s.overworld().setBlockAndUpdate(STORAGE.above(), Blocks.STONE.defaultBlockState()));
            waitUntil(context, server, s -> PortDirectory.get(s).find("Storage", port(s, MAIN).globalPos()).isEmpty(), 60,
                "a port with a block on its hatch takes no packages");
            server.runOnServer(s -> {
                s.overworld().removeBlock(STORAGE.above(), false);
                s.overworld().setBlockAndUpdate(MAIN.above(), Blocks.STONE.defaultBlockState());
            });
            waitUntil(context, server, s -> port(s, MAIN).hatchBlocked()
                && PortDirectory.get(s).find("Storage", port(s, MAIN).globalPos()).isPresent(), 60,
                "the block moves to the main port's hatch");
            server.runOnServer(s -> port(s, MAIN).inventory.wait(box(List.of(new ItemStack(Items.STICK)), "Storage")));
            context.waitTicks(40);
            server.runOnServer(s -> {
                check(DroneFlights.get(s).size() == 0 && port(s, MAIN).packagesWaiting() == 1,
                    "no drone leaves through a blocked hatch");
                PortEta.Estimate blocked = PortEta.estimate(port(s, MAIN), player(s));
                check(blocked.problem() == PortEta.Problem.HATCH_BLOCKED, "the time shown names the blocked hatch: " + blocked);
            });
            waitUntilClient(context, mc -> gogglesOn(mc, MAIN).stream().anyMatch(l -> l.contains("a block on the hatch")),
                40, "goggles say a block is on the hatch");
            server.runOnServer(s -> s.overworld().removeBlock(MAIN.above(), false));
            waitUntil(context, server, s -> DroneFlights.get(s).size() == 1, 100, "the hatch clear, the drone leaves");
            waitUntil(context, server, s -> DroneFlights.get(s).size() == 0 && arrived(port(s, STORAGE), Items.STICK) == 1,
                600, "the stick reaches Storage and the drone is home");

            // goggles on the main port: drones, wax, modules
            List<String> goggles = context.computeOnClient(mc -> gogglesOn(mc, MAIN));
            check(goggles.stream().anyMatch(l -> l.contains("Drones home:"))
                && goggles.stream().anyMatch(l -> l.contains("Wax:"))
                && goggles.stream().anyMatch(l -> l.contains("Compass Module")), "goggles on the port " + goggles);

            // the screen with everything in it: drones, modules, wax, a package waiting, what arrived
            server.runOnServer(s -> {
                DroneportBlockEntity storage = port(s, STORAGE);
                storage.wax().fill(2600);
                storage.inventory.wait(box(List.of(new ItemStack(Items.IRON_INGOT, 16)), "Nowhere"));
                storage.inventory.arrive(new ItemStack(Items.OAK_LOG, 48));
                look(player(s), new Vec3(20.5, Y1, 3.5), new Vec3(20.5, Y1 + 0.5, 0.5));
                player(s).openMenu(storage);
            });
            waitUntilClient(context, mc -> mc.gui.screen() instanceof DroneportScreen, 20, "the Storage screen opens");
            context.getInput().setCursorPos(10, 10);
            context.waitTicks(10);
            String slots = context.computeOnClient(mc -> {
                if (!(mc.player.containerMenu instanceof DroneportMenu menu))
                    return "no menu";
                int drones = 0, modules = 0;
                for (int slot = DroneportInventory.DRONES; slot < DroneportInventory.WAITING; slot++)
                    if (menu.getSlot(slot).getItem().is(ElsewhereItems.WAX_DRONE))
                        drones++;
                    else if (!menu.getSlot(slot).getItem().isEmpty())
                        modules++;
                return drones + " drones, " + modules + " modules, " + menu.waxMb() + " mB";
            });
            check(slots.equals("4 drones, 3 modules, 2600 mB"), "the screen shows the port: " + slots);
            context.takeScreenshot("droneport_screen");
            context.runOnClient(mc -> mc.player.closeContainer());

            // breaking a port drops its drones, modules and packages
            server.runOnServer(s -> {
                port(s, MAIN).inventory.wait(box(List.of(new ItemStack(Items.APPLE)), "Nowhere"));
                s.overworld().destroyBlock(MAIN, false);
            });
            context.waitTicks(4);
            server.runOnServer(s -> {
                List<ItemEntity> drops = s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(MAIN).inflate(3));
                // packages drop as Create's package entities, not item entities
                int boxes = s.overworld().getEntitiesOfClass(PackageEntity.class, new AABB(MAIN).inflate(3)).size();
                check(drops.stream().anyMatch(e -> e.getItem().is(ElsewhereItems.WAX_DRONE))
                    && drops.stream().anyMatch(e -> e.getItem().is(ElsewhereItems.COMPASS_MODULE)) && boxes == 1,
                    "breaking the port drops what it held: " + drops.stream().map(e -> e.getItem().toString()).toList()
                    + ", packages " + boxes);
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Port test failed: " + failures);
        LOGGER.info("Port test passed");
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

    /** The goggle lines of the port at {@code pos}, as the client shows them. */
    private static List<String> gogglesOn(Minecraft mc, BlockPos pos) {
        List<Component> lines = new ArrayList<>();
        if (com.zurrtum.create.api.behaviour.BlockEntityBehaviour.get(mc.level, pos,
            com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour.TYPE)
            instanceof com.zurrtum.create.client.api.goggles.IHaveGoggleInformation info)
            info.addToGoggleTooltip(lines, false);
        return lines.stream().map(Component::getString).toList();
    }

    private static List<String> scene() {
        return List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -6 " + Y + " -6 30 " + Y + " 20 minecraft:smooth_stone",
            "fill -6 " + Y1 + " -6 30 " + (Y + 16) + " 20 minecraft:air",
            "setblock " + MAIN.getX() + " " + MAIN.getY() + " " + MAIN.getZ() + " create_elsewhere:droneport",
            "setblock " + STORAGE.getX() + " " + STORAGE.getY() + " " + STORAGE.getZ() + " create_elsewhere:droneport",
            "tp @a 5 " + Y1 + " 10");
    }

    private static ItemStack box(List<ItemStack> stacks, String address) {
        ItemStack box = PackageItem.containing(stacks);
        PackageItem.addAddress(box, address);
        return box;
    }

    private static void fit(DroneportBlockEntity port, PortModule module) {
        port.inventory.setItem(DroneportInventory.slotOf(module), new ItemStack(module.item()));
    }

    /** How many of {@code item} are in the port's arrived slots. */
    private static int arrived(DroneportBlockEntity port, Item item) {
        int count = 0;
        for (int slot = DroneportInventory.ARRIVED; slot < DroneportInventory.SIZE; slot++)
            if (port.inventory.getItem(slot).is(item))
                count += port.inventory.getItem(slot).getCount();
        return count;
    }

    /** How many stacks wait in the port's packages. */
    private static int waiting(DroneportBlockEntity port) {
        int stacks = 0;
        for (int slot = DroneportInventory.WAITING; slot < DroneportInventory.ARRIVED; slot++)
            stacks += contents(port.inventory.getItem(slot)).size();
        return stacks;
    }

    /** How many of {@code item} wait in the port's packages. */
    private static int waitingItem(DroneportBlockEntity port, Item item) {
        int count = 0;
        for (int slot = DroneportInventory.WAITING; slot < DroneportInventory.ARRIVED; slot++)
            for (ItemStack stack : contents(port.inventory.getItem(slot)))
                if (stack.is(item))
                    count += stack.getCount();
        return count;
    }

    /** How many of {@code item} the player has, loose or in packages. */
    /** A drone waiting in {@code box} for a player to take its stack, or null. */
    private static List<WaxDrone> waitingDrones(MinecraftServer server, AABB box) {
        return server.overworld().getEntitiesOfClass(WaxDrone.class, box, drone -> drone.path() != null
            && drone.path().has(io.github.soryyyn.elsewhere.flight.FlightPath.WAITING));
    }

    /** Where the waiting drones hover on the client, across (x, z, to a hundredth: they bob up and down). */
    /**
     * The drones flying to (or hovering for) the client's player, on the client; with {@code near} below 100, only those
     * still flying, within {@code near} blocks of where they end.
     */
    private static List<WaxDrone> approachingDrones(Minecraft mc, double near) {
        List<WaxDrone> drones = new ArrayList<>();
        for (var entity : mc.level.entitiesForRendering())
            if (entity instanceof WaxDrone drone && drone.path() != null && drone.path().follow() == mc.player.getId()) {
                float t = drone.path().progress(mc.level.getGameTime(), 0);
                if (near >= 100 || !drone.path().hovering(t) && drone.position().distanceTo(drone.path().end(mc.level)) < near)
                    drones.add(drone);
            }
        return drones;
    }

    private static String hoverSpots(ClientGameTestContext context) {
        return context.computeOnClient(mc -> {
            List<String> spots = new ArrayList<>();
            for (var entity : mc.level.entitiesForRendering())
                if (entity instanceof WaxDrone drone && drone.path() != null
                    && drone.path().has(io.github.soryyyn.elsewhere.flight.FlightPath.WAITING))
                    spots.add(drone.getId() + String.format(java.util.Locale.ROOT, "@%.2f,%.2f", drone.getX(),
                        drone.getZ()));
            spots.sort(null);
            return spots.toString();
        });
    }

    private static WaxDrone waitingDrone(MinecraftServer server, AABB box) {
        for (WaxDrone drone : server.overworld().getEntitiesOfClass(WaxDrone.class, box))
            if (drone.path() != null && drone.path().has(io.github.soryyyn.elsewhere.flight.FlightPath.WAITING))
                return drone;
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

    private static DroneportBlockEntity port(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockEntity(pos) instanceof DroneportBlockEntity port ? port : null;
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
     * The camera on a flying drone in {@code area} for a few ticks, then a screenshot: from {@code feet}, or (null) close
     * beside the drone, following it.
     */
    private static void droneShot(ClientGameTestContext context, TestServerContext server, AABB area, Vec3 feet,
        String name) {
        for (int i = 0; i < 4; i++) {
            server.runOnServer(s -> {
                List<WaxDrone> drones = s.overworld().getEntitiesOfClass(WaxDrone.class, area);
                if (drones.isEmpty())
                    return;
                Vec3 drone = drones.getFirst().position().add(0, 0.25, 0);
                look(player(s), feet != null ? feet : drone.add(1.6, -1.9, 1.6), drone);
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
