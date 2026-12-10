package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.sticky.bendy.BendyCouplingBlock;
import io.github.soryyyn.sticky.bendy.BendyCouplingBlockEntity;
import io.github.soryyyn.sticky.bendy.BendyShaftCable;
import io.github.soryyyn.sticky.bendy.BendyShaftItem;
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
import net.minecraft.network.chat.Component;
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
 * The Bendy Shaft: placed with the item between two shaft ends, the far shaft turns the same way at the same speed. How
 * far it may bend grows with its length: in line it turns at any speed; bent 90° over 7 blocks it holds 128 RPM and
 * tears when sped past that; turned round over 7 blocks it holds 64 RPM; bent 90° over 2 blocks it tears as soon as
 * it turns. Too long or in the way and it isn't placed. A wrench takes it down and gives the items back; breaking an end
 * drops them. Goggles and the placing preview say how far it bends and how fast it may turn.
 */
public class BendyShaftClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    /** In line: a shaft's east end to the west end of a shaft 5 blocks on, with another shaft behind it. */
    private static final BlockPos LINE_A = new BlockPos(3, Y1, 2), LINE_B = new BlockPos(9, Y1, 2);
    /** Bent 90°: a shaft's east end up to the bottom end of an upright shaft, with another shaft on top. */
    private static final BlockPos BEND_A = new BlockPos(3, Y1, 7), BEND_B = new BlockPos(9, Y1 + 4, 7);
    /** Turned round: two shafts 6 apart side by side, both east ends. */
    private static final BlockPos LOOP_A = new BlockPos(3, Y1, 12), LOOP_B = new BlockPos(3, Y1, 18);
    /** The same right angle as the bend, over 2 blocks: too tight. */
    private static final BlockPos KINK_A = new BlockPos(3, Y1, 23), KINK_B = new BlockPos(5, Y1 + 2, 23);
    /** No motor: to break. */
    private static final BlockPos LOOSE_A = new BlockPos(16, Y1, 10), LOOSE_B = new BlockPos(21, Y1, 10);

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
            List<String> commands = new ArrayList<>(List.of(
                "fill -2 " + (Y - 1) + " -2 40 " + Y + " 28 minecraft:smooth_stone",
                "fill -2 " + Y1 + " -2 40 " + (Y + 8) + " 28 minecraft:air",
                setblock(LINE_B, "create:shaft[axis=x]"), setblock(LINE_B.east(), "create:shaft[axis=x]"),
                setblock(BEND_B, "create:shaft[axis=y]"), setblock(BEND_B.above(), "create:shaft[axis=y]"),
                setblock(LOOP_B, "create:shaft[axis=x]"), setblock(LOOP_B.west(), "create:shaft[axis=x]"),
                setblock(KINK_B, "create:shaft[axis=y]"),
                setblock(LOOSE_A, "create:shaft[axis=x]"), setblock(LOOSE_B, "create:shaft[axis=x]"),
                // too long: 9 blocks between the ends
                setblock(new BlockPos(16, Y1, 2), "create:shaft[axis=x]"),
                setblock(new BlockPos(26, Y1, 2), "create:shaft[axis=x]"),
                // a block in the way
                setblock(new BlockPos(16, Y1, 6), "create:shaft[axis=x]"),
                setblock(new BlockPos(22, Y1, 6), "create:shaft[axis=x]"),
                setblock(new BlockPos(19, Y1, 6), "minecraft:stone"),
                // for the preview: one first end, three second ends
                setblock(new BlockPos(28, Y1, 14), "create:shaft[axis=x]"),
                setblock(new BlockPos(34, Y1, 14), "create:shaft[axis=x]"),
                setblock(new BlockPos(33, Y1 + 3, 14), "create:shaft[axis=y]"),
                setblock(new BlockPos(28, Y1, 17), "create:shaft[axis=x]")));
            for (BlockPos a : List.of(LINE_A, BEND_A, LOOP_A, KINK_A)) {
                commands.add(setblock(a.west(), "create:creative_motor[facing=east]"));
                commands.add(setblock(a, "create:shaft[axis=x]"));
            }
            commands.forEach(server::runCommand);
            context.waitTicks(5);

            BendyShaftCable.Fit line = BendyShaftCable.Fit.of(LINE_A, Direction.EAST, LINE_B, Direction.WEST);
            BendyShaftCable.Fit bend = BendyShaftCable.Fit.of(BEND_A, Direction.EAST, BEND_B, Direction.DOWN);
            BendyShaftCable.Fit loop = BendyShaftCable.Fit.of(LOOP_A, Direction.EAST, LOOP_B, Direction.EAST);
            BendyShaftCable.Fit kink = BendyShaftCable.Fit.of(KINK_A, Direction.EAST, KINK_B, Direction.DOWN);
            BendyShaftCable.Fit turn = BendyShaftCable.Fit.of(new BlockPos(28, Y1, 14), Direction.EAST,
                new BlockPos(28, Y1, 17), Direction.EAST);
            check(line.maxRpm() == 256 && line.bend() < 1, "in line: no bend, any speed: " + line);
            check(bend.maxRpm() == 128 && bend.bend() > 80 && bend.bend() < 95,
                "a right angle over 7 blocks holds 128 RPM: " + bend);
            check(loop.maxRpm() == 64 && loop.bend() > 170, "turned round over 7 blocks holds 64 RPM: " + loop);
            check(kink.tears() && kink.bend() > 80, "a right angle over 2 blocks tears as soon as it turns: " + kink);
            check(turn.tears(), "turned round over 4 blocks tears as soon as it turns: " + turn);
            int[] kinkItems = new int[1];
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                ItemStack stack = new ItemStack(StickyItems.BENDY_SHAFT, 16);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                check(s.getRecipeManager().byKey(recipe("crafting/bendy_shaft")).isPresent(), "the recipe loads");

                check(!use(player, LINE_A, Direction.NORTH) && BendyShaftItem.firstEnd(stack) == null,
                    "the side of a shaft is no shaft end");
                check(!use(player, LINE_A, Direction.WEST), "a shaft end with a motor on it is not free");
                check(use(player, LINE_A, Direction.EAST) && BendyShaftItem.firstEnd(stack) != null,
                    "the first end is picked");
                check(use(player, LINE_B, Direction.WEST), "the second end joins them");
                check(coupling(s, LINE_A, Direction.EAST) && coupling(s, LINE_B, Direction.WEST),
                    "both shafts turned into couplings");
                check(stack.getCount() == 16 - line.items(), "it took " + line.items() + " Bendy Shafts for "
                    + String.format("%.1f", line.length()) + " blocks of cable, " + stack.getCount() + " left");
                check(BendyShaftItem.firstEnd(stack) == null, "the item forgot the first end");

                use(player, BEND_A, Direction.EAST);
                check(use(player, BEND_B, Direction.DOWN), "a bend joins a shaft to an upright one");
                use(player, LOOP_A, Direction.EAST);
                check(use(player, LOOP_B, Direction.EAST), "it can be turned round");
                use(player, KINK_A, Direction.EAST);
                check(use(player, KINK_B, Direction.DOWN), "a too tight bend can be placed");
                kinkItems[0] = kink.items();
                use(player, LOOSE_A, Direction.EAST);
                use(player, LOOSE_B, Direction.WEST);

                int before = stack.getCount();
                use(player, new BlockPos(16, Y1, 2), Direction.EAST);
                check(!use(player, new BlockPos(26, Y1, 2), Direction.WEST)
                    && s.overworld().getBlockState(new BlockPos(16, Y1, 2)).is(AllBlocks.SHAFT), "9 blocks is too long");
                player.setShiftKeyDown(true);
                use(player, new BlockPos(16, Y1, 2), Direction.EAST);
                player.setShiftKeyDown(false);
                check(BendyShaftItem.firstEnd(stack) == null, "sneak-use forgets the first end");
                use(player, new BlockPos(16, Y1, 6), Direction.EAST);
                check(!use(player, new BlockPos(22, Y1, 6), Direction.WEST)
                    && s.overworld().getBlockState(new BlockPos(22, Y1, 6)).is(AllBlocks.SHAFT),
                    "a block in the way stops it");
                check(stack.getCount() == before, "failed tries cost nothing");
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                motor(s, BEND_A, 96);
            });
            context.waitTicks(20);

            server.runOnServer(s -> {
                float lineA = speed(s, LINE_A), lineB = speed(s, LINE_B), behind = speed(s, LINE_B.east());
                check(lineA != 0 && lineB == lineA && behind == lineB, "in line the far shafts turn the same way: "
                    + lineA + " -> " + lineB + " -> " + behind);
                float bendA = speed(s, BEND_A), bendB = speed(s, BEND_B), top = speed(s, BEND_B.above());
                check(bendA == 96 && bendB == bendA && top == bendB, "round the bend at 96 RPM: " + bendA + " -> "
                    + bendB + " -> " + top);
                float loopA = speed(s, LOOP_A), loopB = speed(s, LOOP_B), loopBehind = speed(s, LOOP_B.west());
                check(loopA == 16 && loopB == loopA && loopBehind == loopB, "turned round, the far shafts turn the "
                    + "same way: " + loopA + " -> " + loopB + " -> " + loopBehind);
                check(shaft(s, KINK_A, Direction.Axis.X) && shaft(s, KINK_B, Direction.Axis.Y),
                    "the tight bend tore as soon as it turned: both ends are shafts again");
                check(dropped(s, new AABB(KINK_A).minmax(new AABB(KINK_B)).inflate(3)) == kinkItems[0],
                    "the tight bend dropped its " + kinkItems[0] + " Bendy Shafts");
                check(s.overworld().getBlockEntity(LINE_A) instanceof KineticBlockEntity kinetic
                    && kinetic.calculateStressApplied() > 0, "it costs stress");
                motor(s, BEND_A, 32);
            });

            // goggles on the bend
            List<String> goggles = context.computeOnClient(mc -> {
                List<Component> lines = new ArrayList<>();
                if (com.zurrtum.create.api.behaviour.BlockEntityBehaviour.get(mc.level, BEND_A,
                    com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour.TYPE)
                    instanceof com.zurrtum.create.client.api.goggles.IHaveGoggleInformation info)
                    info.addToGoggleTooltip(lines, false);
                return lines.stream().map(Component::getString).toList();
            });
            check(goggles.stream().anyMatch(l -> l.contains("over 7.1 blocks: tears above 128 RPM")),
                "goggles on the bend " + goggles);

            // the pictures: both cables, then a close look at the goo, then the bend turning and tearing when sped up
            server.runOnServer(s -> look(player(s), new Vec3(15.5, Y1 + 4.0, 21.5), new Vec3(5.0, Y1 + 1.0, 9.0)));
            context.waitTicks(20);
            context.takeScreenshot("bendy_shaft");
            server.runOnServer(s -> look(player(s), new Vec3(10.5, Y1 + 1.5, 15.0), new Vec3(4.0, Y1 + 0.5, 15.0)));
            context.waitTicks(10);
            context.takeScreenshot("bendy_shaft_loop");
            server.runOnServer(s -> look(player(s), new Vec3(6.5, Y1 + 0.2, 0.2), new Vec3(6.5, Y1 + 0.5, 2.5)));
            context.waitTicks(10);
            context.takeScreenshot("bendy_shaft_close");
            server.runOnServer(s -> look(player(s), new Vec3(5.6, Y1 - 0.4, 0.6), new Vec3(4.1, Y1 + 0.5, 2.5)));
            context.waitTicks(10);
            context.takeScreenshot("bendy_cage");
            server.runOnServer(s -> look(player(s), new Vec3(6.5, Y1 + 1.0, 0.8), new Vec3(6.8, Y1 + 2.0, 7.0)));
            context.waitTicks(10);
            context.takeScreenshot("bendy_shaft_bend");
            for (int frame = 0; frame < 60; frame++) {
                context.takeScreenshot(String.format("bendy_film_%03d", frame));
                context.waitTick();
            }
            server.runOnServer(s -> motor(s, BEND_A, 192));
            for (int frame = 60; frame < 90; frame++) {
                context.takeScreenshot(String.format("bendy_film_%03d", frame));
                context.waitTick();
            }
            server.runOnServer(s -> {
                check(shaft(s, BEND_A, Direction.Axis.X) && shaft(s, BEND_B, Direction.Axis.Y),
                    "sped up to 192 RPM the bend tore: both ends are shafts again");
                check(dropped(s, new AABB(BEND_A).minmax(new AABB(BEND_B)).inflate(3)) == bend.items(),
                    "the bend dropped its " + bend.items() + " Bendy Shafts");
            });

            // the preview while picking the second end: green in line, yellow round a bend, red for a U-turn
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(StickyItems.BENDY_SHAFT, 8));
                use(player, new BlockPos(28, Y1, 14), Direction.EAST);
            });
            for (Object[] shot : new Object[][] {
                {"bendy_preview_line", new Vec3(32.0, Y1 + 0.2, 11.5), new Vec3(34.0, Y1 + 0.5, 14.5)},
                {"bendy_preview_bend", new Vec3(31.5, Y1 + 1.2, 11.8), new Vec3(33.5, Y1 + 3.0, 14.5)},
                {"bendy_preview_turn", new Vec3(30.5, Y1 + 0.2, 19.5), new Vec3(29.0, Y1 + 0.5, 17.5)}}) {
                server.runOnServer(s -> look(player(s), (Vec3) shot[1], (Vec3) shot[2]));
                context.waitTicks(8);
                context.takeScreenshot((String) shot[0]);
            }
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });

            // a wrench on the line takes it down and gives the items back
            server.runOnServer(s -> {
                ServerPlayer player = player(s);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AllItems.WRENCH));
                int had = count(player);
                use(player, LINE_B, Direction.UP);
                check(shaft(s, LINE_A, Direction.Axis.X) && shaft(s, LINE_B, Direction.Axis.X),
                    "wrenched, both ends are shafts again");
                check(count(player) - had == line.items(), "the wrench gave " + (count(player) - had) + " of "
                    + line.items() + " Bendy Shafts back");
                // breaking an end drops the cable there, and the other end turns back into a shaft
                s.overworld().destroyBlock(LOOSE_B, true, player);
            });
            context.waitTicks(5);
            server.runOnServer(s -> {
                check(shaft(s, LOOSE_A, Direction.Axis.X), "broken at one end, the other is a shaft again");
                int loose = BendyShaftCable.Fit.of(LOOSE_A, Direction.EAST, LOOSE_B, Direction.WEST).items();
                List<ItemEntity> drops = s.overworld().getEntitiesOfClass(ItemEntity.class,
                    new AABB(LOOSE_B).inflate(2));
                int shafts = drops.stream().filter(e -> e.getItem().is(AllBlocks.SHAFT.asItem()))
                    .mapToInt(e -> e.getItem().getCount()).sum();
                check(dropped(s, new AABB(LOOSE_B).inflate(2)) == loose && shafts == 1, "it dropped "
                    + dropped(s, new AABB(LOOSE_B).inflate(2)) + " of " + loose + " Bendy Shafts and " + shafts
                    + " shaft");
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Bendy Shaft test failed: " + failures);
        LOGGER.info("Bendy Shaft test done");
    }

    /** Uses the held item on the face of the block at pos, as a click would; whether it did something. */
    private static boolean use(ServerPlayer player, BlockPos pos, Direction face) {
        ServerLevel level = player.level();
        Vec3 at = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        return player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(at, face, pos, false)).consumesAction();
    }

    private static void motor(MinecraftServer s, BlockPos shaft, int rpm) {
        ((CreativeMotorBlockEntity) s.overworld().getBlockEntity(shaft.west())).generatedSpeed.setValue(rpm);
    }

    private static int dropped(MinecraftServer s, AABB box) {
        return s.overworld().getEntitiesOfClass(ItemEntity.class, box).stream()
            .filter(e -> e.getItem().is(StickyItems.BENDY_SHAFT)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static boolean coupling(MinecraftServer s, BlockPos pos, Direction facing) {
        BlockState state = s.overworld().getBlockState(pos);
        return state.is(StickyBlocks.BENDY_COUPLING) && state.getValue(BendyCouplingBlock.FACING) == facing
            && s.overworld().getBlockEntity(pos) instanceof BendyCouplingBlockEntity end && end.other() != null;
    }

    private static boolean shaft(MinecraftServer s, BlockPos pos, Direction.Axis axis) {
        BlockState state = s.overworld().getBlockState(pos);
        return state.is(AllBlocks.SHAFT) && state.getValue(RotatedPillarKineticBlock.AXIS) == axis;
    }

    private static float speed(MinecraftServer s, BlockPos pos) {
        return s.overworld().getBlockEntity(pos) instanceof KineticBlockEntity kinetic ? kinetic.getSpeed() : 0;
    }

    private static int count(ServerPlayer player) {
        return player.getInventory().countItem(StickyItems.BENDY_SHAFT);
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
