package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.api.contraption.BlockMovementChecks;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.EjectorBlockEntity;
import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import io.github.soryyyn.elsewhere.drift.UnstableMatterDrift;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Block of Unstable Matter: a player who jumps into a column rises at jump speed to its top, an item crosses a lane at the
 * speed it came with, whoever stands still is pushed out, a fall into a pit bounces the player back up unhurt, sneaking
 * gets them out of a closed lane, a fan drives a lane, arrows, falling blocks and what a Weighted Ejector throws fly
 * through it too, mobs walk neither through nor over it, and a press makes it.
 */
public class BlockOfUnstableMatterClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String UNSTABLE_MATTER = "create_elsewhere:unstable_matter_block";
    private static final double JUMP = 0.42;
    /** The floor's top. */
    private static final int Y = 100;
    private static final BlockPos BASIN = new BlockPos(-12, Y, 0);
    private static final BlockPos EJECTOR = new BlockPos(-20, Y, 24);

    private final List<String> failures = new ArrayList<>();

    private record Step(Vec3 at, Vec3 speed) {
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "time set noon", "gamemode survival @a", "difficulty normal",
                "fill -34 99 -14 20 99 40 minecraft:stone", "fill -34 100 -14 20 106 40 minecraft:air",
                fill(0, 102, 0, 0, 111, 0, UNSTABLE_MATTER),
                fill(0, 100, 7, 9, 102, 9, "minecraft:stone"), fill(0, 101, 8, 9, 101, 8, UNSTABLE_MATTER),
                fill(12, 100, 12, 14, 100, 14, UNSTABLE_MATTER),
                fill(1, 101, 16, 10, 101, 16, UNSTABLE_MATTER),
                fill(-1, 101, 20, 6, 101, 20, "minecraft:stone"), fill(0, 101, 20, 5, 101, 20, UNSTABLE_MATTER),
                fill(-1, 100, 24, 3, 101, 24, "minecraft:stone"), fill(0, 100, 24, 2, 101, 24, UNSTABLE_MATTER),
                fill(5, 99, 28, 18, 103, 30, "minecraft:stone"), fill(6, 100, 29, 17, 101, 29, UNSTABLE_MATTER),
                fill(-26, 101, 18, -14, 104, 30, UNSTABLE_MATTER), setblock(EJECTOR, "create:weighted_ejector"),
                fill(-30, 100, -10, -24, 106, -4, UNSTABLE_MATTER)))
                server.runCommand(command);
            context.waitTicks(10);

            column(context, server);
            lane(context, server);
            placedOn(context, server);
            pit(context, server);
            closedLane(context, server);
            walledIn(context, server);
            fan(context, server);
            projectilesAndBlocks(context, server);
            ejector(context, server);
            mobs(server);
            server.runOnServer(s -> check(BlockMovementChecks.isMovementNecessary(s.overworld().getBlockState(
                new BlockPos(13, 100, 13)), s.overworld(), new BlockPos(13, 100, 13)), "contraptions take it along"));
            press(context, server);
            pictures(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Block of Unstable Matter test failed: " + failures);
        LOGGER.info("Block of Unstable Matter test passed");
    }

    private void column(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        put(context, server, new Vec3(0.5, Y, 0.5));

        // Act
        context.getInput().holdKeyFor(options -> options.keyJump, 2);
        List<Step> steps = follow(context, 40);

        // Assert
        List<Double> rises = new ArrayList<>();
        for (int i = 1; i < steps.size(); i++)
            if (steps.get(i - 1).at.y > Y + 0.3 && steps.get(i).at.y < 112 && steps.get(i).at.y > steps.get(i - 1).at.y)
                rises.add(steps.get(i).at.y - steps.get(i - 1).at.y);
        check(rises.size() > 20 && rises.stream().allMatch(rise -> Math.abs(rise - JUMP) < 0.001),
            "a jump into a column of 10 rises at jump speed all the way: " + rises);
        check(steps.stream().anyMatch(step -> step.at.y > 112), "and comes out at the top: " + highest(steps));
        server.runOnServer(s -> check(player(s).position().distanceTo(steps.getLast().at) < 1.5,
            "the server follows: " + player(s).position() + ", the client " + steps.getLast().at));
    }

    private void lane(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        put(context, server, new Vec3(5.5, Y, 5.5));
        ItemEntity item = server.computeOnServer(s -> throwItem(s.overworld(), new Vec3(-0.8, 101.4, 8.5),
            new Vec3(0.5, 0, 0)));

        // Act
        List<Vec3> inside = new ArrayList<>();
        Vec3[] out = new Vec3[1];
        for (int i = 0; i < 40 && out[0] == null; i++) {
            context.waitTick();
            server.runOnServer(s -> {
                if (UnstableMatterDrift.isIn(item))
                    inside.add(upward(item.getDeltaMovement()));
                else if (item.getX() > 10)
                    out[0] = upward(item.getDeltaMovement());
            });
        }

        // Assert
        check(inside.size() > 10 && inside.stream().allMatch(inside.getFirst()::equals) && inside.getFirst().x > 0.45
            && inside.getFirst().equals(out[0]), "an item crosses a walled lane at the speed it came in with: " + inside.size()
            + " ticks at " + inside.stream().distinct().toList() + ", out at " + out[0]);
    }

    private void placedOn(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        put(context, server, new Vec3(0.5, Y, -7.5));

        // Act
        server.runCommand(fill(-1, 100, -9, 1, 101, -7, UNSTABLE_MATTER));
        follow(context, 40);

        // Assert
        check(!playerInside(context) && at(context).y == Y,
            "a player it is placed on is pushed out at the side: " + at(context));
        server.runCommand(fill(-1, 100, -9, 1, 101, -7, "minecraft:air"));
    }

    private void pit(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        put(context, server, new Vec3(13.5, 130, 13.5));

        // Act
        List<Step> steps = follow(context, 110);

        // Assert
        int bottom = 0;
        for (int i = 0; i < steps.size() && steps.get(i).speed.y <= 0; i++)
            bottom = i;
        Step up = steps.get(Math.min(bottom + 1, steps.size() - 1));
        double fell = -steps.get(bottom).speed.y;
        check(fell > 1 && Math.abs(up.speed.y - fell) < 0.15,
            "a fall into a pit bounces back as fast as it came: down " + fell + ", up " + up.speed.y);
        check(highest(steps.subList(bottom, steps.size())) > 110, "high up: "
            + highest(steps.subList(bottom, steps.size())));
        server.runOnServer(s -> check(player(s).getHealth() == player(s).getMaxHealth(),
            "and doesn't hurt: " + player(s).getHealth()));
    }

    private void closedLane(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        put(context, server, new Vec3(1.5, Y, 24.5));
        context.runOnClient(mc -> {
            mc.player.setPos(1.5, Y, 24.5);
            mc.player.setDeltaMovement(0.4, 0, 0);
        });

        // Act
        List<Step> bouncing = follow(context, 40);
        boolean stillIn = playerInside(context);
        context.getInput().holdKeyFor(options -> options.keyShift, 15);

        // Assert
        check(stillIn && bouncing.stream().anyMatch(step -> step.speed.x > 0.39)
            && bouncing.stream().anyMatch(step -> step.speed.x < -0.39), "between two walls a player bounces to and fro: "
            + bouncing.stream().map(step -> step.speed.x).distinct().toList());
        check(!playerInside(context), "and sneaking gets them out: " + at(context));
    }

    private void walledIn(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        put(context, server, new Vec3(8.5, Y, 29.5));
        context.runOnClient(mc -> mc.player.setDeltaMovement(0.4, 0, 0));
        follow(context, 10);

        // Act
        boolean hurt = server.computeOnServer(s -> player(s).hurtServer(s.overworld(),
            s.overworld().damageSources().generic(), 1));
        List<Step> afterHit = follow(context, 20);

        // Assert
        check(hurt && afterHit.stream().allMatch(step -> Math.abs(Math.abs(step.speed.x) - 0.4) < 0.01 && step.speed.y == 0),
            "a hit leaves a player their speed: " + afterHit.stream().map(Step::speed).distinct().toList());

        // Arrange
        server.runOnServer(s -> {
            player(s).setHealth(player(s).getMaxHealth());
            player(s).setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
            player(s).startFallFlying();
        });
        context.runOnClient(mc -> {
            mc.player.startFallFlying();
            mc.player.setDeltaMovement(mc.player.getDeltaMovement().x > 0 ? 1.5 : -1.5, 0, 0);
        });

        // Act
        boolean glides = false;
        for (int i = 0; i < 30; i++) {
            context.waitTick();
            glides |= server.computeOnServer(s -> player(s).isFallFlying() && player(s).getDeltaMovement().length() > 1);
        }

        // Assert
        check(glides && server.computeOnServer(s -> player(s).getHealth() == player(s).getMaxHealth()),
            "gliding into a wall bounces unhurt: gliding " + glides + ", health "
                + server.computeOnServer(s -> player(s).getHealth()));

        // Arrange
        server.runCommand(fill(6, 101, 32, 17, 101, 32, "minecraft:stone"));
        server.runOnServer(s -> {
            player(s).setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            player(s).setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_PICKAXE));
        });
        context.getInput().holdKey(options -> options.keyShift);
        Vec3 before = follow(context, 5).getLast().at;

        // Act
        Vec3 after = follow(context, 10).getLast().at;
        context.getInput().holdKeyFor(options -> options.keyAttack, 40);
        server.runOnServer(s -> player(s).setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.COBBLESTONE)));
        context.waitTicks(5);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        context.getInput().releaseKey(options -> options.keyShift);

        // Assert
        check(before.equals(after), "sneaking walled in, a player holds still: " + before + ", " + after);
        int left = server.computeOnServer(s -> (int) BlockPos.betweenClosedStream(6, 100, 29, 17, 101, 29)
            .filter(pos -> s.overworld().getBlockState(pos).is(ElsewhereBlocks.BLOCK_OF_UNSTABLE_MATTER)).count());
        check(left == 24, "they can't break the Unstable Matter they are in: " + left + " of 24 left");
        BlockPos wall = BlockPos.containing(after.x, 101, 30);
        server.runOnServer(s -> {
            check(s.overworld().getBlockState(wall).isAir(), "but the wall behind it: " + s.overworld().getBlockState(wall));
            check(s.overworld().getBlockState(wall.south()).is(Blocks.COBBLESTONE), "and place a block out there: "
                + s.overworld().getBlockState(wall.south()));
            player(s).setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        });

        // Arrange
        put(context, server, new Vec3(1.5, Y, 21.5));

        // Act
        context.getInput().holdKeyFor(options -> options.keyAttack, 15);

        // Assert
        server.runOnServer(s -> check(s.overworld().getBlockState(new BlockPos(1, 101, 24)).isAir(),
            "from outside it breaks: " + s.overworld().getBlockState(new BlockPos(1, 101, 24))));
    }

    private void fan(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runCommand(setblock(new BlockPos(0, 101, 16), "create:encased_fan[facing=east]"));
        server.runCommand(setblock(new BlockPos(-1, 101, 16), "create:creative_motor[facing=east]"));
        context.waitTicks(5);
        turn(server, new BlockPos(-1, 101, 16), 256);
        context.waitTicks(20);

        // Act
        ItemEntity item = server.computeOnServer(s -> throwItem(s.overworld(), new Vec3(2.5, 101.4, 16.5),
            new Vec3(0.2, 0, 0)));
        context.waitTicks(6);

        // Assert
        server.runOnServer(s -> check(Math.abs(item.getDeltaMovement().x) > 0.3,
            "a fan drives what is in a lane: 0.2 became " + item.getDeltaMovement() + " at " + item.position()));
    }

    private void projectilesAndBlocks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Entity[] flying = new Entity[2];
        server.runOnServer(s -> {
            AbstractArrow arrow = EntityTypes.ARROW.create(s.overworld(), EntitySpawnReason.COMMAND);
            arrow.setPos(1.5, 101.5, 20.5);
            arrow.setDeltaMovement(1.2, 0, 0);
            s.overworld().addFreshEntity(arrow);
            flying[0] = arrow;
            flying[1] = FallingBlockEntity.fall(s.overworld(), new BlockPos(12, 106, 12), Blocks.SAND.defaultBlockState());
        });

        // Act
        Set<Double> speeds = new TreeSet<>();
        for (int i = 0; i < 60; i++) {
            context.waitTick();
            server.runOnServer(s -> speeds.add(flying[0].getDeltaMovement().x));
        }

        // Assert
        server.runOnServer(s -> {
            check(speeds.equals(Set.of(-1.2, 1.2)) && Math.abs(flying[0].getY() - 101.5) < 0.01,
                "an arrow bounces to and fro in a closed lane without slowing or sinking: " + speeds + " at "
                    + flying[0].position());
            check(flying[1].isAlive(), "falling sand bounces in a pit: " + flying[1]);
            flying[0].discard();
            flying[1].discard();
        });
    }

    private void ejector(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        EjectorItemEntity thrown = server.computeOnServer(s -> {
            EjectorBlockEntity ejector = (EjectorBlockEntity) s.overworld().getBlockEntity(EJECTOR);
            ejector.setTarget(6, 0);
            EjectorItemEntity item = new EjectorItemEntity(s.overworld(), ejector, new ItemStack(Items.APPLE));
            s.overworld().addFreshEntity(item);
            return item;
        });

        // Act
        context.waitTicks(3);

        // Assert
        server.runOnServer(s -> {
            Vec3 arc = thrown.getLaunchedItemLocation(1).subtract(thrown.getLaunchedItemLocation(0));
            check(thrown.isAlive() && Math.abs(thrown.getDeltaMovement().length() - arc.length()) < 0.15,
                "what a Weighted Ejector throws into it flies on as fast: " + thrown.getDeltaMovement() + ", on its arc "
                    + arc);
            thrown.discard();
        });
    }

    private void mobs(TestServerContext server) {
        server.runOnServer(s -> {
            // Arrange
            Zombie zombie = EntityTypes.ZOMBIE.create(s.overworld(), EntitySpawnReason.COMMAND);

            // Act
            float inside = zombie.getPathfindingMalus(WalkNodeEvaluator.getPathTypeStatic(zombie, new BlockPos(13, 100, 13)));
            float onTop = zombie.getPathfindingMalus(WalkNodeEvaluator.getPathTypeStatic(zombie, new BlockPos(13, 101, 13)));

            // Assert
            check(inside < 0 && onTop < 0, "mobs walk neither through nor over it: " + inside + ", " + onTop);
        });
    }

    private void press(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runCommand(setblock(BASIN, "create:basin"));
        server.runCommand(setblock(BASIN.above(2), "create:mechanical_press[facing=south]"));
        server.runCommand(setblock(BASIN.above(2).south(), "create:creative_motor[facing=north]"));
        context.waitTicks(5);
        turn(server, BASIN.above(2).south(), 128);

        // Act
        server.runOnServer(s -> {
            BasinBlockEntity basin = (BasinBlockEntity) s.overworld().getBlockEntity(BASIN);
            basin.itemCapability.setItem(0, new ItemStack(ElsewhereItems.STABILIZED_MATTER, 4));
            basin.itemCapability.setItem(1, new ItemStack(Items.MAGMA_CREAM));
            basin.itemCapability.setChanged();
        });

        // Assert
        waitUntil(context, server, s -> {
            BasinBlockEntity basin = (BasinBlockEntity) s.overworld().getBlockEntity(BASIN);
            int made = 0, left = 0;
            for (int slot = 0; slot < basin.itemCapability.getContainerSize(); slot++) {
                ItemStack stack = basin.itemCapability.getItem(slot);
                if (stack.is(ElsewhereItems.BLOCK_OF_UNSTABLE_MATTER))
                    made += stack.getCount();
                else
                    left += stack.getCount();
            }
            return made == 4 && left == 0;
        }, 300, "4 Stabilized Matter and a magma cream are pressed into 4 Blocks of Unstable Matter");
    }

    private void pictures(ClientGameTestContext context, TestServerContext server) {
        server.runCommand("gamemode creative @a");
        look(server, new Vec3(-4.5, 103, -6.5), new Vec3(2, 104, 4));
        context.waitTicks(20);
        context.takeScreenshot("unstable_matter_block_column_and_lane");
        look(server, new Vec3(-26.5, 102, -6.5), new Vec3(-20, 104, -2));
        context.waitTicks(40);
        context.takeScreenshot("unstable_matter_block_inside");
        look(server, new Vec3(-23.8, 102, -6.5), new Vec3(-10, 102, 0));
        context.waitTicks(40);
        context.takeScreenshot("unstable_matter_block_inside_near_the_edge");
    }

    /** Puts the player there, standing still and not flying. */
    private static void put(ClientGameTestContext context, TestServerContext server, Vec3 feet) {
        server.runOnServer(s -> {
            ServerPlayer player = player(s);
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
            player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), 0, 0, true);
        });
        context.waitTicks(feet.y > Y + 1 ? 1 : 5);
    }

    private static void look(TestServerContext server, Vec3 feet, Vec3 target) {
        server.runOnServer(s -> {
            ServerPlayer player = player(s);
            Vec3 d = target.subtract(feet.add(0, player.getEyeHeight(), 0));
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
            player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(),
                (float) Math.toDegrees(Math.atan2(-d.x, d.z)),
                (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())), true);
        });
    }

    private static List<Step> follow(ClientGameTestContext context, int ticks) {
        List<Step> steps = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            context.waitTick();
            steps.add(context.computeOnClient(mc -> new Step(mc.player.position(), mc.player.getDeltaMovement())));
        }
        return steps;
    }

    /** Bouncing between the lane's floor and ceiling turns only this around. */
    private static Vec3 upward(Vec3 speed) {
        return new Vec3(speed.x, Math.abs(speed.y), speed.z);
    }

    private static double highest(List<Step> steps) {
        return steps.stream().mapToDouble(step -> step.at.y).max().orElse(0);
    }

    private static boolean playerInside(ClientGameTestContext context) {
        return context.computeOnClient(mc -> UnstableMatterDrift.isIn(mc.player));
    }

    private static Vec3 at(ClientGameTestContext context) {
        return context.computeOnClient(mc -> mc.player.position());
    }

    private static ItemEntity throwItem(ServerLevel level, Vec3 from, Vec3 speed) {
        ItemEntity item = new ItemEntity(level, from.x, from.y, from.z, new ItemStack(Items.APPLE), speed.x, speed.y,
            speed.z);
        item.setNeverPickUp();
        level.addFreshEntity(item);
        return item;
    }

    private static void turn(TestServerContext server, BlockPos motor, int rpm) {
        server.runOnServer(s -> ((CreativeMotorBlockEntity) s.overworld().getBlockEntity(motor)).generatedSpeed
            .setValue(rpm));
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static String fill(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
        return "fill " + x1 + " " + y1 + " " + z1 + " " + x2 + " " + y2 + " " + z2 + " " + block;
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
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
}
