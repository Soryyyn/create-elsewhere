package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.DecompressorHood;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumReceiverBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressorBlockEntity;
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
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.slf4j.Logger;

/**
 * A Decompressor a pump keeps at -10 atm turns three pearls in the Basin two blocks below it into 300 mB of Unstable
 * Matter, a stroke and a lung's 1 atm each; a pump half as fast keeps it at work in long stretches; at -9 atm it
 * does not start, it waits with its hood down when its pressure drops and goes on when topped up; it leaves a full Basin
 * and what has no recipe alone, and lets go when its Basin is taken away; saved in the middle of a stroke, it goes on
 * there; mined, it keeps its pressure. Frost grows on its hood as it fills, the thickest only at a full -10 atm.
 */
public class DecompressorClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(60, 160, 60);
    private static final BlockPos RECEIVER = BASE, WORKS = BASE.east(4);
    private static final BlockPos WEAK = BASE.south(4), WAITS = BASE.south(4).east(3), FULL = BASE.south(4).east(6);
    private static final BlockPos COBBLE = BASE.south(8).east(1), MINED = BASE.south(8).east(4), TAKEN = BASE.south(8).east(7);
    private static final BlockPos SLOW = BASE.south(12).east(4), SAVED = BASE.south(12).east(7), FROST = BASE.south(16);
    private static final int STROKE = 100;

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
            works(context, server);
            slowly(context, server);
            weak(context, server);
            waits(context, server);
            leavesAlone(context, server);
            taken(context, server);
            saved(context, server);
            mined(server);
            frosts(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Decompressor test failed: " + failures);
    }

    /** A receiver at -10 atm, a line, a pump turned at 128 RPM, a line and the Decompressor: west to east. */
    private void works(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> line(s.overworld(), WORKS, 3, -128));
        float before = server.computeOnServer(s -> receiver(s).pressure() + at(s, WORKS).pressure());

        // Act
        context.waitTicks(50);

        // Assert
        check(server.computeOnServer(s -> at(s, WORKS).working()), "at -10 atm its hood is down on the Basin and pulls");
        check(server.computeOnServer(s -> matter(s, WORKS)) == 0, "nothing comes out before the stroke ends");

        // Act
        context.waitTicks(3 * STROKE - 30);

        // Assert
        int made = server.computeOnServer(s -> matter(s, WORKS));
        check(made == 300, "three pearls become 300 mB of Unstable Matter in 15 seconds: " + made);
        check(server.computeOnServer(s -> pearls(s, WORKS)) == 0, "and all three pearls are used up");
        check(server.computeOnServer(s -> !at(s, WORKS).lowered()), "and the hood stays up over a Basin without pearls");
        float drawn = before - server.computeOnServer(s -> receiver(s).pressure() + at(s, WORKS).pressure());
        check(drawn > 2.95F && drawn < 3.05F, "each pearl draws a lung's 1 atm, 3 in all: " + drawn);
    }

    /** The same line at 64 RPM, which brings a little less than a stroke draws, from -9.7 atm on. */
    private void slowly(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> line(s.overworld(), SLOW, 5, -64));
        context.waitTicks(5);
        server.runOnServer(s -> at(s, SLOW).drain(0.3F));

        // Act
        int changes = 0, low = 0;
        boolean before = true;
        for (int tick = 0; tick < 240; tick++) {
            context.waitTicks(1);
            boolean pulls = server.computeOnServer(s -> at(s, SLOW).pulls());
            int needle = server.computeOnServer(s -> PressureHolder.needle(at(s, SLOW).atm()));
            changes += pulls == before ? 0 : 1;
            low += pulls && needle < 10 ? 1 : 0;
            before = pulls;
        }

        // Assert
        check(changes <= 4, "at 64 RPM it does not stop and start every tick: " + changes + " changes in 12 seconds");
        check(low == 0, "it is at -9.5 atm or more whenever it pulls: " + low + " ticks lower");
        check(server.computeOnServer(s -> matter(s, SLOW)) >= 100, "and Unstable Matter comes out");
    }

    private void weak(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> place(s.overworld(), WEAK, 9.4F, new ItemStack(Items.ENDER_PEARL, 2)));

        // Act
        context.waitTicks(40);

        // Assert
        check(server.computeOnServer(s -> !at(s, WEAK).lowered() && pearls(s, WEAK) == 2 && at(s, WEAK).pressure() == 9.4F),
            "at -9.4 atm its hood stays up: its pearls and pressure stay");
    }

    /** A Decompressor on its own at -10 atm: half a stroke uses enough to drop it below -9.5. */
    private void waits(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> place(s.overworld(), WAITS, 10, new ItemStack(Items.ENDER_PEARL)));

        // Act
        context.waitTicks(120);

        // Assert
        float progress = server.computeOnServer(s -> at(s, WAITS).progress());
        check(server.computeOnServer(s -> at(s, WAITS).lowered() && !at(s, WAITS).pulls()) && progress > 0.45F && progress < 0.56F,
            "alone, it pulls half a stroke and waits with its hood down once it drops below -9.5: " + progress);
        check(server.computeOnServer(s -> matter(s, WAITS)) == 0, "and nothing comes out yet");

        // Act
        server.runOnServer(s -> at(s, WAITS).fill(Held.BOTTOM, 10, false));
        context.waitTicks(60);

        // Assert
        int made = server.computeOnServer(s -> matter(s, WAITS));
        check(made == 100, "topped up, it goes on where it stopped and finishes the pearl: " + made);
    }

    private void leavesAlone(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            place(s.overworld(), FULL, 10, new ItemStack(Items.ENDER_PEARL, 12));
            place(s.overworld(), COBBLE, 10, new ItemStack(Items.COBBLESTONE, 4));
        });

        // Act
        for (int stroke = 0; stroke < 11; stroke++) {
            server.runOnServer(s -> at(s, FULL).fill(Held.BOTTOM, 10, false));
            context.waitTicks(STROKE / 2);
            server.runOnServer(s -> at(s, FULL).fill(Held.BOTTOM, 10, false));
            context.waitTicks(STROKE / 2 + 5);
        }

        // Assert
        int made = server.computeOnServer(s -> matter(s, FULL)), left = server.computeOnServer(s -> pearls(s, FULL));
        check(made == 1000 && left == 2, "ten pearls fill the Basin and the other two stay: " + made + " mB, " + left + " pearls");
        check(server.computeOnServer(s -> !at(s, FULL).lowered()), "and the hood stays up over a full Basin");
        check(server.computeOnServer(s -> !at(s, COBBLE).lowered() && at(s, COBBLE).pressure() == 10), "it does nothing to cobblestone");
    }

    private void taken(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> place(s.overworld(), TAKEN, 10, new ItemStack(Items.ENDER_PEARL)));
        context.waitTicks(40);
        boolean lowered = server.computeOnServer(s -> at(s, TAKEN).lowered());

        // Act
        server.runOnServer(s -> s.overworld().destroyBlock(TAKEN.below(2), false));
        context.waitTicks(5);

        // Assert
        check(lowered && server.computeOnServer(s -> !at(s, TAKEN).lowered()), "it lets go when its Basin is taken away");
    }

    private void saved(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> place(s.overworld(), SAVED, 10, new ItemStack(Items.ENDER_PEARL)));
        context.waitTicks(40);
        float before = server.computeOnServer(s -> at(s, SAVED).progress());

        // Act
        float loaded = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            CompoundTag tag = at(s, SAVED).saveWithFullMetadata(s.registryAccess());
            level.setBlockEntity(BlockEntity.loadStatic(SAVED, level.getBlockState(SAVED), tag, s.registryAccess()));
            at(s, SAVED).fill(Held.BOTTOM, 10, false);
            return at(s, SAVED).progress();
        });
        context.waitTicks(30);
        server.runOnServer(s -> at(s, SAVED).fill(Held.BOTTOM, 10, false));
        context.waitTicks(40);

        // Assert
        check(before > 0 && loaded == before, "loaded in the middle of a stroke it is where it was: " + before + ", " + loaded);
        check(server.computeOnServer(s -> matter(s, SAVED)) == 100, "and finishes it");
    }

    private void mined(TestServerContext server) {
        // Arrange
        server.runOnServer(s -> place(s.overworld(), MINED, 7.5F, ItemStack.EMPTY));

        // Act
        List<ItemStack> drops = server.computeOnServer(s -> Block.getDrops(s.overworld().getBlockState(MINED), s.overworld(), MINED,
            s.overworld().getBlockEntity(MINED)));
        float placed = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            level.destroyBlock(MINED, false);
            level.setBlockAndUpdate(MINED, PressureMachines.DECOMPRESSOR.defaultBlockState());
            level.getBlockEntity(MINED).applyComponentsFromItemStack(drops.getFirst());
            return at(s, MINED).pressure();
        });

        // Assert
        float kept = drops.getFirst().getOrDefault(ElsewhereDataComponents.STORED_PRESSURE, 0F);
        check(drops.size() == 1 && drops.getFirst().is(PressureMachines.DECOMPRESSOR.asItem()) && kept == 7.5F,
            "mined, it keeps its pressure on its item: " + drops);
        check(placed == 7.5F, "and has it again when placed: " + placed);
    }

    private void frosts(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        float[] fills = {0, 2, 5, 8, 9.7F, 10};
        int[] levels = {0, 1, 2, 3, 3, 4};
        server.runOnServer(s -> {
            for (int i = 0; i < fills.length; i++)
                place(s.overworld(), FROST.east(2 * i), fills[i], ItemStack.EMPTY);
        });

        // Act
        context.waitTicks(20);

        // Assert
        for (int i = 0; i < fills.length; i++) {
            BlockPos at = FROST.east(2 * i);
            int frost = context.computeOnClient(mc -> mc.level.getBlockEntity(at) instanceof DecompressorBlockEntity decompressor
                && decompressor.getBehaviour(AnimationBehaviour.TYPE) instanceof DecompressorHood hood ? hood.frost() : -1);
            check(frost == levels[i], "at -" + fills[i] + " atm the frost on its hood is at level " + levels[i] + ": " + frost);
        }
    }

    /** A full receiver, a line, a pump turned so fast, a line and the Decompressor, west to east, with the Decompressor there. */
    private static void line(ServerLevel level, BlockPos at, int pearls, int rpm) {
        BlockPos receiver = at.west(4), pump = at.west(2);
        level.setBlockAndUpdate(receiver, PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
        ((VacuumReceiverBlockEntity) level.getBlockEntity(receiver)).fill(Held.BOTTOM, VacuumReceiverBlockEntity.SIZE * 10, false);
        place(level, at, 10, new ItemStack(Items.ENDER_PEARL, pearls));
        for (BlockPos pipe : List.of(receiver.east(), pump.east()))
            level.setBlockAndUpdate(pipe, PressureBlocks.VACUUM_LINE.defaultBlockState());
        level.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
        turn(level, pump, rpm);
    }

    /** A Decompressor there, holding so much pressure, over a Basin with that in it. */
    private static void place(ServerLevel level, BlockPos at, float pressure, ItemStack items) {
        level.setBlockAndUpdate(at.below(3), Blocks.SMOOTH_STONE.defaultBlockState());
        level.setBlockAndUpdate(at.below(2), block("create:basin").defaultBlockState());
        level.setBlockAndUpdate(at, PressureMachines.DECOMPRESSOR.defaultBlockState());
        ((BasinBlockEntity) level.getBlockEntity(at.below(2))).itemCapability.setItem(0, items);
        ((DecompressorBlockEntity) level.getBlockEntity(at)).fill(Held.BOTTOM, pressure, false);
    }

    private static DecompressorBlockEntity at(MinecraftServer server, BlockPos at) {
        return (DecompressorBlockEntity) server.overworld().getBlockEntity(at);
    }

    private static int pearls(MinecraftServer server, BlockPos at) {
        return ((BasinBlockEntity) server.overworld().getBlockEntity(at.below(2))).itemCapability.countItem(Items.ENDER_PEARL);
    }

    /** The millibuckets of Unstable Matter in the Basin below, as a pipe finds them. */
    private static int matter(MinecraftServer server, BlockPos at) {
        Storage<FluidVariant> basin = FluidStorage.SIDED.find(server.overworld(), at.below(2), Direction.UP);
        long droplets = 0;
        if (basin != null)
            for (StorageView<FluidVariant> view : basin)
                droplets += view.getResource().isOf(ElsewhereFluids.UNSTABLE_MATTER) ? view.getAmount() : 0;
        return (int) (droplets / 81);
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
