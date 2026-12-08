package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllDataComponents;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.foundation.item.ItemHelper;
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.belt.StickyUnderside;
import io.github.soryyyn.sticky.belt.scraper.ScraperBlockEntity;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Sequenced assembly on one straight coated belt: three deployers over it put on a cogwheel, a large cogwheel and an
 * iron nugget; items run back underneath and come round again, five times, until each golden sheet is a precision
 * mechanism (or junk). A Belt Scraper under it with a deny-list filter (anything but the unfinished mechanism) takes
 * the finished ones off into a chest. No return belt, no arm, no fifteen deployers.
 */
public class AssemblyLoopClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int BELT_Y = Y + 3;
    private static final BlockPos A = new BlockPos(0, BELT_Y, 0);
    private static final BlockPos B = new BlockPos(6, BELT_Y, 0);
    private static final BlockPos DEPLOYER_MOTOR = A.above(2);
    private static final List<BlockPos> DEPLOYERS = List.of(A.above(2).east(1), A.above(2).east(2), A.above(2).east(3));
    private static final BlockPos SCRAPER = A.east(4).below();
    private static final BlockPos CHEST = SCRAPER.below();
    private static final int SHEETS = 5;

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
            context.waitTicks(10);

            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ServerPlayer player = player(s);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.BELT_CONNECTOR));
                for (BlockPos shaft : List.of(A, B))
                    player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(shaft), Direction.UP, shaft, false)));
                for (BlockPos motor : List.of(A.north(), DEPLOYER_MOTOR))
                    if (level.getBlockEntity(motor) instanceof CreativeMotorBlockEntity creative)
                        creative.generatedSpeed.setValue(128);
            });
            context.waitTicks(20);

            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                // coat it like a player would
                ServerPlayer player = player(s);
                ItemStack bottle = new ItemStack(Items.HONEY_BOTTLE);
                player.setItemInHand(InteractionHand.MAIN_HAND, bottle);
                BlockPos segment = A.east(3);
                level.getBlockState(segment).useItemOn(bottle, level, player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(segment).add(0, 0.4, 0), Direction.UP, segment, false));
                check(StickyBelt.isSticky(level, A) && StickyBelt.isSticky(level, B), "the belt is coated");

                // the top runs from the start (west) past the deployers to the far end (east)
                BeltBlockEntity controller = controller(level);
                if (controller != null && controller.getMovementFacing() != Direction.EAST
                    && level.getBlockEntity(A.north()) instanceof CreativeMotorBlockEntity motor)
                    motor.generatedSpeed.setValue(-motor.generatedSpeed.getValue());

                // each deployer gets its part, the way a funnel would hand it over
                List<Item> parts = List.of(AllItems.COGWHEEL, AllItems.LARGE_COGWHEEL, Items.IRON_NUGGET);
                for (int i = 0; i < DEPLOYERS.size(); i++) {
                    Container hand = ItemHelper.getInventory(level, DEPLOYERS.get(i), Direction.UP);
                    int inserted = hand == null ? 0 : hand.insert(new ItemStack(parts.get(i), 64));
                    check(inserted == 64, "deployer " + (i + 1) + " holds its part: " + inserted);
                    if (level.getBlockEntity(DEPLOYERS.get(i)) instanceof DeployerBlockEntity deployer)
                        check(deployer.mode == DeployerBlockEntity.Mode.USE && deployer.getSpeed() != 0,
                            "deployer " + (i + 1) + " uses its item and turns: " + deployer.mode + " " + deployer.getSpeed());
                }

                // the scraper takes anything that isn't an unfinished mechanism
                level.setBlockAndUpdate(SCRAPER, StickyBlocks.SCRAPER.defaultBlockState());
                ItemStack filter = new ItemStack(AllItems.FILTER);
                filter.set(AllDataComponents.FILTER_ITEMS,
                    ItemContainerContents.fromItems(List.of(new ItemStack(AllItems.INCOMPLETE_PRECISION_MECHANISM))));
                filter.set(AllDataComponents.FILTER_ITEMS_BLACKLIST, true);
                if (level.getBlockEntity(SCRAPER) instanceof ScraperBlockEntity scraper)
                    scraper.filtering().setFilter(filter);
                else
                    check(false, "the scraper has its block entity");
            });
            context.waitTicks(10);
            server.runOnServer(s -> {
                BeltBlockEntity controller = controller(s.overworld());
                check(controller != null && controller.getMovementFacing() == Direction.EAST,
                    "the top runs east: " + (controller == null ? null : controller.getMovementFacing()));
            });

            // golden sheets go on at the start, one at a time
            for (int i = 0; i < SHEETS; i++) {
                context.waitTicks(12);
                waitUntil(context, server, s -> {
                    BeltBlockEntity controller = controller(s.overworld());
                    if (controller == null)
                        return false;
                    for (TransportedItemStack item : controller.getInventory().getTransportedItems())
                        if (item.beltPosition < 1.2f)
                            return false;
                    TransportedItemStack sheet = new TransportedItemStack(new ItemStack(AllItems.GOLDEN_SHEET));
                    sheet.beltPosition = 0.2f;
                    sheet.insertedFrom = Direction.UP;
                    controller.getInventory().addItem(sheet);
                    return true;
                }, 400, "golden sheet " + (i + 1) + " goes on the belt");
            }

            waitUntil(context, server, s -> {
                BeltBlockEntity controller = controller(s.overworld());
                StickyUnderside underside = controller == null ? null : StickyBelt.underside(controller);
                return underside != null && underside.items().stream()
                    .anyMatch(t -> t.stack.is(AllItems.INCOMPLETE_PRECISION_MECHANISM));
            }, 600, "half-built mechanisms ride back underneath");
            // pictures with items on both lanes
            waitUntil(context, server, s -> {
                BeltBlockEntity controller = controller(s.overworld());
                return controller != null && controller.getInventory().getTransportedItems().size() >= 2
                    && StickyBelt.underside(controller).items().size() >= 2;
            }, 600, "items ride on top and underneath at once");
            shotNow(context, server, "assembly_loop", new Vec3(2.6, BELT_Y - 2.1, 2.4), new Vec3(3.2, BELT_Y + 0.1, 0.5));
            shotNow(context, server, "assembly_loop_wide", new Vec3(0.6, BELT_Y + 0.9, 3.4), new Vec3(3.4, BELT_Y + 0.3, 0.5));

            waitUntil(context, server, s -> s.overworld().getBlockEntity(CHEST) instanceof ChestBlockEntity chest
                && total(chest) >= SHEETS, 6000, "every sheet comes off finished, into the chest");

            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                if (!(level.getBlockEntity(CHEST) instanceof ChestBlockEntity chest)) {
                    check(false, "the chest is there");
                    return;
                }
                List<String> contents = new ArrayList<>();
                for (int slot = 0; slot < chest.getContainerSize(); slot++)
                    if (!chest.getItem(slot).isEmpty())
                        contents.add(chest.getItem(slot).toString());
                LOGGER.info("Assembly loop test: chest holds {}", contents);
                check(chest.countItem(AllItems.INCOMPLETE_PRECISION_MECHANISM) == 0,
                    "nothing unfinished got scraped off");
                check(chest.countItem(AllItems.PRECISION_MECHANISM) + chest.countItem(AllItems.GOLDEN_SHEET) <= SHEETS,
                    "no more came out than went in");
                check(chest.countItem(AllItems.PRECISION_MECHANISM) >= 1,
                    "at least one precision mechanism came out: " + chest.countItem(AllItems.PRECISION_MECHANISM));
                if (level.getBlockEntity(DEPLOYERS.getFirst()) instanceof DeployerBlockEntity deployer)
                    check(hand(deployer) == 64 - 5 * SHEETS,
                        "each sheet went round five times (cogwheels used: " + (64 - hand(deployer)) + ")");
                BeltBlockEntity controller = controller(level);
                check(controller != null && controller.getInventory().getTransportedItems().isEmpty()
                    && StickyBelt.underside(controller).items().isEmpty(), "and the belt is empty again");
            });

            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Assembly loop test failed: " + failures);
        LOGGER.info("Assembly loop test passed");
    }

    private static int hand(DeployerBlockEntity deployer) {
        return deployer.getPlayer() == null ? -1 : deployer.getPlayer().cast().getMainHandItem().getCount();
    }

    private static int total(ChestBlockEntity chest) {
        int count = 0;
        for (int slot = 0; slot < chest.getContainerSize(); slot++)
            count += chest.getItem(slot).getCount();
        return count;
    }

    private static List<String> scene() {
        List<String> commands = new ArrayList<>(List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamerule spawn_mobs false", "gamemode creative @a",
            "fill -8 " + Y + " -8 14 " + Y + " 8 minecraft:smooth_stone",
            "fill -8 " + (Y + 1) + " -8 14 " + (Y + 12) + " 8 minecraft:air",
            "kill @e[type=!player]",
            setblock(A, "create:shaft[axis=z]"),
            setblock(B, "create:shaft[axis=z]"),
            setblock(A.north(), "create:creative_motor[facing=south]"),
            setblock(DEPLOYER_MOTOR, "create:creative_motor[facing=east]"),
            setblock(CHEST, "minecraft:chest[facing=north]")));
        for (BlockPos deployer : DEPLOYERS)
            commands.add(setblock(deployer, "create:deployer[facing=down,axis_along_first=true]"));
        return commands;
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static BeltBlockEntity controller(ServerLevel level) {
        return level.getBlockEntity(A) instanceof BeltBlockEntity belt ? belt.getControllerBE() : null;
    }

    private void check(boolean ok, String what) {
        if (ok) {
            LOGGER.info("Assembly loop test: {} ok", what);
        } else {
            LOGGER.error("Assembly loop test: {} FAILED", what);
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

    /** A picture right away: the camera only turns, so items don't move on far. */
    private static void shotNow(ClientGameTestContext context, TestServerContext server, String name, Vec3 feet,
        Vec3 target) {
        server.runOnServer(s -> look(player(s), feet, target));
        context.waitTicks(4);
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
