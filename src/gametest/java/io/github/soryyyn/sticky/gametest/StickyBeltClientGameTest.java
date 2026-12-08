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
import io.github.soryyyn.sticky.belt.StickyBelt;
import io.github.soryyyn.sticky.registry.StickyItems;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Sticky Belts: placed with the Sticky Belt item between two shafts (like a belt connector), every segment is sticky;
 * it can't be dyed, only a Sticky Belt extends it, and breaking it gives a Sticky Belt back. Items ride a vertical one
 * up, go over the top onto the block beside it (or into a depot there), and run back down when the shaft turns the
 * other way. A plain belt next to them for the look.
 */
public class StickyBeltClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos FLAT_A = new BlockPos(0, Y1, 0);
    private static final BlockPos FLAT_B = new BlockPos(4, Y1, 0);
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

            // placed by the item, like a belt connector: click one shaft, then the other
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                place(s, StickyItems.STICKY_BELT, FLAT_A, FLAT_B);
                place(s, AllItems.BELT_CONNECTOR, PLAIN_A, PLAIN_B);
                place(s, StickyItems.STICKY_BELT, SLOPE_A, SLOPE_B);
                place(s, StickyItems.STICKY_BELT, UP_A, UP_B);
                place(s, StickyItems.STICKY_BELT, SHORT_A, SHORT_B);
                check(allSticky(level, FLAT_A, FLAT_B), "every segment of the flat belt is sticky");
                check(allSticky(level, SLOPE_A, SLOPE_B), "every segment of the sloped belt is sticky");
                check(allSticky(level, UP_A, UP_B), "every segment of the vertical belt is sticky");
                check(!StickyBelt.isSticky(level, PLAIN_A), "a belt connector still makes a plain belt");
                check(level.getBlockEntity(FLAT_A.east()) instanceof BeltBlockEntity belt && !belt.applyColor(DyeColor.RED)
                    && belt.color.isEmpty(), "a sticky belt can't be dyed");
            });
            context.waitTicks(20);

            // clicking the belt's end extends it, with a Sticky Belt only (once Create has linked the belt)
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                BlockPos past = FLAT_B.east();
                extend(s, AllItems.BELT_CONNECTOR, FLAT_B);
                check(level.getBlockState(past).isAir(), "a belt connector doesn't extend a sticky belt");
                extend(s, StickyItems.STICKY_BELT, FLAT_B);
                check(StickyBelt.isSticky(level, past), "a Sticky Belt extends it, and the new segment is sticky");
            });
            context.waitTicks(20);
            shot(context, server, "sticky_belt_flat", new Vec3(-2.5, Y1 + 3.5, 9.5), new Vec3(2.5, Y1, 2.5));
            shot(context, server, "sticky_belt_close", new Vec3(1.5, Y1 + 1.6, -2.5), new Vec3(2.5, Y1, 0.5));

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

            // breaking a sticky belt gives a Sticky Belt back
            server.runOnServer(s -> {
                s.overworld().destroyBlock(SHORT_A, true);
            });
            context.waitTicks(5);
            server.runOnServer(s -> {
                List<ItemEntity> drops = s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(SHORT_A).inflate(3));
                check(drops.stream().anyMatch(e -> e.getItem().is(StickyItems.STICKY_BELT)),
                    "breaking a sticky belt drops a Sticky Belt");
                check(drops.stream().noneMatch(e -> e.getItem().is(AllItems.BELT_CONNECTOR)),
                    "and no belt connector");
            });

            server.runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(StickyItems.STICKY_BELT)));
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            shot(context, server, "sticky_belt_item", new Vec3(-2.5, Y1 + 3.5, 9.5), new Vec3(2.5, Y1, 2.5));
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

    /** Uses {@code item} on the east end of a belt running east, as a player clicking it would. */
    private static void extend(MinecraftServer server, Item item, BlockPos end) {
        ServerPlayer player = player(server);
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(end).add(0.4, 0.3, 0), Direction.UP, end, false);
        server.overworld().getBlockState(end).useItemOn(stack, server.overworld(), player, InteractionHand.MAIN_HAND, hit);
    }

    private static boolean allSticky(ServerLevel level, BlockPos from, BlockPos to) {
        int steps = Math.max(Math.abs(to.getX() - from.getX()), Math.abs(to.getY() - from.getY()));
        BlockPos step = new BlockPos(Integer.signum(to.getX() - from.getX()), Integer.signum(to.getY() - from.getY()),
            Integer.signum(to.getZ() - from.getZ()));
        for (int i = 0; i <= steps; i++)
            if (!StickyBelt.isSticky(level, from.offset(step.multiply(i))))
                return false;
        return true;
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
