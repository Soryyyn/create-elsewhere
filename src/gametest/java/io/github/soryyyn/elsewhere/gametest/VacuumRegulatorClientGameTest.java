package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.foundation.blockEntity.ValueSettingsScreen;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.RegulatorGoggles;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.Seed;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * What comes in at a regulator's back comes out at its front at the strength it is set to, one for one, or as it comes in where that is
 * weaker. It keeps nothing at its front, so a turned one gives the new strength at once. It keeps to that until the tank at its back is
 * empty. A pump may pump straight into it, and an engine sit right on it. The player sets it with Create's value box. However they stood
 * when they placed it, it turns its back to where the vacuum comes from, until a wrench turns it.
 */
public class VacuumRegulatorClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Above the void, where a lung does not fill by itself. */
    private static final BlockPos BARE = new BlockPos(3600, 10, 0), TANK = BARE.south(5), WEAK = BARE.south(10), FALLS = BARE.south(15),
        PUMPED = BARE.south(22), RUNS = BARE.south(27), STANDS = BARE.south(32), HAND = BARE.north(8);
    private static final BlockPos PLACED = BARE.above(8), LATER = PLACED.south(8), FED = PLACED.south(16), WRENCHED = PLACED.south(20), ALIKE = PLACED.south(24),
        DRY = PLACED.south(28), GROWS = PLACED.south(32);
    private static final int REGULATOR = 2;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false", "gamemode spectator @a"))
                server.runCommand(command);
            look(server, BARE.getX() + 4.5, BARE.getY() + 6, BARE.getZ() - 5, 0, 40);
            context.waitTicks(60);
            bareLine(context, server);
            withTank(context, server);
            tooWeak(context, server);
            falls(context, server);
            pumped(context, server);
            engine(context, server);
            stands(context, server);
            saved(server);
            placed(context, server);
            turnsLater(context, server);
            turnsOnce(context, server);
            wrenched(context, server);
            byHand(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Vacuum regulator test failed: " + failures);
    }

    /** A tank, a line, the regulator and two lines that end in the air. */
    private void bareLine(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            run(end(s), BARE, 80, 0);
            pipes(end(s), BARE.east(3), BARE.east(4));
        });
        context.waitTicks(30);
        List<Integer> closed = strengths(server, BARE.east(4));

        // Act
        set(server, BARE, 10);
        context.waitTicks(5);
        List<Integer> open = strengths(server, BARE.east(4));
        set(server, BARE, 4);
        context.waitTicks(5);
        List<Integer> four = strengths(server, BARE.east(4));
        set(server, BARE, 0);
        context.waitTicks(5);
        List<Integer> none = strengths(server, BARE.east(4));

        // Assert
        check(closed.isEmpty() && none.isEmpty(), "set to 0, it lets nothing through: " + closed + ", " + none);
        check(open.equals(List.of(10)) && four.equals(List.of(4)), "the line at its front has the strength it is set to at once: " + open + ", " + four);
        check(held(server, BARE) == 80, "a line with nothing on it takes nothing from the tank at its back: " + held(server, BARE));
    }

    private static int frost(TestServerContext server, BlockPos at) {
        return server.computeOnServer(s -> end(s).getBlockState(at).getValue(Frost.LEVEL));
    }

    /** The same with a tank at its front. */
    private void withTank(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            run(end(s), TANK, 80, 6);
            pipes(end(s), TANK.east(3));
            tank(end(s), TANK.east(4), 0);
        });
        context.waitTicks(130);

        // Act
        float filled = held(server, TANK.east(4)), back = held(server, TANK);
        int strength = holds(server, TANK.east(4)), frost = frost(server, TANK.east(3)), behind = frost(server, TANK.east()), itself = frost(server, TANK.east(2));
        set(server, TANK, 2);
        context.waitTicks(60);
        float stays = held(server, TANK.east(4)), kept = held(server, TANK);
        server.runOnServer(s -> PressureHolder.at(end(s), TANK.east(4)).drain(80));
        context.waitTicks(60);
        float again = held(server, TANK.east(4));
        int weaker = holds(server, TANK.east(4));

        // Assert
        check(near(filled, 130 * VacuumRegulatorBlockEntity.RATE, 0.15F), "a tank at its front fills as fast as from a pump at 256 RPM: " + filled);
        check(strength == 6 && near(filled + back, 80, 0.01F), "with strength 6, and as much as goes in comes out: " + strength + ", " + filled + " + " + back);
        check(frost == 2 && behind == 4 && itself == 4, "the line at its front has the frost of strength 6, the one at its back and itself that of 10: "
            + frost + ", " + behind + ", " + itself);
        check(near(stays, filled, 0.1F) && near(kept, back, 0.1F), "set to 2, that tank keeps what it holds and gets no more: " + filled + " to " + stays
            + ", " + back + " to " + kept);
        check(weaker == 2 && near(again, 60 * VacuumRegulatorBlockEntity.RATE, 0.15F), "once it is empty, strength 2 goes in: " + again + " of strength " + weaker);
    }

    /** What comes in is weaker than what it is set to. */
    private void tooWeak(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            run(end(s), WEAK, 24, 8);
            Vacuums.put(end(s), WEAK, 3, 24);
            pipes(end(s), WEAK.east(3));
            tank(end(s), WEAK.east(4), 0);
        });

        // Act
        context.waitTicks(80);
        int weak = holds(server, WEAK.east(4));
        String goggles = goggles(context, WEAK.east(REGULATOR));

        // Assert
        check(weak == 3, "set to 8 behind a tank at strength 3, it never makes that stronger: " + weak);
        check(goggles.contains("Vacuum: 3") && goggles.contains("Only 3 comes in"), "and goggles say so: " + goggles);
    }

    /** A tank at strength 10 that runs empty: a pump draws on the line behind the regulator all the time. */
    private void falls(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            run(end(s), FALLS, 6, 4);
            pipes(end(s), FALLS.east(3));
            pump(end(s), FALLS.east(4), 128);
            for (int i = 0; i < 3; i++)
                tank(end(s), FALLS.offset(5, i, 0), 0);
        });
        context.waitTicks(5);
        List<List<Integer>> seen = new ArrayList<>();

        // Act
        for (int i = 0; i < 100 && held(server, FALLS) > 0; i++) {
            seen.add(strengths(server, FALLS.east(3)));
            context.waitTicks(10);
        }
        context.waitTicks(20);

        // Assert
        float moved = held(server, FALLS.east(5));
        check(seen.size() > 5 && seen.stream().distinct().toList().equals(List.of(List.of(4))), "until the tank at its back is empty, the line at its front has strength 4: "
            + seen);
        check(strengths(server, FALLS.east(3)).isEmpty(), "then it has none: " + strengths(server, FALLS.east(3)));
        check(near(moved, 6, 0.1F) && holds(server, FALLS.east(5)) == 4, "all of it is in the tank behind the pump, at strength 4: " + moved);
    }

    /** A tank, a pump and a line that ends at the regulator, with nothing between them to hold anything. */
    private void pumped(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            tank(end(s), PUMPED, 80);
            pump(end(s), PUMPED.east(), 256);
            pipes(end(s), PUMPED.east(2));
            regulator(end(s), PUMPED.east(3), Direction.EAST, 6);
            pipes(end(s), PUMPED.east(4), PUMPED.east(5));
        });

        // Act
        context.waitTicks(120);
        List<Integer> six = strengths(server, PUMPED.east(5));
        float left = held(server, PUMPED);
        context.waitTicks(20);

        // Assert
        check(six.equals(List.of(6)), "a pump that pumps straight into a regulator feeds it: " + six);
        check(near(80 - left, 2, 0.05F), "until its back is full, a fifth of a lung: " + (80 - left));
        check(held(server, PUMPED) == left, "then the pump stands idle");
        List<Integer> before = strengths(server, PUMPED.east(2)), shown = context.computeOnClient(client -> LineRun.of(client.level, PUMPED.east(2)).strengths(client.level));
        check(before.equals(List.of(10)) && shown.equals(before), "goggles on the line between them show what the pump brings: " + before + ", " + shown);
        boolean joined = server.computeOnServer(s -> VacuumLineBlock.isOpenAt(end(s).getBlockState(PUMPED.east(2)), Direction.EAST)
            && VacuumLineBlock.isOpenAt(end(s).getBlockState(PUMPED.east(4)), Direction.WEST));
        check(joined, "lines join it at both ends");
    }

    /** An engine right on the regulator's front. */
    private void engine(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            run(end(s), RUNS, 80, 7);
            end(s).setBlockAndUpdate(RUNS.east(3), PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        });

        // Act
        context.waitTicks(30);
        int seven = strength(server, RUNS.east(3));
        float before = held(server, RUNS);
        set(server, RUNS, 2);
        context.waitTicks(20);
        int two = strength(server, RUNS.east(3));
        context.waitTicks(580);
        float used = before - held(server, RUNS);
        set(server, RUNS, 0);
        context.waitTicks(20);
        int none = strength(server, RUNS.east(3));

        // Assert
        check(seven == 7 && two == 2 && none == 0, "an engine on it is as strong as it is set, within a second: " + seven + ", " + two + ", " + none);
        check(near(used, 1, 0.02F), "and uses 2 a minute of what is at its back, however weak it is set: " + used);
    }

    /** One that lets vacuum down, with its wheel to the south, and lines at its ends and beside it. */
    private void stands(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            tank(end(s), STANDS.above(2), 80);
            pipes(end(s), STANDS.above());
            end(s).setBlockAndUpdate(STANDS, PressureBlocks.VACUUM_REGULATOR.defaultBlockState().setValue(VacuumRegulatorBlock.FACING, Direction.DOWN)
                .setValue(VacuumRegulatorBlock.WHEEL, Direction.SOUTH));
            ((VacuumRegulatorBlockEntity) end(s).getBlockEntity(STANDS)).set(5);
            pipes(end(s), STANDS.below(), STANDS.east(), STANDS.east(2));
        });

        // Act
        context.waitTicks(60);

        // Assert
        List<Integer> down = strengths(server, STANDS.below());
        check(down.equals(List.of(5)), "one that stands works as one that lies: " + down);
        List<BlockPos> beside = server.computeOnServer(s -> LineRun.of(end(s), STANDS.east()).holders());
        check(beside.isEmpty(), "a line at its side does not join it: " + beside);
    }

    private void saved(TestServerContext server) {
        // Arrange
        set(server, TANK, 7);

        // Act
        boolean settled = server.computeOnServer(s -> end(s).getBlockEntity(TANK.east(REGULATOR)).saveWithFullMetadata(s.registryAccess()).getBooleanOr("Settled", false));
        int[] read = server.computeOnServer(s -> {
            BlockEntity there = end(s).getBlockEntity(TANK.east(REGULATOR));
            CompoundTag saved = there.saveWithFullMetadata(s.registryAccess());
            VacuumRegulatorBlockEntity again = (VacuumRegulatorBlockEntity) BlockEntity.loadStatic(TANK, there.getBlockState(), saved, s.registryAccess());
            VacuumRegulatorBlockEntity placed = new VacuumRegulatorBlockEntity(TANK, there.getBlockState());
            return new int[] {again.set(), placed.set()};
        });
        List<ItemStack> drops = server.computeOnServer(s -> Block.getDrops(end(s).getBlockState(TANK.east(REGULATOR)), end(s), TANK.east(REGULATOR), null));

        // Assert
        check(read[0] == 7, "a saved one keeps what it is set to: " + read[0]);
        check(settled, "and that it has found out which way round it goes");
        check(read[1] == 10, "a new one is wide open, so it never empties what it is put behind: " + read[1]);
        check(drops.size() == 1 && drops.getFirst().is(PressureBlocks.VACUUM_REGULATOR.asItem()), "a mined one drops itself: " + drops);
    }

    /** The player puts it into a finished line, from each side of it. */
    private void placed(ClientGameTestContext context, TestServerContext server) {
        for (int yaw : new int[] {90, -90, 0, 180}) {
            // Arrange
            server.runCommand("gamemode creative @a");
            server.runOnServer(s -> {
                for (int x = -1; x <= 5; x++)
                    end(s).setBlockAndUpdate(PLACED.offset(x, -1, 0), Blocks.SMOOTH_STONE.defaultBlockState());
                for (int x = 0; x <= 4; x++)
                    end(s).setBlockAndUpdate(PLACED.east(x), Blocks.AIR.defaultBlockState());
                tank(end(s), PLACED, 80);
                pipes(end(s), PLACED.east(), PLACED.east(3), PLACED.east(4));
            });

            // Act
            server.runOnServer(s -> place(end(s), PLACED.east(REGULATOR), yaw));
            context.waitTicks(80);
            List<Integer> ten = strengths(server, PLACED.east(4));
            set(server, PLACED, 4);
            context.waitTicks(5);
            List<Integer> four = strengths(server, PLACED.east(4));
            boolean hissed = hisses(server, PLACED);
            context.waitTicks(30);

            // Assert
            check(ten.equals(List.of(10)), "placed by a player who looks to " + yaw + ", it lets the tank pull on the line behind it: " + ten);
            check(four.equals(List.of(4)), "turned down to 4 the line follows: " + four);
            check(hissed && !hisses(server, PLACED), "for a moment it hisses, then it is quiet");
            check(held(server, PLACED) == 80, "and the tank keeps what it has: " + held(server, PLACED));
        }
        server.runCommand("gamemode spectator @a");
    }

    /** With its front to where a tank and a pump will stand, but before they do. */
    private void turnsLater(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            regulator(end(s), LATER.east(REGULATOR), Direction.WEST, 4);
            pipes(end(s), LATER.east(3), LATER.east(4));
            regulator(end(s), FED.east(3), Direction.WEST, 6);
            pipes(end(s), FED.east(4), FED.east(5));
        });
        context.waitTicks(30);
        Direction waits = front(server, LATER.east(REGULATOR));

        // Act
        server.runOnServer(s -> {
            tank(end(s), LATER, 80);
            pipes(end(s), LATER.east());
            tank(end(s), FED, 80);
            pump(end(s), FED.east(), 256);
            pipes(end(s), FED.east(2));
        });
        context.waitTicks(120);

        // Assert
        List<Integer> four = strengths(server, LATER.east(4)), six = strengths(server, FED.east(5));
        check(waits == Direction.WEST, "with no vacuum anywhere it stays as it was placed: " + waits);
        check(four.equals(List.of(4)) && held(server, LATER) == 80, "once a tank stands at its front it turns round: " + four + ", " + held(server, LATER));
        check(six.equals(List.of(6)), "and once a pump pumps towards it: " + six);
    }

    /** What pulls alike on both sides, a tank that runs dry, and a machine that holds vacuum but gives none. */
    private void turnsOnce(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            tank(end(s), ALIKE, 80);
            tank(end(s), ALIKE.east(4), 80);
            tank(end(s), ALIKE.east(4).above(), 80);
            run(end(s), DRY, 80, 10);
            pipes(end(s), DRY.east(3));
            tank(end(s), DRY.east(4), 40);
            end(s).setBlockAndUpdate(GROWS.east(), PressureMachines.CRYSTALLIZATION_CHAMBER.defaultBlockState());
            ((CrystallizationChamberBlockEntity) end(s).getBlockEntity(GROWS.east())).add(new ItemStack(DepthsItems.UMBRITE_DUST));
            PressureHolder.at(end(s), GROWS.east()).fill(Seed.UMBRITE.strength, 10, false);
            regulator(end(s), GROWS.east(REGULATOR), Direction.WEST, 10);
        });
        context.waitTicks(30);

        // Act
        server.runOnServer(s -> {
            regulator(end(s), ALIKE.east(REGULATOR), Direction.EAST, 10);
            pipes(end(s), ALIKE.east(), ALIKE.east(3));
            PressureHolder.at(end(s), DRY).drain(80);
        });
        context.waitTicks(40);

        // Assert
        check(front(server, ALIKE.east(REGULATOR)) == Direction.WEST, "where both sides pull alike, the bigger one is taken for the source");
        check(front(server, DRY.east(REGULATOR)) == Direction.EAST, "one that let vacuum through stays as it is when its tank runs dry");
        check(front(server, GROWS.east(REGULATOR)) == Direction.WEST, "a chamber at its front gives no vacuum, so it is no source");
        String dry = goggles(context, DRY.east(REGULATOR));
        check(dry.contains("No vacuum"), "goggles say when nothing comes in: " + dry);
    }

    private void wrenched(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            regulator(end(s), WRENCHED.east(REGULATOR), Direction.WEST, 10);
            pipes(end(s), WRENCHED.east(3));
        });
        server.runCommand("gamemode creative @a");
        context.waitTicks(5);

        // Act
        server.runOnServer(s -> {
            BlockPos at = WRENCHED.east(REGULATOR);
            VacuumRegulatorBlock block = (VacuumRegulatorBlock) PressureBlocks.VACUUM_REGULATOR;
            for (int i = 0; i < 2; i++)
                block.onWrenched(end(s).getBlockState(at), new UseOnContext(player(s), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
            tank(end(s), WRENCHED, 80);
            pipes(end(s), WRENCHED.east());
        });
        context.waitTicks(40);

        // Assert
        check(front(server, WRENCHED.east(REGULATOR)) == Direction.WEST, "one that a wrench has turned stays that way, whatever stands at its front");
        server.runCommand("gamemode spectator @a");
    }

    /** The player holds the use button on its gauge, moves to 4 and lets go. */
    private void byHand(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            for (int x = -2; x <= 8; x++)
                for (int z = -4; z <= 1; z++)
                    end(s).setBlockAndUpdate(HAND.offset(x, -1, z), Blocks.SMOOTH_STONE.defaultBlockState());
            run(end(s), HAND, 80, 10);
            pipes(end(s), HAND.east(3));
            pump(end(s), HAND.east(4), 0);
            end(s).setBlockAndUpdate(HAND.offset(2, 3, -2), Blocks.LIGHT.defaultBlockState());
        });
        server.runCommand("gamemode creative @a");
        look(server, HAND.getX() + 2.5, HAND.getY(), HAND.getZ() - 1.4, 0, 45);
        context.waitTicks(40);
        context.takeScreenshot(TestScreenshotOptions.of("vacuum_regulator").withSize(1280, 720).disableCounterPrefix());

        // Act
        context.getInput().holdKey(options -> options.keyUse);
        context.waitTicks(12);
        double[] at = context.computeOnClient(client -> {
            if (!(client.gui.screen() instanceof ValueSettingsScreen screen))
                return null;
            Vec2 four = screen.getCoordinateOfValue(0, 4);
            double scale = client.getWindow().getScreenWidth() / (double) client.getWindow().getGuiScaledWidth();
            return new double[] {four.x * scale, four.y * scale};
        });
        if (at != null) {
            context.getInput().setCursorPos(at[0], at[1]);
            context.waitTicks(3);
            context.takeScreenshot(TestScreenshotOptions.of("vacuum_regulator_set").withSize(1280, 720).disableCounterPrefix());
        }
        context.getInput().releaseKey(options -> options.keyUse);
        context.waitTicks(5);
        context.takeScreenshot(TestScreenshotOptions.of("vacuum_regulator_hisses").withSize(1280, 720).disableCounterPrefix());
        context.waitTicks(50);

        // Assert
        int set = server.computeOnServer(s -> ((VacuumRegulatorBlockEntity) end(s).getBlockEntity(HAND.east(REGULATOR))).set());
        check(at != null, "holding the use button on its gauge opens Create's value box");
        check(set == 4, "letting go at 4 sets it to that: " + set);
        int shown = context.computeOnClient(client -> ((VacuumRegulatorBlockEntity) client.level.getBlockEntity(HAND.east(REGULATOR))).goesOut());
        check(shown == 4, "and its gauge shows what goes out: " + shown);
    }

    /** From west to east a tank that holds so much, a line and the regulator. */
    private static void run(ServerLevel end, BlockPos at, float amount, int set) {
        tank(end, at, amount);
        pipes(end, at.east());
        regulator(end, at.east(REGULATOR), Direction.EAST, set);
    }

    private static void regulator(ServerLevel end, BlockPos at, Direction front, int set) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_REGULATOR.defaultBlockState().setValue(VacuumRegulatorBlock.FACING, front));
        ((VacuumRegulatorBlockEntity) end.getBlockEntity(at)).set(set);
    }

    /** By a player who looks down at that place from three blocks away, that way. */
    private static void place(ServerLevel end, BlockPos at, int yaw) {
        ServerPlayer player = player(end.getServer());
        Vec3 floor = Vec3.atBottomCenterOf(at), eyes = floor.subtract(Vec3.directionFromRotation(35, yaw).scale(3));
        player.teleportTo(end, eyes.x, eyes.y - player.getEyeHeight(), eyes.z, Set.of(), yaw, 35, true);
        ItemStack regulator = new ItemStack(PressureBlocks.VACUUM_REGULATOR);
        player.setItemInHand(InteractionHand.MAIN_HAND, regulator);
        regulator.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(floor, Direction.UP, at.below(), false)));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static Direction front(TestServerContext server, BlockPos regulator) {
        return server.computeOnServer(s -> end(s).getBlockState(regulator).getValue(VacuumRegulatorBlock.FACING));
    }

    private static boolean hisses(TestServerContext server, BlockPos run) {
        return server.computeOnServer(s -> ((VacuumRegulatorBlockEntity) end(s).getBlockEntity(run.east(REGULATOR))).hisses());
    }

    private static String goggles(ClientGameTestContext context, BlockPos regulator) {
        return context.computeOnClient(client -> {
            List<Component> lines = new ArrayList<>();
            new RegulatorGoggles((VacuumRegulatorBlockEntity) client.level.getBlockEntity(regulator)).addToGoggleTooltip(lines, false);
            return String.join(" | ", lines.stream().map(Component::getString).toList());
        });
    }

    private static void set(TestServerContext server, BlockPos run, int strength) {
        server.runOnServer(s -> ((VacuumRegulatorBlockEntity) end(s).getBlockEntity(run.east(REGULATOR))).set(strength));
    }

    private static List<Integer> strengths(TestServerContext server, BlockPos line) {
        return server.computeOnServer(s -> LineRun.of(end(s), line).strengths(end(s)));
    }

    private static float held(TestServerContext server, BlockPos holder) {
        return server.computeOnServer(s -> PressureHolder.at(end(s), holder).amount());
    }

    /** The strength of what it holds. */
    private static int holds(TestServerContext server, BlockPos holder) {
        return server.computeOnServer(s -> PressureHolder.at(end(s), holder).strength());
    }

    private static int strength(TestServerContext server, BlockPos engine) {
        return server.computeOnServer(s -> ((AtmosphericEngineBlockEntity) end(s).getBlockEntity(engine)).strength());
    }

    /** Of vacuum from the bottom of the void. */
    private static void tank(ServerLevel end, BlockPos at, float amount) {
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_TANK.defaultBlockState());
        Vacuums.put(end, at, Held.BOTTOM, amount);
    }

    /** Joined to what is there already, as a player's are. */
    private static void pipes(ServerLevel end, BlockPos... at) {
        for (BlockPos pipe : at)
            end.setBlockAndUpdate(pipe, Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), end, pipe));
    }

    /** A pump to the east, turned through a cogwheel beside it by a creative motor. */
    private static void pump(ServerLevel end, BlockPos at, int rpm) {
        BlockPos cog = at.south(), motor = cog.east();
        end.setBlockAndUpdate(at, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
        end.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        ((CreativeMotorBlockEntity) end.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private static ServerLevel end(MinecraftServer server) {
        return server.getLevel(Level.END);
    }

    private static void look(TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(end(s), x, y, z, Set.of(), yaw, pitch, true));
    }

    private static boolean near(float is, float wanted, float by) {
        return Math.abs(is - wanted) <= by;
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
