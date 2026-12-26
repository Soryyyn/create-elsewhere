package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.zurrtum.create.content.kinetics.belt.item.BeltConnectorItem;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.DepotBehaviour;
import com.zurrtum.create.content.logistics.funnel.FunnelBlock;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.unstablematter.Destabilizing;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Bulk Destabilizing: an Encased Fan blows through a column of Unstable Matter. What lies loose at the end of its stream turns into
 * its End version, falls upward for three seconds and comes down again; a belt and a funnel above catch it. On a Depot and on a belt it
 * stays. A cow drifts up, a silverfish becomes an endermite. The matter isn't used up. Without it the fan changes nothing.
 */
public class DestabilizingClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = -58, RPM = 128, WALL = 7;
    /** Each has its fan at this place, blowing east. */
    private static final BlockPos LOOSE = lane(0), STAYS = lane(1), MOBS = lane(2), CAUGHT = lane(3), FUNNEL = lane(4), PLAIN = lane(5);
    private static final int A_STACK = 4, CHANGES = 400;
    private static final Map<Item, Item> TURNS = new LinkedHashMap<>(Map.of(Items.COBBLESTONE, Items.END_STONE, Items.APPLE, Items.CHORUS_FRUIT,
        Items.OAK_SAPLING, Items.CHORUS_FLOWER, Items.OBSIDIAN, Items.CRYING_OBSIDIAN, Items.TORCH, Items.END_ROD, Items.GLASS, Items.TINTED_GLASS,
        Items.FEATHER, Items.PHANTOM_MEMBRANE));

    private final List<String> failures = new ArrayList<>();

    private static BlockPos lane(int number) {
        return new BlockPos(0, Y, 14 * number);
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamemode spectator @a",
                "time set noon"))
                server.runCommand(command);
            loose(context, server);
            stays(context, server);
            mobs(context, server);
            caught(context, server);
            withoutMatter(context, server);
            pearls(server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Destabilizing test failed: " + failures);
    }

    private void loose(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        look(context, server, LOOSE, new Vec3(3.5, 2.5, 7.5), new Vec3(3.5, 1.2, 0.5));
        server.runOnServer(s -> {
            stream(s.overworld(), LOOSE, true);
            wall(s.overworld(), LOOSE);
        });
        until(context, server, 100, s -> matter(s, LOOSE));

        // Act
        server.runOnServer(s -> TURNS.keySet().forEach(item -> drop(s.overworld(), LOOSE, new ItemStack(item, A_STACK))));
        Map<Item, Integer> changed = new LinkedHashMap<>(), rose = new LinkedHashMap<>();
        Map<Item, Double> highest = new LinkedHashMap<>();
        double floor = LOOSE.getY();
        for (int tick = 0; tick < CHANGES; tick++) {
            int now = tick;
            server.runOnServer(s -> {
                for (ItemEntity item : lying(s.overworld(), LOOSE)) {
                    Item what = item.getItem().getItem();
                    if (TURNS.containsValue(what) && item.getItem().getCount() == A_STACK) {
                        changed.putIfAbsent(what, now);
                        highest.merge(what, item.getY() - floor, Math::max);
                        if (Destabilizing.rises(item))
                            rose.merge(what, 1, Integer::sum);
                    }
                }
            });
            if (changed.size() == TURNS.size() && tick == changed.values().iterator().next() + 25)
                context.takeScreenshot(TestScreenshotOptions.of("destabilizing_loose").withSize(1280, 720).disableCounterPrefix());
            context.waitTick();
        }

        // Assert
        List<ItemStack> after = server.computeOnServer(s -> lying(s.overworld(), LOOSE).stream().map(item -> item.getItem().copy()).toList());
        boolean down = server.computeOnServer(s -> lying(s.overworld(), LOOSE).stream().allMatch(item -> item.getY() < floor + 3));
        check(TURNS.values().stream().allMatch(changed::containsKey) && after.stream().noneMatch(stack -> TURNS.containsKey(stack.getItem())),
            "all of it turned into its End version, at these ticks: " + changed + ", what lies there now: " + after);
        check(rose.size() == TURNS.size() && rose.values().stream().allMatch(ticks -> Math.abs(ticks - ElsewhereConfig.DESTABILIZED_RISE_TICKS) <= 2),
            "each fell upward for 3 seconds: " + rose);
        check(highest.values().stream().allMatch(high -> high > 3), "so far up: " + highest);
        check(down, "and came down again");
        check(server.computeOnServer(s -> matter(s.overworld(), LOOSE)), "the Unstable Matter is still there");
    }

    private void stays(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos depot = STAYS.offset(3, -1, 0), belt = STAYS.offset(5, -1, 0);
        look(context, server, STAYS, new Vec3(3.5, 2.5, 7.5), new Vec3(3.5, 0.5, 0.5));
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            stream(level, STAYS, true);
            level.setBlockAndUpdate(depot, AllBlocks.DEPOT.defaultBlockState());
            for (BlockPos end : List.of(belt.north(), belt.south()))
                level.setBlockAndUpdate(end, AllBlocks.SHAFT.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            BeltConnectorItem.createBelts(level, belt.north(), belt.south());
            level.setBlockAndUpdate(belt.north().west(), AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
            // so slow that the item is still in the stream when it has changed: a belt that stands still takes nothing
            ((CreativeMotorBlockEntity) level.getBlockEntity(belt.north().west())).generatedSpeed.setValue(1);
        });
        until(context, server, 100, s -> matter(s, STAYS));

        // Act
        server.runOnServer(s -> {
            BlockEntityBehaviour.get(s.overworld(), depot, DepotBehaviour.TYPE).setCenteredHeldItem(
                new TransportedItemStack(new ItemStack(Items.APPLE, A_STACK)));
            BlockEntityBehaviour.get(s.overworld(), belt, DirectBeltInputBehaviour.TYPE)
                .handleInsertion(new ItemStack(Items.COBBLESTONE, A_STACK), Direction.UP, false);
        });
        int depotAt = until(context, server, CHANGES, s -> on(s, depot).stream().anyMatch(stack -> stack.is(Items.CHORUS_FRUIT)));
        int beltAt = until(context, server, CHANGES, s -> on(s, belt).stream().anyMatch(stack -> stack.is(Items.END_STONE)));
        context.waitTicks(20);
        context.takeScreenshot(TestScreenshotOptions.of("destabilizing_stays").withSize(1280, 720).disableCounterPrefix());

        // Assert
        check(depotAt >= 0 && server.computeOnServer(s -> on(s.overworld(), depot)).toString().equals("[4 minecraft:chorus_fruit]"),
            "on a Depot apples turn into chorus fruit after " + depotAt + " ticks and stay: " + server.computeOnServer(s -> on(s.overworld(), depot)));
        check(beltAt >= 0 && server.computeOnServer(s -> on(s.overworld(), belt)).toString().equals("[4 minecraft:end_stone]"),
            "on a belt cobblestone turns into End stone " + beltAt + " ticks later and stays: " + server.computeOnServer(s -> on(s.overworld(), belt)));
        check(server.computeOnServer(s -> lying(s.overworld(), STAYS)).isEmpty(), "nothing fell off");
    }

    private void mobs(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        look(context, server, MOBS, new Vec3(3.5, 2.5, 7.5), new Vec3(3.5, 1.2, 0.5));
        server.runOnServer(s -> {
            stream(s.overworld(), MOBS, true);
            wall(s.overworld(), MOBS);
        });
        until(context, server, 100, s -> matter(s, MOBS));

        // Act
        for (String mob : List.of("cow", "silverfish"))
            server.runCommand("summon %s %d.5 %d %d.5 {Silent:1b,PersistenceRequired:1b,attributes:[{id:\"minecraft:movement_speed\",base:0.0}]}".formatted(mob,
                MOBS.getX() + 4, MOBS.getY(), MOBS.getZ()));
        double[] high = {0};
        int endermite = until(context, server, 4 * ElsewhereConfig.SILVERFISH_CHANGE_TICKS, level -> {
            high[0] = Math.max(high[0], mobs(level, MOBS).stream().filter(mob -> mob.getType() == EntityTypes.COW).mapToDouble(Entity::getY).max().orElse(0) - MOBS.getY());
            return mobs(level, MOBS).stream().anyMatch(mob -> mob.getType() == EntityTypes.ENDERMITE);
        });
        context.takeScreenshot(TestScreenshotOptions.of("destabilizing_mobs").withSize(1280, 720).disableCounterPrefix());

        // Assert
        check(high[0] > 0.3, "a cow drifts up in the stream: " + high[0]);
        check(endermite >= ElsewhereConfig.SILVERFISH_CHANGE_TICKS && server.computeOnServer(s -> mobs(s.overworld(), MOBS).stream()
            .noneMatch(mob -> mob.getType() == EntityTypes.SILVERFISH)), "the silverfish is an endermite after " + endermite + " ticks");
        check(server.computeOnServer(s -> mobs(s.overworld(), MOBS).stream().anyMatch(mob -> mob.getType() == EntityTypes.COW)), "the cow is still a cow");
    }

    private void caught(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos start = CAUGHT.offset(WALL - 1, 3, 0), end = CAUGHT.offset(WALL + 3, 3, 0), barrel = FUNNEL.offset(WALL - 1, 3, 0);
        look(context, server, CAUGHT, new Vec3(5, 3.5, 8.5), new Vec3(5, 1.5, 0.5));
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            stream(level, CAUGHT, true);
            wall(level, CAUGHT);
            for (BlockPos shaft : List.of(start, end))
                level.setBlockAndUpdate(shaft, AllBlocks.SHAFT.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            BeltConnectorItem.createBelts(level, start, end);
            level.setBlockAndUpdate(end.north(), AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
            ((CreativeMotorBlockEntity) level.getBlockEntity(end.north())).generatedSpeed.setValue(-32);
            stream(level, FUNNEL, true);
            wall(level, FUNNEL);
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(barrel.below(), AllBlocks.ANDESITE_FUNNEL.defaultBlockState().setValue(FunnelBlock.FACING, Direction.DOWN));
        });
        until(context, server, 100, s -> matter(s, CAUGHT) && matter(s, FUNNEL));

        // Act
        server.runOnServer(s -> {
            for (BlockPos at : List.of(CAUGHT, FUNNEL))
                drop(s.overworld(), at, new ItemStack(Items.COBBLESTONE, A_STACK));
        });
        int onBelt = until(context, server, CHANGES, level -> BlockPos.betweenClosedStream(start, end).anyMatch(at -> on(level, at).stream()
            .anyMatch(stack -> stack.is(Items.END_STONE))));
        context.takeScreenshot(TestScreenshotOptions.of("destabilizing_caught").withSize(1280, 720).disableCounterPrefix());
        int inBarrel = until(context, server, CHANGES, level -> ((Container) level.getBlockEntity(barrel)).countItem(Items.END_STONE) == A_STACK);

        // Assert
        check(onBelt >= 0, "a belt over the stream catches what falls up into it, after " + onBelt + " ticks");
        check(inBarrel >= 0, "a funnel over the stream does too, " + inBarrel + " ticks later: "
            + server.computeOnServer(s -> lying(s.overworld(), FUNNEL).toString()));
    }

    private void withoutMatter(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        look(context, server, PLAIN, new Vec3(3.5, 2.5, 7.5), new Vec3(3.5, 1.2, 0.5));
        server.runOnServer(s -> {
            stream(s.overworld(), PLAIN, false);
            wall(s.overworld(), PLAIN);
        });

        // Act
        server.runOnServer(s -> drop(s.overworld(), PLAIN, new ItemStack(Items.APPLE, A_STACK)));
        context.waitTicks(CHANGES);

        // Assert
        List<String> there = server.computeOnServer(s -> lying(s.overworld(), PLAIN).stream().map(item -> item.getItem().toString()).toList());
        check(there.equals(List.of("4 minecraft:apple")), "a fan without Unstable Matter changes nothing: " + there);
    }

    private void pearls(TestServerContext server) {
        // Act
        int[] pearls = {0, 0};
        server.runOnServer(s -> {
            for (int i = 0; i < 200; i++)
                for (ItemStack stack : Destabilizing.TYPE.process(new ItemStack(Items.SNOWBALL, 16), s.overworld()))
                    pearls[stack.is(Items.ENDER_PEARL) ? 0 : 1] += stack.getCount();
        });

        // Assert
        check(pearls[0] > 230 && pearls[0] < 410 && pearls[1] == 0, "about 320 of 3200 snowballs turn into ender pearls: " + pearls[0] + ", " + pearls[1] + " into something else");
        check(server.computeOnServer(s -> Destabilizing.TYPE.canProcess(new ItemStack(Items.CHERRY_SAPLING), s.overworld())
            && !Destabilizing.TYPE.canProcess(new ItemStack(AllItems.ANDESITE_ALLOY), s.overworld())), "any sapling, but not just anything");
    }

    /** A fan at {@code fan} that blows east over a floor. The matter rises out of a hole in the floor, across the stream, into a cap. */
    static void stream(ServerLevel level, BlockPos fan, boolean matter) {
        BlockState stone = Blocks.SMOOTH_STONE.defaultBlockState();
        for (BlockPos at : BlockPos.betweenClosed(fan.offset(-1, -2, -1), fan.offset(WALL + 1, -1, 1)))
            level.setBlockAndUpdate(at, stone);
        BlockPos column = fan.east();
        for (BlockPos at : BlockPos.betweenClosed(column.offset(-1, 1, -1), column.offset(1, 1, 1)))
            level.setBlockAndUpdate(at, stone);
        level.setBlockAndUpdate(column.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(column.above(2), stone);
        if (matter)
            level.setBlockAndUpdate(column.below(), ElsewhereFluids.UNSTABLE_MATTER.getSource(false).createLegacyBlock());
        level.setBlockAndUpdate(fan, AllBlocks.ENCASED_FAN.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        level.setBlockAndUpdate(fan.west(), AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        ((CreativeMotorBlockEntity) level.getBlockEntity(fan.west())).generatedSpeed.setValue(RPM);
    }

    static void wall(ServerLevel level, BlockPos fan) {
        for (int up = 0; up < 2; up++)
            level.setBlockAndUpdate(fan.offset(WALL, up, 0), Blocks.SMOOTH_STONE.defaultBlockState());
    }

    private static boolean matter(ServerLevel level, BlockPos fan) {
        return level.getFluidState(fan.east()).is(ElsewhereFluids.FLOWING_UNSTABLE_MATTER);
    }

    static void drop(ServerLevel level, BlockPos fan, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, fan.getX() + 4.5, fan.getY() + 0.1, fan.getZ() + 0.5, stack, 0, 0, 0);
        item.setPickUpDelay(Short.MAX_VALUE);
        level.addFreshEntity(item);
    }

    private static List<ItemEntity> lying(ServerLevel level, BlockPos fan) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(fan).inflate(12, 30, 6));
    }

    private static List<LivingEntity> mobs(ServerLevel level, BlockPos fan) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(fan).inflate(12, 30, 6));
    }

    private static List<ItemStack> on(ServerLevel level, BlockPos at) {
        List<ItemStack> stacks = new ArrayList<>();
        TransportedItemStackHandlerBehaviour handler = BlockEntityBehaviour.get(level, at, TransportedItemStackHandlerBehaviour.TYPE);
        if (handler != null)
            handler.handleProcessingOnAllItems(transported -> {
                stacks.add(transported.stack.copy());
                return TransportedResult.doNothing();
            });
        return stacks;
    }

    private static int until(ClientGameTestContext context, TestServerContext server, int most, Predicate<ServerLevel> so) {
        for (int tick = 0; tick < most; tick++) {
            if (server.computeOnServer(s -> so.test(s.overworld())))
                return tick;
            context.waitTick();
        }
        return -1;
    }

    private static void look(ClientGameTestContext context, TestServerContext server, BlockPos at, Vec3 eye, Vec3 target) {
        Vec3 to = target.subtract(eye), feet = Vec3.atLowerCornerOf(at).add(eye).subtract(0, 1.62, 0);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true));
        context.waitTicks(20);
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
