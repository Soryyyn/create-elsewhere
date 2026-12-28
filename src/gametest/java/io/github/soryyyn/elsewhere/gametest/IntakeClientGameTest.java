package io.github.soryyyn.elsewhere.gametest;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.intake.IntakeFlaps;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.intake.Draught;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An Intake draws in what is loose straight in front of it, a block far for each strength of its vacuum and each as its weight allows. What it swallows
 * ends up behind it and nothing gets lost. Side by side they are one mouth. Redstone shuts it, a Regulator turns it down within a second.
 */
public class IntakeClientGameTest implements FabricClientGameTest {
    private static final int GROUND = -60;
    /** Every place has a mouth that faces east, with what it swallows into to the west and a tank on top. */
    private static final BlockPos LANES = new BlockPos(0, GROUND, 0), SHAFT = new BlockPos(0, GROUND, -20), FIELD = new BlockPos(0, GROUND, 60),
        WIDE = new BlockPos(0, GROUND, 80), FULL = new BlockPos(0, GROUND, 100), TORN = new BlockPos(0, GROUND, 120), DUNE = new BlockPos(0, GROUND, 140),
        PLAYER = new BlockPos(0, GROUND, 160), LINE = new BlockPos(0, GROUND, 180), USES = new BlockPos(0, GROUND, 200),
        SHARED = new BlockPos(0, GROUND, 220), HUGE = new BlockPos(0, GROUND, 240), WALLED = new BlockPos(0, GROUND, 66), HIGH = new BlockPos(0, GROUND + 1, 72);
    private static final String STAYS = "PersistenceRequired:1b,Silent:1b,attributes:[{id:\"minecraft:movement_speed\",base:0.0}]";

    /** Something in a lane, and how hard the mouth has to pull to move it. 11 for never. */
    private record Lane(String entity, String data, int strength, boolean goesIn) {
        /** Blocks from the mouth, so few that a pull too weak for it reaches it too. */
        int far() {
            return Math.clamp(strength - 2, 1, 6);
        }
    }

    private static final List<Lane> WEIGHTS = List.of(
        new Lane("item", "Item:{id:\"minecraft:apple\",count:3},PickupDelay:32767", 1, true),
        new Lane("experience_orb", "Value:3", 1, true),
        new Lane("create:package", "Box:{id:\"create:cardboard_package_12x12\",count:1}", 4, true),
        new Lane("chicken", STAYS, 4, false),
        new Lane("cow", STAYS, 6, false),
        new Lane("husk", STAYS, 6, false),
        new Lane("iron_golem", STAYS, 8, false),
        new Lane("minecart", "", 8, false),
        new Lane("armor_stand", "", 11, false),
        new Lane("wolf", "Sitting:1b,Owner:[I;1,2,3,4],Silent:1b", 11, false));

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamerule random_tick_speed 0", "gamerule mob_griefing false", "gamemode spectator @a"))
                server.runCommand(command);
            weights(context, server);
            shaft(context, server);
            beam(context, server);
            wide(context, server);
            shared(context, server);
            huge(context, server);
            full(context, server);
            leaves(context, server);
            dune(context, server);
            player(context, server);
            line(context, server);
            uses(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Intake test failed: " + failures);
    }

    /** A lane for each kind of thing: at first the mouth pulls a bit too little, then just as hard as it has to. */
    private void weights(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        go(context, server, LANES.offset(4, 9, 15), 30);
        List<BlockPos> mouths = new ArrayList<>();
        for (int i = 0; i < WEIGHTS.size(); i++)
            mouths.add(LANES.south(5 * i));
        server.runOnServer(s -> {
            for (int i = 0; i < mouths.size(); i++) {
                passage(s.overworld(), mouths.get(i), 9, 3);
                if (WEIGHTS.get(i).entity.equals("iron_golem"))
                    fill(s.overworld(), mouths.get(i).offset(1, 0, -1), mouths.get(i).offset(8, 2, 1), Blocks.AIR.defaultBlockState());
                mouth(s.overworld(), mouths.get(i), 0);
            }
        });
        for (int i = 0; i < WEIGHTS.size(); i++) {
            BlockPos at = mouths.get(i).east(WEIGHTS.get(i).far());
            server.runCommand("summon %s %.1f %d %.1f {%s}".formatted(WEIGHTS.get(i).entity, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, WEIGHTS.get(i).data));
        }
        context.waitTicks(20);

        // Act
        for (boolean enough : new boolean[] {false, true}) {
            server.runOnServer(s -> {
                for (int i = 0; i < mouths.size(); i++)
                    pull(s.overworld(), mouths.get(i), Math.min(10, WEIGHTS.get(i).strength - (enough ? 0 : 1)));
            });
            context.waitTicks(enough ? 160 : 60);
            // Assert
            for (int i = 0; i < mouths.size(); i++) {
                Lane lane = WEIGHTS.get(i);
                BlockPos mouth = mouths.get(i);
                List<Double> at = server.computeOnServer(s -> loose(s.overworld(), new AABB(mouth).expandTowards(9, 1, 0)).stream()
                    .map(entity -> entity.getX() - mouth.getX()).toList());
                boolean moves = enough && lane.strength <= 10, stayed = at.size() == 1 && Math.abs(at.getFirst() - lane.far() - 0.5) < 0.1;
                if (!moves)
                    check(stayed, lane.entity + " stays where it is: " + at);
                else if (lane.goesIn)
                    check(at.isEmpty() && !stored(server, mouth.west()).isEmpty(), lane.entity + " goes in at " + lane.strength + ": " + at + stored(server, mouth.west()));
                else
                    check(at.size() == 1 && at.getFirst() < 2.2 && stored(server, mouth.west()).isEmpty(), lane.entity + " is held at the bars at " + lane.strength + ": " + at);
            }
        }
        context.takeScreenshot(TestScreenshotOptions.of("intake_weights").withSize(1280, 720).disableCounterPrefix());
        List<ItemStack> apples = stored(server, mouths.get(0).west()), nuggets = stored(server, mouths.get(1).west());
        check(count(apples, Items.APPLE) == 3, "all three apples of a stack are there: " + apples);
        check(count(nuggets, AllItems.EXP_NUGGET) == 1, "three points are a Nugget of Experience: " + nuggets);
    }

