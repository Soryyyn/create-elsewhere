package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import io.github.soryyyn.sticky.belt.BeltCoat;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Sticky Belts: a honey bottle or slimeball coats a whole belt; a coated belt can't be dyed, and water washes the coat
 * off. Items ride a vertical one up, go over the top onto the block beside it (or into a depot there), and run back
 * down when the shaft turns the other way. On a flat one, items reaching the open end stick underneath and ride back,
 * and a Belt Scraper under it peels them off into the chest behind it. A plain belt next to them for the look.
 */
public class StickyBeltClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    /** Raised two blocks, so a scraper and a chest fit under it. */
    private static final BlockPos FLAT_A = new BlockPos(0, Y1 + 2, 0);
    private static final BlockPos FLAT_B = new BlockPos(4, Y1 + 2, 0);
    private static final BlockPos SCRAPER = FLAT_A.east(2).below();
    private static final BlockPos CHEST = SCRAPER.below();
    private static final BlockPos PLAIN_A = new BlockPos(0, Y1, 3);
    private static final BlockPos PLAIN_B = new BlockPos(4, Y1, 3);
    private static final BlockPos SLOPE_A = new BlockPos(0, Y1, 6);
    private static final BlockPos SLOPE_B = new BlockPos(3, Y1 + 3, 6);
    private static final BlockPos UP_A = new BlockPos(10, Y1, 0);
    private static final BlockPos UP_B = new BlockPos(10, Y1 + 4, 0);
    private static final BlockPos BESIDE_TOP = UP_B.east();
    private static final BlockPos SHORT_A = new BlockPos(14, Y1, 0);
    private static final BlockPos SHORT_B = new BlockPos(16, Y1, 0);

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

            // plain belts, coated by using a honey bottle or a slimeball on any segment
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                place(s, AllItems.BELT_CONNECTOR, FLAT_A, FLAT_B);
                place(s, AllItems.BELT_CONNECTOR, PLAIN_A, PLAIN_B);
                place(s, AllItems.BELT_CONNECTOR, SLOPE_A, SLOPE_B);
                place(s, AllItems.BELT_CONNECTOR, UP_A, UP_B);
                place(s, AllItems.BELT_CONNECTOR, SHORT_A, SHORT_B);
            });
            context.waitTicks(20);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                coat(s, Items.HONEY_BOTTLE, FLAT_A.east(2));
                coat(s, Items.SLIME_BALL, SLOPE_A.east().above());
                coat(s, Items.HONEY_BOTTLE, UP_A.above(2));
                coat(s, Items.SLIME_BALL, SHORT_A);
                check(allCoated(level, FLAT_A, FLAT_B, BeltCoat.HONEY), "a honey bottle coats every segment of the flat belt");
                check(allCoated(level, SLOPE_A, SLOPE_B, BeltCoat.SLIME), "a slimeball coats every segment of the sloped belt");
                check(allCoated(level, UP_A, UP_B, BeltCoat.HONEY), "the vertical belt is coated with honey");
                check(!StickyBelt.isSticky(level, PLAIN_A), "an uncoated belt isn't sticky");
                check(level.getBlockEntity(FLAT_A.east()) instanceof BeltBlockEntity belt && !belt.applyColor(DyeColor.RED)
                    && belt.color.isEmpty(), "a coated belt can't be dyed");
                check(level.getBlockEntity(SHORT_A) instanceof BeltBlockEntity belt && belt.applyColor(null)
                    && !StickyBelt.isSticky(level, SHORT_B), "water washes the coat off the whole belt");

                // in survival, coating uses the item up: the bottle comes back empty
                ServerPlayer player = player(s);
                player.setGameMode(GameType.SURVIVAL);
                ItemStack left = coat(s, Items.HONEY_BOTTLE, SHORT_A);
                check(left.is(Items.GLASS_BOTTLE) && StickyBelt.coat(level.getBlockEntity(SHORT_B)) == BeltCoat.HONEY,
                    "a honey bottle used in survival comes back empty: " + left);
                player.setGameMode(GameType.CREATIVE);
            });
            context.waitTicks(20);
            shot(context, server, "sticky_belt_flat", new Vec3(-2.5, Y1 + 3.5, 9.5), new Vec3(2.5, Y1, 2.5));
            shot(context, server, "sticky_belt_close", new Vec3(1.5, Y1 + 3.6, -2.5), new Vec3(2.5, Y1 + 2, 0.5));

            // items ride the vertical belt up: make it run up, feed iron in at the bottom from the side. Items ride its
            // west face, so at the top they go over to the east, onto the stone beside the top
            server.runOnServer(s -> {
                s.overworld().setBlockAndUpdate(BESIDE_TOP, Blocks.STONE.defaultBlockState());
                runVertical(s.overworld(), Direction.UP);
            });
            context.waitTicks(10);
            server.runOnServer(s -> {
                BeltBlockEntity bottom = belt(s.overworld(), UP_A);
                check(bottom != null && bottom.getMovementFacing() == Direction.UP,
                    "the vertical belt moves items up: " + (bottom == null ? null : bottom.getMovementFacing()));
                DirectBeltInputBehaviour input = BlockEntityBehaviour.get(s.overworld(), UP_A, DirectBeltInputBehaviour.TYPE);
                check(input != null && input.canInsertFromSide(Direction.EAST), "the vertical belt takes items from the side");
                if (input != null) {
                    ItemStack left = input.handleInsertion(new TransportedItemStack(new ItemStack(Items.IRON_INGOT)),
                        Direction.EAST, false);
                    check(left.isEmpty(), "the iron went onto the vertical belt: " + left);
                }
            });
            context.waitTicks(40);
            server.runOnServer(s -> {
                BeltBlockEntity controller = controller(s.overworld(), UP_A);
                TransportedItemStack riding = controller == null || controller.getInventory().getTransportedItems().isEmpty()
                    ? null : controller.getInventory().getTransportedItems().getFirst();
                check(riding != null && riding.beltPosition > 1, "the iron climbs the vertical belt: "
                    + (riding == null ? null : riding.beltPosition));
                if (riding != null) {
                    Vec3 at = BeltHelper.getVectorForOffset(controller, riding.beltPosition);
                    check(at.y > UP_A.getY() + 1 && Math.abs(at.x - (UP_A.getX() + 0.5)) < 0.01,
                        "and is up the belt, not in its first block: " + at);
                }
            });
            shot(context, server, "sticky_belt_vertical", new Vec3(6.5, Y1 + 1.0, -2.5), new Vec3(10, Y1 + 2.5, 0.5));
            waitUntil(context, server, s -> !s.overworld().getEntitiesOfClass(ItemEntity.class,
                    new AABB(BESIDE_TOP.above()), e -> e.getItem().is(Items.IRON_INGOT) && e.onGround()).isEmpty(), 300,
                "the iron goes over the top and lands on the block beside it");
            shot(context, server, "sticky_belt_over", new Vec3(7.5, Y1 + 6.5, -2.5), new Vec3(10.5, Y1 + 4.5, 0.5));

            // a depot there takes them instead
            server.runOnServer(s -> {
                s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(UP_A).inflate(4, 10, 4)).forEach(ItemEntity::discard);
                s.overworld().setBlockAndUpdate(BESIDE_TOP, BuiltInRegistries.BLOCK.getValue(
                    Identifier.fromNamespaceAndPath("create", "depot")).defaultBlockState());
                DirectBeltInputBehaviour input = BlockEntityBehaviour.get(s.overworld(), UP_A, DirectBeltInputBehaviour.TYPE);
                if (input != null)
                    input.handleInsertion(new TransportedItemStack(new ItemStack(Items.COPPER_INGOT)), Direction.EAST, false);
            });
            waitUntil(context, server, s -> s.overworld().getBlockEntity(BESIDE_TOP) instanceof DepotBlockEntity depot
                    && depot.getHeldItem() != null && depot.getHeldItem().stack.is(Items.COPPER_INGOT), 300,
                "a depot beside the top takes the copper");

            // turned the other way, items run down it and stop at the floor
            server.runOnServer(s -> {
                s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(UP_A).inflate(4, 10, 4)).forEach(ItemEntity::discard);
                runVertical(s.overworld(), Direction.DOWN);
            });
            context.waitTicks(10);
            server.runOnServer(s -> {
                DirectBeltInputBehaviour input = BlockEntityBehaviour.get(s.overworld(), UP_B, DirectBeltInputBehaviour.TYPE);
                if (input != null)
                    input.handleInsertion(new TransportedItemStack(new ItemStack(Items.GOLD_INGOT)), Direction.EAST, false);
            });
            waitUntil(context, server, s -> {
                BeltBlockEntity controller = controller(s.overworld(), UP_A);
                return controller != null && !controller.getInventory().getTransportedItems().isEmpty()
                    && controller.getInventory().getTransportedItems().getFirst().stack.is(Items.GOLD_INGOT)
                    && controller.getInventory().getTransportedItems().getFirst().beltPosition < 1;
            }, 300, "gold fed in at the top runs down to the bottom");

            // on the flat belt, items reaching its open end stick underneath and ride back
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.getEntitiesOfClass(ItemEntity.class, new AABB(UP_A).inflate(4, 10, 4)).forEach(ItemEntity::discard);
                BeltBlockEntity controller = controller(level, FLAT_A);
                check(controller != null && controller.getSpeed() != 0, "the flat belt runs");
                if (controller == null)
                    return;
                List<Item> items = List.of(Items.EMERALD, Items.REDSTONE, Items.EMERALD);
                for (int i = 0; i < items.size(); i++)
                    controller.getInventory().addItem(at(controller, FLAT_A.east(i), new ItemStack(items.get(i))));
            });
            waitUntil(context, server, s -> {
                BeltBlockEntity controller = controller(s.overworld(), FLAT_A);
                return controller != null && StickyBelt.underside(controller) != null
                    && !StickyBelt.underside(controller).items().isEmpty();
            }, 300, "items reaching the end of the flat belt stick underneath");
            shot(context, server, "sticky_belt_under", new Vec3(2.5, Y1 + 0.2, -3.5), new Vec3(2.5, Y1 + 2, 0.5));

            // a scraper under it, filtered to emeralds, peels them off into the chest below it; redstone goes by
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.setBlockAndUpdate(CHEST, Blocks.CHEST.defaultBlockState());
                level.setBlockAndUpdate(SCRAPER, StickyBlocks.SCRAPER.defaultBlockState());
                if (level.getBlockEntity(SCRAPER) instanceof ScraperBlockEntity scraper)
                    scraper.filtering().setFilter(new ItemStack(Items.EMERALD));
                else
                    check(false, "the scraper has its block entity");
            });
            waitUntil(context, server, s -> s.overworld().getBlockEntity(CHEST) instanceof ChestBlockEntity chest
                && chest.countItem(Items.EMERALD) == 2, 400, "the scraper peels both emeralds off into the chest");
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                check(level.getBlockEntity(CHEST) instanceof ChestBlockEntity chest && chest.countItem(Items.REDSTONE) == 0,
                    "and leaves the redstone, which its filter doesn't match");
                BeltBlockEntity controller = controller(level, FLAT_A);
                check(controller != null && (controller.getInventory().getTransportedItems().stream()
                        .anyMatch(t -> t.stack.is(Items.REDSTONE))
                        || StickyBelt.underside(controller).items().stream().anyMatch(t -> t.stack.is(Items.REDSTONE))),
                    "the redstone keeps going round the belt");
            });
            shot(context, server, "sticky_belt_scraper", new Vec3(4.5, Y1 + 0.5, -3.5), new Vec3(2.5, Y1 + 1, 0.5));

            // water washes the coat off: what's underneath drops
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                if (level.getBlockEntity(SCRAPER) instanceof ScraperBlockEntity scraper)
                    scraper.filtering().setFilter(ItemStack.EMPTY);
                level.setBlockAndUpdate(SCRAPER, Blocks.AIR.defaultBlockState());
                BeltBlockEntity controller = controller(level, FLAT_A);
                if (controller == null)
                    return;
                StickyUnderside underside = StickyBelt.underside(controller);
                if (underside != null && underside.items().isEmpty())
                    underside.add(at(controller, FLAT_A, new ItemStack(Items.LAPIS_LAZULI)));
                check(controller.applyColor(null) && !StickyBelt.isSticky(controller), "water washes the flat belt");
                check(!level.getEntitiesOfClass(ItemEntity.class, new AABB(FLAT_A).expandTowards(4, -3, 0).inflate(1),
                    e -> !e.getItem().is(Items.EMERALD)).isEmpty(), "and what was stuck underneath drops");
            });

            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Sticky belt test failed: " + failures);
        LOGGER.info("Sticky belt test passed");
    }

    private static List<String> scene() {
        List<String> commands = new ArrayList<>(List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamerule spawn_mobs false", "gamemode creative @a",
            "fill -6 " + Y + " -6 20 " + Y + " 12 minecraft:smooth_stone",
            "fill -6 " + Y1 + " -6 20 " + (Y + 14) + " 12 minecraft:air",
            "kill @e[type=!player]"));
        for (BlockPos[] ends : List.of(new BlockPos[]{FLAT_A, FLAT_B}, new BlockPos[]{PLAIN_A, PLAIN_B},
            new BlockPos[]{SLOPE_A, SLOPE_B}, new BlockPos[]{UP_A, UP_B}, new BlockPos[]{SHORT_A, SHORT_B})) {
            commands.add(setblock(ends[0], "create:shaft[axis=z]"));
            commands.add(setblock(ends[1], "create:shaft[axis=z]"));
            commands.add(setblock(ends[0].north(), "create:creative_motor[facing=south]"));
        }
        return commands;
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static void place(MinecraftServer server, Item item, BlockPos first, BlockPos second) {
        ServerPlayer player = player(server);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        for (BlockPos shaft : List.of(first, second))
            player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(shaft), Direction.UP, shaft, false)));
    }

    /** Uses {@code item} on a belt segment, as a player clicking it would; returns what's left in the hand. */
    private static ItemStack coat(MinecraftServer server, Item item, BlockPos segment) {
        ServerPlayer player = player(server);
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(segment).add(0, 0.4, 0), Direction.UP, segment, false);
        server.overworld().getBlockState(segment).useItemOn(stack, server.overworld(), player, InteractionHand.MAIN_HAND,
            hit);
        return player.getMainHandItem();
    }

    private static boolean allCoated(ServerLevel level, BlockPos from, BlockPos to, BeltCoat coat) {
        int steps = Math.max(Math.abs(to.getX() - from.getX()), Math.abs(to.getY() - from.getY()));
        BlockPos step = new BlockPos(Integer.signum(to.getX() - from.getX()), Integer.signum(to.getY() - from.getY()),
            Integer.signum(to.getZ() - from.getZ()));
        for (int i = 0; i <= steps; i++)
            if (StickyBelt.coat(level.getBlockEntity(from.offset(step.multiply(i)))) != coat)
                return false;
        return true;
    }

    /** A stack set down on a belt's segment at {@code pos}, as if inserted from above. */
    private static TransportedItemStack at(BeltBlockEntity controller, BlockPos pos, ItemStack stack) {
        TransportedItemStack item = new TransportedItemStack(stack);
        BlockPos start = controller.getBlockPos();
        item.beltPosition = Math.abs(pos.getX() - start.getX()) + Math.abs(pos.getY() - start.getY()) + 0.5f;
        item.insertedFrom = Direction.UP;
        return item;
    }

    /** Spins the vertical belt's motor so items go {@code way}. */
    private void runVertical(ServerLevel level, Direction way) {
        if (!(level.getBlockEntity(UP_A.north()) instanceof CreativeMotorBlockEntity motor)) {
            check(false, "no motor under the vertical belt");
            return;
        }
        BeltBlockEntity belt = belt(level, UP_A);
        if (belt == null)
            return;
        if (belt.getSpeed() == 0)
            motor.generatedSpeed.setValue(32);
        if (belt.getMovementFacing() != way)
            motor.generatedSpeed.setValue(-motor.generatedSpeed.getValue());
    }

    private static BeltBlockEntity belt(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BeltBlockEntity belt ? belt : null;
    }

    private static BeltBlockEntity controller(ServerLevel level, BlockPos pos) {
        BeltBlockEntity belt = belt(level, pos);
        return belt == null ? null : belt.getControllerBE();
    }

    private void check(boolean ok, String what) {
        if (ok) {
            LOGGER.info("Sticky belt test: {} ok", what);
        } else {
            LOGGER.error("Sticky belt test: {} FAILED", what);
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
