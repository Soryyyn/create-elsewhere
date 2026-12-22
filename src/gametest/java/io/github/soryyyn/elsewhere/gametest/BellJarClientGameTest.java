package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.BellJarBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.BellJarBlockEntity;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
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
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * A Bell Jar a pump keeps at -10 atm boils three pearls into 300 mB of Unstable Matter, drawing a lung's 1 atm each;
 * a pump half as fast keeps it boiling in long stretches; at a gauge of 9 it does not start, it waits mid-cycle when its
 * pressure drops and goes on when topped up, it stops when full and a bucket empties it; hoppers put pearls in from the
 * top and the side and take none out; mined, it keeps its pressure and drops its pearls; pipes can take its Unstable
 * Matter out but not put any in.
 */
public class BellJarClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(60, 160, 60);
    private static final BlockPos RECEIVER = BASE, BOIL = BASE.east(4);
    private static final BlockPos WEAK = BASE.south(4), WAITS = BASE.south(4).east(3), FULL = BASE.south(4).east(6);
    private static final BlockPos FED = BASE.south(8).east(1), MINED = BASE.south(8).east(4), PIPED = BASE.south(8).east(7);
    private static final BlockPos SLOW = BASE.south(12).east(4);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamemode spectator @a", "time set noon"))
                server.runCommand(command);
            server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), BASE.getX() + 4.5, BASE.getY() + 3,
                BASE.getZ() - 4.5, Set.of(), 0, 25, true));
            context.waitTicks(60);
            boils(context, server);
            slowly(context, server);
            weak(context, server);
            waits(context, server);
            full(context, server);
            fed(context, server);
            mined(context, server);
            piped(context, server);
            looks(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Bell Jar test failed: " + failures);
    }

    /** A receiver at -10 atm, a line, a pump turned at 128 RPM, a line and the jar: west to east. */
    private void boils(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> line(s.overworld(), BOIL, 10, 3, -128));
        float before = server.computeOnServer(s -> receiver(s).pressure() + jar(s, BOIL).pressure());

        // Act
        context.waitTicks(50);

        // Assert
        check(server.computeOnServer(s -> jar(s, BOIL).boiling() && jar(s, BOIL).pearlCount() == 2),
            "at -10 atm it takes a pearl and boils it: " + server.computeOnServer(s -> jar(s, BOIL).pearlCount()) + " left");
        check(server.computeOnServer(s -> jar(s, BOIL).matter().millibuckets()) == 0, "nothing comes out before the cycle ends");

        // Act
        context.waitTicks(280);

        // Assert
        int made = server.computeOnServer(s -> jar(s, BOIL).matter().millibuckets());
        check(made == 300, "three pearls boil into 300 mB of Unstable Matter in 15 seconds: " + made);
        check(server.computeOnServer(s -> jar(s, BOIL).pearlCount() == 0 && !jar(s, BOIL).boiling()), "and all three pearls are used up");
        float drawn = before - server.computeOnServer(s -> receiver(s).pressure() + jar(s, BOIL).pressure());
        check(drawn > 2.95F && drawn < 3.05F, "each pearl draws a lung's 1 atm, 3 in all: " + drawn);
        int needle = server.computeOnServer(s -> s.overworld().getBlockState(BOIL).getValue(BellJarBlock.ATM));
        check(needle == 10, "the pump kept it at -10 atm, its gauge shows 10: " + needle);
    }

    /** The same line at 64 RPM, which brings a little less than a boiling pearl draws, from -9.7 atm on. */
    private void slowly(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> line(s.overworld(), SLOW, 10, 5, -64));
        context.waitTicks(5);
        server.runOnServer(s -> jar(s, SLOW).drain(0.3F, false));

        // Act
        int changes = 0, pulling = 0, low = 0;
        boolean before = true;
        for (int tick = 0; tick < 240; tick++) {
            context.waitTicks(1);
            boolean pulls = server.computeOnServer(s -> jar(s, SLOW).pulls());
            int needle = server.computeOnServer(s -> s.overworld().getBlockState(SLOW).getValue(BellJarBlock.ATM));
            changes += pulls == before ? 0 : 1;
            pulling += pulls ? 1 : 0;
            low += pulls && needle < 10 ? 1 : 0;
            before = pulls;
        }

        // Assert
        check(changes == 2 && before, "at 64 RPM it stops once, until it is full again, and boils on: " + changes + " changes in 12 seconds");
        check(pulling > 150, "and boils most of the time: " + pulling + " of 240 ticks");
        check(low == 0, "with its gauge at 10 while it boils: " + low + " ticks lower");
        check(server.computeOnServer(s -> jar(s, SLOW).matter().millibuckets()) >= 100, "and Unstable Matter comes out");
    }

    private void weak(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> jar(s.overworld(), WEAK, 9.4F).add(new ItemStack(Items.ENDER_PEARL, 2)));

        // Act
        context.waitTicks(40);

        // Assert
        int needle = server.computeOnServer(s -> s.overworld().getBlockState(WEAK).getValue(BellJarBlock.ATM));
        check(needle == 9, "a jar at -9.4 atm shows 9 on its gauge: " + needle);
        check(server.computeOnServer(s -> !jar(s, WEAK).boiling() && jar(s, WEAK).pearlCount() == 2 && jar(s, WEAK).pressure() == 9.4F),
            "and boils nothing: its pearls and pressure stay");
    }

    /** A jar on its own at -10 atm: half a pearl uses enough to drop its gauge to 9. */
    private void waits(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> jar(s.overworld(), WAITS, 10).add(new ItemStack(Items.ENDER_PEARL)));

        // Act
        context.waitTicks(100);

        // Assert
        float progress = server.computeOnServer(s -> jar(s, WAITS).progress());
        check(server.computeOnServer(s -> jar(s, WAITS).boiling()) && progress > 0.45F && progress < 0.56F,
            "alone, it boils half a pearl and waits once its gauge drops below 10: " + progress);
        int needle = server.computeOnServer(s -> s.overworld().getBlockState(WAITS).getValue(BellJarBlock.ATM));
        check(needle == 9, "its gauge shows 9 while it waits: " + needle);
        check(server.computeOnServer(s -> jar(s, WAITS).matter().millibuckets()) == 0, "and nothing comes out yet");

        // Act
        server.runOnServer(s -> jar(s, WAITS).fill(10, false));
        context.waitTicks(65);

        // Assert
        int made = server.computeOnServer(s -> jar(s, WAITS).matter().millibuckets());
        check(made == 100, "topped up, it goes on where it stopped and finishes the pearl in the other half: " + made);
    }

    private void full(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            BellJarBlockEntity jar = jar(s.overworld(), FULL, 10);
            jar.matter().add(BellJarBlockEntity.TANK);
            jar.add(new ItemStack(Items.ENDER_PEARL, 2));
        });

        // Act
        context.waitTicks(30);

        // Assert
        check(server.computeOnServer(s -> !jar(s, FULL).boiling() && jar(s, FULL).pearlCount() == 2), "with 1000 mB in it, it is full and boils nothing");

        // Act
        ItemStack held = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            FakePlayer player = FakePlayer.get(level);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
            level.getBlockState(FULL).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(FULL), Direction.UP, FULL, false));
            return player.getMainHandItem().copy();
        });
        context.waitTicks(30);

        // Assert
        check(held.is(ElsewhereFluids.BUCKET_OF_UNSTABLE_MATTER), "an empty bucket used on it comes back full of Unstable Matter: " + held);
        int left = server.computeOnServer(s -> jar(s, FULL).matter().millibuckets());
        check(left == 0, "and takes all 1000 mB: " + left);
        check(server.computeOnServer(s -> jar(s, FULL).boiling() && jar(s, FULL).pearlCount() == 1), "with room again, it boils the next pearl");
    }

    private void fed(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            jar(level, FED, 0);
            level.setBlockAndUpdate(FED.above(), Blocks.HOPPER.defaultBlockState());
            ((HopperBlockEntity) level.getBlockEntity(FED.above())).setItem(0, new ItemStack(Items.ENDER_PEARL, 4));
            level.setBlockAndUpdate(FED.west(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
            ((HopperBlockEntity) level.getBlockEntity(FED.west())).setItem(0, new ItemStack(Items.ENDER_PEARL, 3));
            level.setBlockAndUpdate(FED.below(), Blocks.HOPPER.defaultBlockState());
        });

        // Act
        context.waitTicks(60);

        // Assert
        int pearls = server.computeOnServer(s -> jar(s, FED).pearlCount());
        check(pearls == 7, "hoppers on top and at a side put their pearls in: " + pearls);
        int below = server.computeOnServer(s -> ((HopperBlockEntity) s.overworld().getBlockEntity(FED.below())).countItem(Items.ENDER_PEARL));
        check(below == 0, "a hopper under it takes none out: " + below);
    }

    private void mined(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> jar(s.overworld(), MINED, 7.5F).add(new ItemStack(Items.ENDER_PEARL, 3)));

        // Act
        List<ItemStack> drops = server.computeOnServer(s -> Block.getDrops(s.overworld().getBlockState(MINED), s.overworld(), MINED,
            s.overworld().getBlockEntity(MINED)));
        int pearls = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            level.destroyBlock(MINED, false);
            return level.getEntitiesOfClass(ItemEntity.class, new AABB(MINED).inflate(1.5)).stream()
                .filter(item -> item.getItem().is(Items.ENDER_PEARL)).mapToInt(item -> item.getItem().getCount()).sum();
        });
        float placed = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            level.setBlockAndUpdate(MINED, PressureMachines.BELL_JAR.defaultBlockState());
            level.getBlockEntity(MINED).applyComponentsFromItemStack(drops.getFirst());
            return jar(s, MINED).pressure();
        });

        // Assert
        float kept = drops.isEmpty() ? -1 : drops.getFirst().getOrDefault(ElsewhereDataComponents.STORED_PRESSURE, 0F);
        check(drops.size() == 1 && drops.getFirst().is(PressureMachines.BELL_JAR.asItem()) && kept == 7.5F,
            "a mined jar keeps its pressure on its item: " + drops);
        check(placed == 7.5F, "and has it again when placed: " + placed);
        check(pearls == 3, "its pearls drop when it is broken: " + pearls);
    }

    private void piped(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> jar(s.overworld(), PIPED, 0).matter().add(300));

        // Act
        long[] moved = server.computeOnServer(s -> {
            Storage<FluidVariant> storage = FluidStorage.SIDED.find(s.overworld(), PIPED, Direction.EAST);
            if (storage == null)
                return new long[] {-1, -1};
            try (Transaction transaction = Transaction.openOuter()) {
                long out = storage.extract(FluidVariant.of(ElsewhereFluids.UNSTABLE_MATTER), FluidConstants.BUCKET / 10, transaction);
                long in = storage.insert(FluidVariant.of(ElsewhereFluids.UNSTABLE_MATTER), FluidConstants.BUCKET, transaction);
                transaction.commit();
                return new long[] {out, in};
            }
        });

        // Assert
        check(moved[0] == FluidConstants.BUCKET / 10, "a pipe at its side takes Unstable Matter out: " + moved[0]);
        check(moved[1] == 0, "but can't put any in: " + moved[1]);
        int left = server.computeOnServer(s -> jar(s, PIPED).matter().millibuckets());
        check(left == 200, "it holds 100 mB less: " + left);
    }

    private void looks(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            BellJarBlockEntity jar = jar(s, BOIL);
            jar.matter().add(300);
            jar.add(new ItemStack(Items.ENDER_PEARL, 4));
            for (int x = -1; x <= 1; x++)
                level.setBlockAndUpdate(BOIL.offset(x * 2, 2, -1), Blocks.LIGHT.defaultBlockState());
            s.getPlayerList().getPlayers().getFirst().teleportTo(level, BOIL.getX() + 0.5, BOIL.getY() - 0.2, BOIL.getZ() - 1.6, Set.of(), 0, 24,
                true);
        });
        context.runOnClient(mc -> {
            if (!mc.gui.hud.isHidden())
                mc.gui.hud.toggle();
        });

        // Act
        context.waitTicks(60);

        // Assert
        check(server.computeOnServer(s -> jar(s, BOIL).boiling()), "it is boiling for the picture");
        context.takeScreenshot(TestScreenshotOptions.of("bell_jar_boiling").withSize(1280, 720).disableCounterPrefix());
        context.runOnClient(mc -> mc.gui.hud.toggle());
    }

    /** A full receiver, a line, a pump turned so fast, a line and the jar, west to east, with the jar there. */
    private static void line(ServerLevel level, BlockPos jar, float pressure, int pearls, int rpm) {
        BlockPos receiver = jar.west(4), pump = jar.west(2);
        level.setBlockAndUpdate(receiver, PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
        ((VacuumReceiverBlockEntity) level.getBlockEntity(receiver)).fill(VacuumReceiverBlockEntity.SIZE * 10, false);
        jar(level, jar, pressure).add(new ItemStack(Items.ENDER_PEARL, pearls));
        for (BlockPos pipe : List.of(receiver.east(), pump.east()))
            level.setBlockAndUpdate(pipe, PressureBlocks.VACUUM_LINE.defaultBlockState());
        level.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
        turn(level, pump, rpm);
    }

    /** A Bell Jar placed there, holding so much pressure. */
    private static BellJarBlockEntity jar(ServerLevel level, BlockPos at, float pressure) {
        level.setBlockAndUpdate(at, PressureMachines.BELL_JAR.defaultBlockState());
        BellJarBlockEntity jar = (BellJarBlockEntity) level.getBlockEntity(at);
        jar.fill(pressure, false);
        return jar;
    }

    private static BellJarBlockEntity jar(MinecraftServer server, BlockPos at) {
        return (BellJarBlockEntity) server.overworld().getBlockEntity(at);
    }

    private static VacuumReceiverBlockEntity receiver(MinecraftServer server) {
        return (VacuumReceiverBlockEntity) server.overworld().getBlockEntity(RECEIVER);
    }

    /**
     * Turns the pump at {@code pump}, which runs along x, through a cogwheel beside it to the north and a creative motor west of
     * that. The cog turns the pump the other way to the motor.
     */
    private static void turn(ServerLevel level, BlockPos pump, int rpm) {
        BlockPos cog = pump.north(), motor = cog.west();
        level.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        ((CreativeMotorBlockEntity) level.getBlockEntity(motor)).generatedSpeed.setValue(rpm);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