    /** Up a shaft to a mouth that faces down. */
    private void shaft(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos top = SHAFT.above(8);
        go(context, server, SHAFT.offset(3, 12, 14), 30);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            fill(level, SHAFT.offset(-1, 0, -1), SHAFT.offset(1, 7, 1), Blocks.TINTED_GLASS.defaultBlockState());
            fill(level, SHAFT, SHAFT.above(7), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(top.above(), Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(top, PressureMachines.INTAKE.defaultBlockState().setValue(IntakeBlock.FACING, Direction.DOWN));
            level.setBlockAndUpdate(top.north(), PressureBlocks.VACUUM_TANK.defaultBlockState());
            pull(level, top.north(), top, 9);
            drop(level, Vec3.atBottomCenterOf(SHAFT), new ItemStack(Items.DIAMOND, 5));
        });

        // Act
        context.waitTicks(100);

        // Assert
        List<ItemStack> up = stored(server, top.above());
        check(count(up, Items.DIAMOND) == 5, "a stack comes up a shaft of eight blocks: " + up);
    }

    /** In an open field: what lies before the mouth, beside that, too far off and behind a wall, and a husk whose head alone is before one. */
    private void beam(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        go(context, server, FIELD.offset(5, 7, 13), 35);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            mouth(level, FIELD, 10);
            for (int far : new int[] {1, 5, 9})
                drop(level, Vec3.atBottomCenterOf(FIELD.east(far)), new ItemStack(Items.APPLE));
            for (BlockPos beside : List.of(FIELD.offset(1, 0, 1), FIELD.offset(3, 0, -1), FIELD.offset(6, 0, 1), FIELD.offset(12, 0, 0), FIELD.offset(-2, 0, 0)))
                drop(level, Vec3.atBottomCenterOf(beside), new ItemStack(Items.CARROT));
            mouth(level, WALLED, 10);
            level.setBlockAndUpdate(WALLED.east(3), Blocks.TINTED_GLASS.defaultBlockState());
            drop(level, Vec3.atBottomCenterOf(WALLED.east(5)), new ItemStack(Items.CARROT));
            mouth(level, HIGH, 10);
        });
        server.runCommand("summon husk %d.5 %d %d.5 {%s}".formatted(HIGH.getX() + 5, HIGH.getY() - 1, HIGH.getZ(), STAYS));

        // Act
        context.waitTicks(30);
        context.takeScreenshot(TestScreenshotOptions.of("intake_beam").withSize(1280, 720).disableCounterPrefix());
        context.waitTicks(130);

        // Assert
        List<ItemStack> in = stored(server, FIELD.west()), walled = stored(server, WALLED.west());
        List<Vec3> left = server.computeOnServer(s -> loose(s.overworld(), new AABB(FIELD).inflate(20, 2, 4)).stream().map(Entity::position).toList());
        check(count(in, Items.APPLE) == 3 && count(in, Items.CARROT) == 0, "it draws in what lies before it, up to nine blocks off: " + in);
        check(left.size() == 5 && left.stream().allMatch(at -> Math.abs(at.x - Math.floor(at.x) - 0.5) < 0.01 && Math.abs(at.z - Math.floor(at.z) - 0.5) < 0.01),
            "and leaves what lies beside that, behind it or farther off: " + left);
        check(walled.isEmpty(), "a wall stops it: " + walled);
        Vec3 husk = server.computeOnServer(s -> loose(s.overworld(), new AABB(HIGH).expandTowards(9, -1, 0)).stream().findFirst().map(Entity::position).orElse(Vec3.ZERO));
        check(husk.x - HIGH.getX() < 1.6 && Math.abs(husk.y - HIGH.getY() + 1) < 0.1, "a husk whose head is before it is held too, with its feet on the ground: " + husk);
        List<BlockPos> nine = BlockPos.betweenClosedStream(FIELD, FIELD.offset(0, 2, 2)).map(BlockPos::immutable).toList();
        int[] cells = server.computeOnServer(s -> new int[] {new Draught(s.overworld(), List.of(FIELD), Direction.EAST, 10).cells().size(),
            new Draught(s.overworld(), List.of(FIELD), Direction.EAST, 3.4F).cells().size(), new Draught(s.overworld(), nine, Direction.EAST, 10).cells().size()});
        check(cells[0] == 10 && cells[1] == 3 && cells[2] == 90, "a block far for each strength, as wide as the mouth: " + Arrays.toString(cells));
    }

    /** Nine side by side with one tank, one of which is mined. */
    private void wide(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        go(context, server, WIDE.offset(7, 3, 1), 90, 10);
        BlockPos middle = WIDE.offset(0, 1, 1), corner = WIDE.offset(0, 2, 2);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int i = 0; i < 9; i++) {
                level.setBlockAndUpdate(WIDE.offset(-1, i / 3, i % 3), Blocks.BARREL.defaultBlockState());
                level.setBlockAndUpdate(WIDE.offset(0, i / 3, i % 3), PressureMachines.INTAKE.defaultBlockState().setValue(IntakeBlock.FACING, Direction.EAST));
            }
            level.setBlockAndUpdate(WIDE.north(), PressureBlocks.VACUUM_TANK.defaultBlockState());
            pull(level, WIDE.north(), WIDE, 10);
        });
        context.waitTicks(120);

        // Act
        float corners = server.computeOnServer(s -> intake(s.overworld(), corner).pulls()), size = server.computeOnServer(s -> intake(s.overworld(), corner).vessel().size());
        int frost = server.computeOnServer(s -> s.overworld().getBlockState(corner).getValue(Frost.LEVEL));
        int step = context.computeOnClient(client -> flaps(client.level.getBlockEntity(corner)).step());
        context.takeScreenshot(TestScreenshotOptions.of("intake_wide").withSize(1280, 720).disableCounterPrefix());
        server.runOnServer(s -> drop(s.overworld(), Vec3.atCenterOf(corner.east(3)), new ItemStack(Items.EMERALD)));
        context.waitTicks(40);
        List<ItemStack> behind = stored(server, corner.west());
        double before = server.computeOnServer(s -> all(s.overworld(), WIDE, 3) + PressureHolder.at(s.overworld(), WIDE.north()).held().amount());
        server.runOnServer(s -> s.overworld().destroyBlock(middle, false));
        context.waitTicks(5);
        double after = server.computeOnServer(s -> all(s.overworld(), WIDE, 3) + PressureHolder.at(s.overworld(), WIDE.north()).held().amount());
        boolean walls = server.computeOnServer(s -> !IntakeBlock.isJoined(s.overworld().getBlockState(middle.above()), Direction.DOWN)
            && IntakeBlock.isJoined(s.overworld().getBlockState(middle.above()), Direction.NORTH));
        int eight = server.computeOnServer(s -> intake(s.overworld(), corner).mouths().size());

        // Assert
        check(corners == 10 && size == 9 * IntakeBlockEntity.SIZE, "nine side by side are one mouth that one tank feeds: strength " + corners + ", size " + size);
        check(step == 10, "its flaps stand open a step for each strength: " + step + " at " + corners);
        check(frost == 4, "it frosts over a layer for each weight it moves: " + frost + " at " + corners);
        check(count(behind, Items.EMERALD) == 1, "each passes on what comes in at it: " + behind);
        check(eight == 8 && walls, "with one mined, the others go on as a mouth of eight with walls round the hole: " + eight);
        check(before - after < 10 * IntakeBlockEntity.SIZE && after < before, "the mined one takes its share with it, no more: " + before + " to " + after);
    }

    /** Five side by side with a barrel behind the last: in there, then that is full, then one stands behind another, and then neither. */
    private void shared(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        go(context, server, SHARED.offset(9, 6, 2), 90, 30);
        BlockPos last = SHARED.south(4), barrel = last.west(), second = SHARED.offset(-1, 0, 1);
        AABB behind = new AABB(SHARED.west(4)).expandTowards(2.9, 1, 4);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
            for (int i = 0; i < 5; i++)
                level.setBlockAndUpdate(SHARED.south(i), PressureMachines.INTAKE.defaultBlockState().setValue(IntakeBlock.FACING, Direction.EAST));
            level.setBlockAndUpdate(SHARED.above(), PressureBlocks.VACUUM_TANK.defaultBlockState());
            level.setBlockAndUpdate(SHARED.offset(4, 0, 2), Blocks.SAND.defaultBlockState());
        });
        context.waitTicks(5);

        // Act
        server.runOnServer(s -> {
            for (int i = 0; i < 5; i++)
                drop(s.overworld(), Vec3.atBottomCenterOf(SHARED.offset(3, 0, i)), new ItemStack(Items.APPLE, 2));
            Vec3 at = Vec3.atBottomCenterOf(SHARED.offset(4, 0, 1));
            ExperienceOrb orb = new ExperienceOrb(s.overworld(), at.x, at.y, at.z, 9);
            orb.setDeltaMovement(Vec3.ZERO);
            s.overworld().addFreshEntity(orb);
            pull(s.overworld(), SHARED.above(), SHARED, 9);
        });
        context.waitTicks(100);
        List<ItemStack> all = stored(server, barrel);
        server.runOnServer(s -> {
            Container inside = (Container) s.overworld().getBlockEntity(barrel);
            for (int i = 0; i < inside.getContainerSize(); i++)
                inside.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
            drop(s.overworld(), Vec3.atBottomCenterOf(SHARED.east(3)), new ItemStack(Items.CARROT, 3));
        });
        context.waitTicks(80);
        int waits = lying(server, SHARED, Items.CARROT), fellOut = server.computeOnServer(s -> loose(s.overworld(), behind).size());
        server.runOnServer(s -> s.overworld().setBlockAndUpdate(second, Blocks.BARREL.defaultBlockState()));
        context.waitTicks(60);
        List<ItemStack> next = stored(server, second);
        server.runOnServer(s -> {
            for (int i = 0; i < 5; i++)
                s.overworld().setBlockAndUpdate(SHARED.offset(-1, 0, i), (i == 3 ? Blocks.AIR : Blocks.TINTED_GLASS).defaultBlockState());
            s.overworld().getEntitiesOfClass(ItemEntity.class, behind.inflate(3), item -> true).forEach(Entity::discard);
            drop(s.overworld(), Vec3.atBottomCenterOf(SHARED.east(3)), new ItemStack(Items.EMERALD, 4));
        });
        context.waitTicks(60);
        List<Vec3> out = server.computeOnServer(s -> loose(s.overworld(), behind).stream()
            .filter(entity -> entity instanceof ItemEntity item && item.getItem().is(Items.EMERALD)).map(Entity::position).toList());

        // Assert
        check(count(all, Items.APPLE) == 10, "what any of five swallows goes into the one barrel behind them: " + all);
        check(count(all, AllItems.EXP_NUGGET) == 3 && count(all, Items.SAND) == 1, "experience and sand too: " + all);
        check(waits == 3 && fellOut == 0, "with that full it waits and does not fall out beside it: " + waits + " wait, " + fellOut + " fell out");
        check(count(next, Items.CARROT) == 3, "and goes into the next barrel with room: " + next);
        check(out.size() == 1 && Math.floor(out.getFirst().z) == SHARED.getZ() + 3, "with both barrels gone and walls behind all but one, it comes out there: " + out);
    }

    /** Ten wide and nine high, so two mouths, with a barrel behind the last of the second. */
    private void huge(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        go(context, server, HUGE.offset(12, 6, 5), 90, 20);
        BlockPos barrel = HUGE.offset(-1, 8, 9);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int i = 0; i < 90; i++)
                level.setBlockAndUpdate(HUGE.offset(0, i / 10, i % 10), PressureMachines.INTAKE.defaultBlockState().setValue(IntakeBlock.FACING, Direction.EAST));
            level.setBlockAndUpdate(HUGE.north(), PressureBlocks.VACUUM_TANK.defaultBlockState());
            level.setBlockAndUpdate(barrel, Blocks.BARREL.defaultBlockState());
        });
        context.waitTicks(5);

        // Act
        server.runOnServer(s -> {
            pull(s.overworld(), HUGE.north(), HUGE, 10);
            drop(s.overworld(), Vec3.atBottomCenterOf(HUGE.east(3)), new ItemStack(Items.DIAMOND, 6));
        });
        context.waitTicks(80);
        List<ItemStack> in = stored(server, barrel);
        boolean two = server.computeOnServer(s -> intake(s.overworld(), HUGE).leads() != intake(s.overworld(), HUGE.offset(0, 8, 9)).leads());

        // Assert
        check(two && count(in, Items.DIAMOND) == 6, "one output is enough for a wall of more than one mouth: " + in);
    }

    /** Into a full barrel, into one with room again, out of an open back, and shut by redstone. */
    private void full(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        go(context, server, FULL.offset(4, 6, 8), 30);
        BlockPos bare = FULL.north(4);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            passage(level, FULL, 8, 3);
            mouth(level, FULL, 9);
            Container barrel = (Container) level.getBlockEntity(FULL.west());
            for (int i = 0; i < barrel.getContainerSize(); i++)
                barrel.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
            barrel.setItem(3, new ItemStack(Items.APPLE, 60));
            drop(level, Vec3.atBottomCenterOf(FULL.east(5)), new ItemStack(Items.APPLE, 10));
            passage(level, bare, 8, 3);
            mouth(level, bare, 9);
            level.removeBlock(bare.west(), false);
            drop(level, Vec3.atBottomCenterOf(bare.east(5)), new ItemStack(Items.CARROT, 7));
        });

        // Act
        context.waitTicks(80);
        List<ItemStack> packed = stored(server, FULL.west());
        int left = lying(server, FULL, Items.APPLE);
        boolean told = context.computeOnClient(client -> ((IntakeBlockEntity) client.level.getBlockEntity(FULL)).isFull());
        int behind = lying(server, bare.west(2), Items.CARROT);
        server.runOnServer(s -> ((Container) s.overworld().getBlockEntity(FULL.west())).setItem(0, ItemStack.EMPTY));
        context.waitTicks(60);
        List<ItemStack> room = stored(server, FULL.west());
        boolean stillTold = context.computeOnClient(client -> ((IntakeBlockEntity) client.level.getBlockEntity(FULL)).isFull());
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(FULL.south(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            ((Container) s.overworld().getBlockEntity(FULL.west())).setItem(1, ItemStack.EMPTY);
            drop(s.overworld(), Vec3.atBottomCenterOf(FULL.east(5)), new ItemStack(Items.EMERALD));
        });
        context.waitTicks(60);
        int shut = lying(server, FULL, Items.EMERALD), flaps = context.computeOnClient(client -> flaps(client.level.getBlockEntity(FULL)).step());
        server.runOnServer(s -> s.overworld().setBlockAndUpdate(FULL.south(), Blocks.TINTED_GLASS.defaultBlockState()));
        context.waitTicks(80);
        List<ItemStack> again = stored(server, FULL.west());

        // Assert
        check(count(packed, Items.APPLE) == 64 && left == 6, "what finds no room waits at the bars: " + count(packed, Items.APPLE) + " in, " + left + " out");
        check(told && !stillTold, "goggles say so as long as there is none: " + told + ", " + stillTold);
        check(count(room, Items.APPLE) == 70, "and it goes in once there is: " + count(room, Items.APPLE));
        check(behind == 7, "with nothing behind it, it all comes out at its back: " + behind);
        check(shut == 1 && flaps == 0, "redstone shuts it: " + shut + ", flaps at " + flaps);
        check(count(again, Items.EMERALD) == 1, "and without it goes on: " + again);
    }

    /** Leaves that grew, three high, and behind them a placed one and sand, at strength 5. */
    private void leaves(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        go(context, server, TORN.offset(5, 5, 9), 25);
        BlockState grown = Blocks.OAK_LEAVES.defaultBlockState();
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            passage(level, TORN, 9, 5);
            fill(level, TORN.offset(2, 0, 0), TORN.offset(3, 2, 0), grown);
            fill(level, TORN.offset(4, 0, 0), TORN.offset(4, 0, 0), grown.setValue(LeavesBlock.PERSISTENT, true));
            fill(level, TORN.offset(5, 0, 0), TORN.offset(5, 0, 0), Blocks.SAND.defaultBlockState());
            mouth(level, TORN, 5);
        });

        // Act
        context.waitTicks(30);
        context.takeScreenshot(TestScreenshotOptions.of("intake_leaves").withSize(1280, 720).disableCounterPrefix());
        context.waitTicks(200);

        // Assert
        long[] left = server.computeOnServer(s -> new long[] {blocks(s.overworld(), TORN, state -> state == grown || state.is(Blocks.OAK_LEAVES)
            && !state.getValue(LeavesBlock.PERSISTENT)), blocks(s.overworld(), TORN, state -> state.is(Blocks.OAK_LEAVES) && state.getValue(LeavesBlock.PERSISTENT)),
            blocks(s.overworld(), TORN, state -> state.is(Blocks.SAND)), flying(s.overworld(), TORN)});
        check(left[0] == 4 && left[3] == 0, "at strength 5 it tears off the leaves before it, and leaves the four above them: " + left[0] + ", " + left[3] + " still fly");
        check(left[1] == 1 && left[2] == 1, "but no placed ones, and no sand: " + left[1] + ", " + left[2]);
    }

    /** Sand at strength 10. It is shut while some of it flies, then goes on. One that was saved in the air comes down. */
    private void dune(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        go(context, server, DUNE.offset(5, 6, 9), 25);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            passage(level, DUNE, 9, 5);
            fill(level, DUNE.offset(3, 0, 0), DUNE.offset(7, 2, 0), Blocks.SAND.defaultBlockState());
            mouth(level, DUNE, 10);
        });

        // Act
        int flew = 0;
        for (int i = 0; i < 60 && flew < 2; i++) {
            context.waitTicks(3);
            flew = server.computeOnServer(s -> flying(s.overworld(), DUNE));
        }
        context.takeScreenshot(TestScreenshotOptions.of("intake_sand").withSize(1280, 720).disableCounterPrefix());
        server.runOnServer(s -> s.overworld().setBlockAndUpdate(DUNE.south(), Blocks.REDSTONE_BLOCK.defaultBlockState()));
        context.waitTicks(60);
        int still = server.computeOnServer(s -> flying(s.overworld(), DUNE)), shut = sand(server);
        server.runOnServer(s -> s.overworld().setBlockAndUpdate(DUNE.south(), Blocks.TINTED_GLASS.defaultBlockState()));
        server.runOnServer(s -> pull(s.overworld(), DUNE, 10));
        context.waitTicks(400);
        int in = count(stored(server, DUNE.west()), Items.SAND), all = sand(server);
        BlockPos saved = DUNE.offset(3, 0, 5);
        server.runCommand("summon falling_block %d.5 %d %d.5 {BlockState:{id:\"minecraft:gravel\"},Time:1,NoGravity:1b,Tags:[\"create_elsewhere.drawn\"]}"
            .formatted(saved.getX(), saved.getY() + 3, saved.getZ()));
        context.waitTicks(40);
        boolean landed = server.computeOnServer(s -> s.overworld().getBlockState(saved).is(Blocks.GRAVEL));

        // Assert
        check(flew >= 2, "at strength 10 sand flies: " + flew);
        check(still == 0 && shut == 15, "shut in between, what flew comes down and none is lost: " + still + " fly, " + shut + " of 15");
        check(in == 15 && all == 15, "in the end all of it is in the barrel: " + in + ", " + all);
        check(landed, "one that was saved in the air falls when it is loaded");
    }

    /** The player in a passage: at 7, at 10, and crouching at 10. */
    private void player(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            passage(s.overworld(), PLAYER, 12, 3);
            mouth(s.overworld(), PLAYER, 0);
        });
        server.runCommand("gamemode survival @a");
        double[] at = new double[3];

        // Act
        for (int i = 0; i < 3; i++) {
            int now = i;
            server.runOnServer(s -> pull(s.overworld(), PLAYER, 0));
            look(server, PLAYER.getX() + 6.5, PLAYER.getY(), PLAYER.getZ() + 0.5, 90, 10);
            context.waitTicks(20);
            if (i == 2)
                context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(5);
            server.runOnServer(s -> pull(s.overworld(), PLAYER, now == 0 ? 7 : 10));
            context.waitTicks(130);
            at[i] = context.computeOnClient(client -> client.player.getX()) - PLAYER.getX();
            if (i == 1)
                context.takeScreenshot(TestScreenshotOptions.of("intake_player").withSize(1280, 720).disableCounterPrefix());
        }
        context.getInput().releaseKey(options -> options.keyShift);
        double behind = server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getX()) - PLAYER.getX();
        server.runCommand("gamemode spectator @a");

        // Assert
        check(Math.abs(at[0] - 6.5) < 0.05, "at strength 7 a player stands: " + at[0]);
        check(at[1] < 1.6, "at 10 they are drawn up to the bars: " + at[1]);
        check(at[2] > 4, "crouching they hold on: " + at[2]);
        check(Math.abs(behind - at[2]) < 0.5, "and the server knows where they are: " + behind);
    }

    /** Tank, pump, line, Regulator, line, Intake: turned down to 3, it lets go of a husk but still takes an apple. */
    private void line(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        go(context, server, LINE.offset(5, 6, 10), 25);
        BlockPos regulator = LINE.north(2);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            passage(level, LINE, 9, 3);
            level.setBlockAndUpdate(LINE.west(), Blocks.BARREL.defaultBlockState());
            level.setBlockAndUpdate(LINE, PressureMachines.INTAKE.defaultBlockState().setValue(IntakeBlock.FACING, Direction.EAST));
            pipe(level, LINE.north(1));
            level.setBlockAndUpdate(regulator, PressureBlocks.VACUUM_REGULATOR.defaultBlockState().setValue(VacuumRegulatorBlock.FACING, Direction.SOUTH));
            ((VacuumRegulatorBlockEntity) level.getBlockEntity(regulator)).set(10);
            pipe(level, LINE.north(3));
            level.setBlockAndUpdate(LINE.north(4), PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
            level.setBlockAndUpdate(LINE.offset(1, 0, -4), cogwheel());
            level.setBlockAndUpdate(LINE.offset(1, 0, -5), BuiltInRegistries.BLOCK.getValue(Identifier.parse("create:creative_motor")).defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
            ((CreativeMotorBlockEntity) level.getBlockEntity(LINE.offset(1, 0, -5))).generatedSpeed.setValue(256);
            level.setBlockAndUpdate(LINE.north(5), PressureBlocks.VACUUM_TANK.defaultBlockState());
            PressureHolder.at(level, LINE.north(5)).fill(Held.BOTTOM, 80, false);
        });
        server.runCommand("summon husk %d.5 %d %d.5 {%s}".formatted(LINE.getX() + 6, LINE.getY(), LINE.getZ(), STAYS));

        // Act
        context.waitTicks(200);
        float strong = server.computeOnServer(s -> intake(s.overworld(), LINE).pulls());
        double held = husk(server);
        server.runOnServer(s -> ((VacuumRegulatorBlockEntity) s.overworld().getBlockEntity(regulator)).set(3));
        int turned = 0;
        while (turned < 100 && server.computeOnServer(s -> intake(s.overworld(), LINE).pulls()) != 3) {
            context.waitTick();
            turned++;
        }
        context.waitTicks(100);
        float weak = server.computeOnServer(s -> intake(s.overworld(), LINE).pulls());
        server.runCommand("tp @e[type=husk] %d.5 %d %d.5".formatted(LINE.getX() + 6, LINE.getY(), LINE.getZ()));
        server.runOnServer(s -> drop(s.overworld(), Vec3.atBottomCenterOf(LINE.east(2)), new ItemStack(Items.APPLE)));
        context.waitTicks(80);
        double freed = husk(server);
        server.runOnServer(s -> ((VacuumRegulatorBlockEntity) s.overworld().getBlockEntity(regulator)).set(0));
        context.waitTicks(20);
        float shut = server.computeOnServer(s -> intake(s.overworld(), LINE).pulls());

        // Assert
        check(strong == 10, "a pump and a line feed it: " + strong);
        check(held < 1.6, "it holds a husk at its bars: " + held);
        check(turned <= 20 && weak == 3, "turned down to 3, it pulls that within a second: after " + turned + " ticks, " + weak);
        check(shut == 0, "and nothing once the Regulator is shut: " + shut);
        check(Math.abs(freed - 6.5) < 0.1, "and lets go of the husk: " + freed);
        check(count(stored(server, LINE.west()), Items.APPLE) == 1, "but still takes an apple");
    }

    /** What it uses up with nothing to do, and with a husk at its bars. Then the save. */
    private void uses(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        go(context, server, USES.offset(5, 6, 9), 25);
        server.runOnServer(s -> {
            passage(s.overworld(), USES, 9, 3);
            mouth(s.overworld(), USES, 9);
        });
        context.waitTicks(40);

        // Act
        double start = held(server, USES);
        context.waitTicks(200);
        double idle = start - held(server, USES);
        server.runCommand("summon husk %d.5 %d %d.5 {%s}".formatted(USES.getX() + 2, USES.getY(), USES.getZ(), STAYS));
        context.waitTicks(60);
        double before = held(server, USES);
        int ticks = 240;
        context.waitTicks(ticks);
        double used = before - held(server, USES);
        List<ItemStack> drops = server.computeOnServer(s -> Block.getDrops(s.overworld().getBlockState(USES), s.overworld(), USES, null));

        // Assert
        check(idle == 0, "with nothing to move it uses up nothing: " + idle);
        check(Math.abs(used - ticks / 1200D) < 0.02, "with something it uses up a tenth of a lung a minute: " + used + " in " + ticks + " ticks");
        check(drops.size() == 1 && drops.getFirst().is(PressureMachines.INTAKE.asItem()), "a mined one drops itself: " + drops);
    }

    /** A passage of glass, 1 wide, 3 high at most, that goes east from the mouth and ends in a wall. */
    private static void passage(ServerLevel level, BlockPos mouth, int longs, int high) {
        fill(level, mouth.offset(0, 0, -1), mouth.offset(longs, high - 1, 1), Blocks.TINTED_GLASS.defaultBlockState());
        fill(level, mouth.east(), mouth.offset(longs - 1, high - 2, 0), Blocks.AIR.defaultBlockState());
    }

    /** A mouth that faces east with a barrel behind it and a tank on top. */
    private static void mouth(ServerLevel level, BlockPos at, int strength) {
        level.setBlockAndUpdate(at.west(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(at, PressureMachines.INTAKE.defaultBlockState().setValue(IntakeBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(at.above(), PressureBlocks.VACUUM_TANK.defaultBlockState());
        pull(level, at, strength);
    }

    private static void pull(ServerLevel level, BlockPos mouth, int strength) {
        pull(level, mouth.above(), mouth, strength);
    }

    /** Both are full of that strength from now on. */
    private static void pull(ServerLevel level, BlockPos tank, BlockPos mouth, int strength) {
        for (BlockPos pos : List.of(tank, mouth)) {
            PressureHolder holder = PressureHolder.at(level, pos).vessel();
            holder.held().clear();
            holder.fill(strength, holder.capacity(), false);
        }
    }

    private static void pipe(ServerLevel level, BlockPos at) {
        level.setBlockAndUpdate(at, Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), level, at));
    }

    private static BlockState cogwheel() {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse("create:cogwheel")).defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
    }

    private static void fill(ServerLevel level, BlockPos from, BlockPos to, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to))
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    private static void drop(ServerLevel level, Vec3 at, ItemStack stack) {
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack, 0, 0, 0);
        item.setNeverPickUp();
        level.addFreshEntity(item);
    }

    private static IntakeBlockEntity intake(ServerLevel level, BlockPos at) {
        return (IntakeBlockEntity) level.getBlockEntity(at);
    }

    private static IntakeFlaps flaps(BlockEntity intake) {
        return (IntakeFlaps) ((IntakeBlockEntity) intake).getBehaviour(AnimationBehaviour.TYPE);
    }

    private static List<Entity> loose(ServerLevel level, AABB where) {
        return level.getEntities((Entity) null, where, entity -> entity.isAlive() && !entity.isSpectator());
    }

    /** What all blocks of a square mouth hold together. */
    private static double all(ServerLevel level, BlockPos corner, int wide) {
        double all = 0;
        for (int i = 0; i < wide * wide; i++)
            if (level.getBlockEntity(corner.offset(0, i / wide, i % wide)) instanceof IntakeBlockEntity intake)
                all += intake.held().amount();
        return all;
    }

    private static double held(TestServerContext server, BlockPos mouth) {
        return server.computeOnServer(s -> intake(s.overworld(), mouth).held().amount() + PressureHolder.at(s.overworld(), mouth.above()).held().amount());
    }

    private static double husk(TestServerContext server) {
        return server.computeOnServer(s -> loose(s.overworld(), new AABB(LINE).expandTowards(9, 1, 0)).stream().filter(entity -> !(entity instanceof ItemEntity))
            .mapToDouble(Entity::getX).findFirst().orElse(99) - LINE.getX());
    }

    private static List<ItemStack> stored(TestServerContext server, BlockPos barrel) {
        return server.computeOnServer(s -> {
            List<ItemStack> all = new ArrayList<>();
            if (s.overworld().getBlockEntity(barrel) instanceof Container inside)
                for (int i = 0; i < inside.getContainerSize(); i++)
                    if (!inside.getItem(i).isEmpty())
                        all.add(inside.getItem(i).copy());
            return all;
        });
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static int lying(TestServerContext server, BlockPos at, Item item) {
        return server.computeOnServer(s -> loose(s.overworld(), new AABB(at).inflate(1).expandTowards(9, 4, 0)).stream()
            .mapToInt(entity -> entity instanceof ItemEntity lies && lies.getItem().is(item) ? lies.getItem().getCount() : 0).sum());
    }

    private static int flying(ServerLevel level, BlockPos mouth) {
        return (int) loose(level, new AABB(mouth).inflate(6).expandTowards(9, 0, 0)).stream().filter(FallingBlockEntity.class::isInstance).count();
    }

    private static int blocks(ServerLevel level, BlockPos mouth, Predicate<BlockState> which) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(mouth, mouth.offset(9, 5, 0)))
            count += which.test(level.getBlockState(pos)) ? 1 : 0;
        return count;
    }

    /** All sand of the dune: as blocks, in the air, lying about and in the barrel. */
    private static int sand(TestServerContext server) {
        return server.computeOnServer(s -> blocks(s.overworld(), DUNE, state -> state.is(Blocks.SAND)) + flying(s.overworld(), DUNE))
            + lying(server, DUNE, Items.SAND) + count(stored(server, DUNE.west()), Items.SAND);
    }

    private static void go(ClientGameTestContext context, TestServerContext server, BlockPos to, float pitch) {
        go(context, server, to, 180, pitch);
    }

    private static void go(ClientGameTestContext context, TestServerContext server, BlockPos to, float yaw, float pitch) {
        look(server, to.getX() + 0.5, to.getY(), to.getZ() + 0.5, yaw, pitch);
        context.waitTicks(20);
    }

    private static void look(TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand("tp @a %.2f %.2f %.2f %.1f %.1f".formatted(x, y, z, yaw, pitch));
    }

    private static boolean near(float value, float wanted, float off) {
        return Math.abs(value - wanted) <= off;
    }

    private void check(boolean condition, String message) {
        if (!condition)
            failures.add(message);
    }
}
