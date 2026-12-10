package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.base.RotatedPillarKineticBlock;
import io.github.soryyyn.sticky.coil.CoilCouplingBlock;
import io.github.soryyyn.sticky.coil.CoilCouplingBlockEntity;
import io.github.soryyyn.sticky.coil.CoilShaftCable;
import io.github.soryyyn.sticky.coil.CoilShaftItem;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Coil Shaft: placed with the item between two shaft ends, it turns the far shaft at the same speed (round a bend
 * up, and round a U-turn, where the far shaft turns the other way along its axis). Too far, in the way or not a free
 * shaft end and it isn't placed. A wrench takes it down and gives the items back; breaking an end drops them.
 */
public class CoilShaftClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    /** Up and across: a shaft's east end to the bottom end of an upright shaft, with another shaft on top of it. */
    private static final BlockPos BEND_A = new BlockPos(3, Y1, 4), BEND_B = new BlockPos(10, Y1 + 3, 8);
    /** A U-turn: two shafts side by side, both east ends. */
    private static final BlockPos TURN_A = new BlockPos(3, Y1, 12), TURN_B = new BlockPos(3, Y1, 15);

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
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "gamemode survival @a", "tp @a 12 " + (Y + 3) + " 10"))
                server.runCommand(command);
            context.waitTicks(20);
            for (String command : List.of(
                "fill -2 " + (Y - 1) + " -2 40 " + Y + " 20 minecraft:smooth_stone",
                "fill -2 " + Y1 + " -2 40 " + (Y + 8) + " 20 minecraft:air",
                setblock(BEND_A.west(), "create:creative_motor[facing=east]"),
                setblock(BEND_A, "create:shaft[axis=x]"),
                setblock(BEND_B, "create:shaft[axis=y]"),
                setblock(BEND_B.above(), "create:shaft[axis=y]"),
                setblock(TURN_A.west(), "create:creative_motor[facing=east]"),
                setblock(TURN_A, "create:shaft[axis=x]"),
                setblock(TURN_B, "create:shaft[axis=x]"),
                setblock(TURN_B.west(), "create:shaft[axis=x]"),
                // too far apart: 17 blocks
                setblock(new BlockPos(16, Y1, 2), "create:shaft[axis=x]"),
                setblock(new BlockPos(34, Y1, 2), "create:shaft[axis=x]"),
                // a block in the way
                setblock(new BlockPos(16, Y1, 6), "create:shaft[axis=x]"),
                setblock(new BlockPos(24, Y1, 6), "create:shaft[axis=x]"),
                setblock(new BlockPos(20, Y1, 6), "minecraft:stone")))
                server.runCommand(command);
            context.waitTicks(5);

            int bendItems = CoilShaftCable.between(BEND_A, Direction.EAST, BEND_B, Direction.DOWN).items();
            int turnItems = CoilShaftCable.between(TURN_A, Direction.EAST, TURN_B, Direction.EAST).items();
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                ItemStack stack = new ItemStack(StickyItems.COIL_SHAFT, 16);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                check(s.getRecipeManager().byKey(recipe("crafting/coil_shaft")).isPresent()
                    && s.getRecipeManager().byKey(recipe("filling/coil_shaft")).isPresent(), "both recipes load");

                // not a free shaft end: the side of a shaft
                check(!use(player, BEND_A, Direction.NORTH) && CoilShaftItem.firstEnd(stack) == null,
                    "the side of a shaft is no shaft end");
                // the motor is on the west end: not free either
                check(!use(player, BEND_A, Direction.WEST), "a shaft end with a motor on it is not free");

                check(use(player, BEND_A, Direction.EAST) && CoilShaftItem.firstEnd(stack) != null,
                    "the first end is picked");
                check(use(player, BEND_B, Direction.DOWN), "the second end joins them");
                check(coupling(s, BEND_A, Direction.EAST) && coupling(s, BEND_B, Direction.DOWN),
                    "both shafts turned into couplings");
                check(stack.getCount() == 16 - bendItems, "it took " + bendItems + " Coil Shafts for "
                    + String.format("%.1f", CoilShaftCable.between(BEND_A, Direction.EAST, BEND_B, Direction.DOWN)
                    .length()) + " blocks of cable, " + stack.getCount() + " left");
                check(CoilShaftItem.firstEnd(stack) == null, "the item forgot the first end");

                use(player, TURN_A, Direction.EAST);
                check(use(player, TURN_B, Direction.EAST), "a U-turn joins two shafts side by side");

                int before = stack.getCount();
                use(player, new BlockPos(16, Y1, 2), Direction.EAST);
                check(!use(player, new BlockPos(34, Y1, 2), Direction.WEST)
                    && s.overworld().getBlockState(new BlockPos(16, Y1, 2)).is(AllBlocks.SHAFT),
                    "17 blocks apart is too far");
                player.setShiftKeyDown(true);
                use(player, new BlockPos(16, Y1, 2), Direction.EAST);
                player.setShiftKeyDown(false);
                check(CoilShaftItem.firstEnd(stack) == null, "sneak-use forgets the first end");
                use(player, new BlockPos(16, Y1, 6), Direction.EAST);
                check(!use(player, new BlockPos(24, Y1, 6), Direction.WEST)
                    && s.overworld().getBlockState(new BlockPos(24, Y1, 6)).is(AllBlocks.SHAFT),
                    "a block in the way stops it");
                check(stack.getCount() == before, "failed tries cost nothing");
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            });
            context.waitTicks(20);

            server.runOnServer(s -> {
                float bendA = speed(s, BEND_A), bendB = speed(s, BEND_B), top = speed(s, BEND_B.above());
                check(bendA != 0 && bendB == bendA && top == bendB, "round the bend the shafts turn alike: "
                    + bendA + " -> " + bendB + " -> " + top);
                float turnA = speed(s, TURN_A), turnB = speed(s, TURN_B), behind = speed(s, TURN_B.west());
                check(turnA != 0 && turnB == -turnA && behind == turnB, "round a U-turn the far shaft turns back: "
                    + turnA + " -> " + turnB + " -> " + behind);
                check(s.overworld().getBlockEntity(BEND_A) instanceof KineticBlockEntity kinetic
                    && kinetic.calculateStressApplied() > 0, "it costs a little stress");
            });

            // the pictures: the cable over the bend and the U-turn, and the preview of the next one
            server.runOnServer(s -> look(player(s), new Vec3(1.5, Y1 + 3.5, 18.5), new Vec3(6.5, Y1 + 1.2, 9.5)));
            context.waitTicks(20);
            context.takeScreenshot("coil_shaft");
            server.runOnServer(s -> look(player(s), new Vec3(13.5, Y1 + 1.8, 1.0), new Vec3(8.0, Y1 + 1.5, 6.5)));
            context.waitTicks(10);
            context.takeScreenshot("coil_shaft_bend");
            // a film of it turning: 3 s, a frame a tick
            for (int frame = 0; frame < 60; frame++) {
                context.takeScreenshot(String.format("coil_film_%03d", frame));
                context.waitTick();
            }
            server.runCommand(setblock(new BlockPos(16, Y1, 10), "create:shaft[axis=x]"));
            server.runCommand(setblock(new BlockPos(23, Y1 + 2, 12), "create:shaft[axis=z]"));
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                ItemStack stack = new ItemStack(StickyItems.COIL_SHAFT, 4);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                use(player, new BlockPos(16, Y1, 10), Direction.EAST);
                look(player, new Vec3(21.0, Y1 + 0.6, 16.0), new Vec3(23.5, Y1 + 2.5, 13.0));
            });
            context.waitTicks(10);
            context.takeScreenshot("coil_shaft_preview");

            // a wrench on the U-turn takes it down and gives the items back
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.WRENCH));
                int had = count(player);
                use(player, TURN_B, Direction.UP);
                check(shaft(s, TURN_A, Direction.Axis.X) && shaft(s, TURN_B, Direction.Axis.X),
                    "wrenched, both ends are shafts again");
                check(count(player) - had == turnItems, "the wrench gave " + (count(player) - had) + " of "
                    + turnItems + " Coil Shafts back");
                // breaking an end drops the cable there, and the other end turns back into a shaft
                s.overworld().destroyBlock(BEND_B, true, player);
            });
            context.waitTicks(5);
            server.runOnServer(s -> {
                check(shaft(s, BEND_A, Direction.Axis.X), "broken at one end, the other is a shaft again");
                List<ItemEntity> drops = s.overworld().getEntitiesOfClass(ItemEntity.class,
                    new AABB(BEND_B).inflate(2));
                int cable = drops.stream().filter(e -> e.getItem().is(StickyItems.COIL_SHAFT))
                    .mapToInt(e -> e.getItem().getCount()).sum();
                int shafts = drops.stream().filter(e -> e.getItem().is(AllBlocks.SHAFT.asItem()))
                    .mapToInt(e -> e.getItem().getCount()).sum();
                check(cable == bendItems && shafts == 1, "it dropped " + cable + " of " + bendItems
                    + " Coil Shafts and " + shafts + " shaft");
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Coil Shaft test failed: " + failures);
        LOGGER.info("Coil Shaft test done");
    }

    /** Uses the held item on the face of the block at pos, as a click would; whether it did something. */
    private static boolean use(ServerPlayer player, BlockPos pos, Direction face) {
        ServerLevel level = player.level();
        Vec3 at = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        return player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(at, face, pos, false)).consumesAction();
    }

    private static boolean coupling(MinecraftServer s, BlockPos pos, Direction facing) {
        BlockState state = s.overworld().getBlockState(pos);
        return state.is(StickyBlocks.COIL_COUPLING) && state.getValue(CoilCouplingBlock.FACING) == facing
            && s.overworld().getBlockEntity(pos) instanceof CoilCouplingBlockEntity end && end.other() != null;
    }

    private static boolean shaft(MinecraftServer s, BlockPos pos, Direction.Axis axis) {
        BlockState state = s.overworld().getBlockState(pos);
        return state.is(AllBlocks.SHAFT) && state.getValue(RotatedPillarKineticBlock.AXIS) == axis;
    }

    private static float speed(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockEntity(pos) instanceof KineticBlockEntity kinetic ? kinetic.getSpeed() : 0;
    }

    private static int count(ServerPlayer player) {
        return player.getInventory().countItem(StickyItems.COIL_SHAFT);
    }

    private static ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> recipe(String path) {
        return ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("create_sticky", path));
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Math.atan2(-d.x, d.z) * 180 / Math.PI);
        float pitch = (float) (-Math.atan2(d.y, d.horizontalDistance()) * 180 / Math.PI);
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }
}
