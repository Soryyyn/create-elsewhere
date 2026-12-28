package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.DestabilizerGoggles;
import io.github.soryyyn.elsewhere.client.depths.pressure.machine.DestabilizerHood;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DestabilizerBlockEntity;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * A Destabilizer that a pump feeds with vacuum from the bottom of the void turns three pearls in the Basin two blocks below it into
 * 300 mB of Unstable Matter, with a tenth of a lung a stroke; a pump half as fast keeps it at work in long stretches; vacuum of any other
 * strength stays out of it, and goggles say so; without enough for a stroke it does not start, it waits with its hood down when it runs
 * empty and goes on when topped up; it leaves a full Basin and what has no recipe alone, and lets go when its Basin is taken away; saved in
 * the middle of a stroke, it goes on there; mined, it keeps its vacuum; placed on a Basin, it leaves the gap for its hood. Frost grows on
 * its hood until it has enough for a stroke.
 */
public class DestabilizerClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(60, 160, 60);
    private static final BlockPos TANK = BASE, WORKS = BASE.east(4);
    private static final BlockPos WEAK = BASE.south(4), WAITS = BASE.south(4).east(3), FULL = BASE.south(4).east(6);
    private static final BlockPos OTHER = BASE.south(8).east(1), MINED = BASE.south(8).east(4), TAKEN = BASE.south(8).east(7);
    private static final BlockPos SLOW = BASE.south(12).east(4), SAVED = BASE.south(12).east(7), FROST = BASE.south(16);
    private static final BlockPos PLACED = BASE.south(20), OTHERS = BASE.south(36).east(6);
    private static final BlockPos STONES = BASE.south(24).east(4), HALF = BASE.south(24).east(14), OLD = BASE.south(32);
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
            others(context, server);
            waits(context, server);
            leavesAlone(context, server);
            stones(context, server);
            halfFull(context, server);
            old(server);
            taken(context, server);
            saved(context, server);
            mined(server);
            frosts(context, server);
            placed(server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Destabilizer test failed: " + failures);
    }

    /** Clicked on top of a Basin it leaves the gap for its hood, unless that place is taken. On anything else it goes where one clicks. */
    private void placed(TestServerContext server) {
        // Arrange
        BlockPos free = PLACED, blocked = PLACED.east(3), stone = PLACED.east(6);
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (BlockPos basin : List.of(free, blocked))
                level.setBlockAndUpdate(basin, AllBlocks.BASIN.defaultBlockState());
            level.setBlockAndUpdate(blocked.above(2), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        });

        // Act
        server.runOnServer(s -> List.of(free, blocked, stone).forEach(at -> click(s, at)));

        // Assert
        check(server.computeOnServer(s -> standsAt(s, free)).equals(List.of(2)), "on a Basin it goes two blocks above it: " + server.computeOnServer(s -> standsAt(s, free)));
        check(server.computeOnServer(s -> standsAt(s, blocked)).isEmpty(), "not at all if that place is taken: " + server.computeOnServer(s -> standsAt(s, blocked)));
        check(server.computeOnServer(s -> standsAt(s, stone)).equals(List.of(1)), "right on top of anything else: " + server.computeOnServer(s -> standsAt(s, stone)));
    }

    /** A player clicks the top of the block at {@code at} with a Destabilizer in hand. */
    private static void click(MinecraftServer server, BlockPos at) {
        ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
        player.setGameMode(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PressureMachines.DESTABILIZER));
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false)));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setGameMode(GameType.SPECTATOR);
    }

    /** How far above {@code at} there are Destabilizers. */
    private static List<Integer> standsAt(MinecraftServer server, BlockPos at) {
        return IntStream.rangeClosed(1, 3).filter(up -> server.overworld().getBlockState(at.above(up)).is(PressureMachines.DESTABILIZER)).boxed().toList();
    }

    /** A full tank, a line, a pump turned at 128 RPM, a line and the Destabilizer: west to east. */
    private void works(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> line(s.overworld(), WORKS, 3, -128));
        float before = server.computeOnServer(s -> tank(s, TANK).amount() + at(s, WORKS).amount());

        // Act
        context.waitTicks(50);

        // Assert
        check(server.computeOnServer(s -> at(s, WORKS).working()), "with vacuum from the bottom its hood is down on the Basin and pulls");
        check(server.computeOnServer(s -> matter(s, WORKS)) == 0, "nothing comes out before the stroke ends");

        // Act
        context.waitTicks(3 * STROKE - 30);

        // Assert
        int made = server.computeOnServer(s -> matter(s, WORKS));
        check(made == 300, "three pearls become 300 mB of Unstable Matter in 15 seconds: " + made);
        check(server.computeOnServer(s -> pearls(s, WORKS)) == 0, "and all three pearls are used up");
        check(server.computeOnServer(s -> !at(s, WORKS).lowered()), "and the hood stays up over a Basin without pearls");
        float drawn = before - server.computeOnServer(s -> tank(s, TANK).amount() + at(s, WORKS).amount());
        check(drawn > 2.95F && drawn < 3.05F, "each pearl uses a tenth of a lung, 3 in all: " + drawn);
    }

    /** The same line at 64 RPM, which brings a little less than a stroke draws, from an empty one on. */
    private void slowly(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> line(s.overworld(), SLOW, 5, -64));
        context.waitTicks(5);
        server.runOnServer(s -> at(s, SLOW).drain(10));

        // Act
        int changes = 0;
        boolean before = false;
        for (int tick = 0; tick < 400; tick++) {
            context.waitTicks(1);
            boolean pulls = server.computeOnServer(s -> at(s, SLOW).pulls());
            changes += pulls == before ? 0 : 1;
            before = pulls;
        }

        // Assert
        check(changes > 0 && changes <= 4, "at 64 RPM it does not stop and start every tick: " + changes + " changes in 20 seconds");
        check(server.computeOnServer(s -> matter(s, SLOW)) >= 100, "and Unstable Matter comes out");
    }

    private void weak(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> place(s.overworld(), WEAK, 0.9F, new ItemStack(Items.ENDER_PEARL, 2)));

        // Act
        context.waitTicks(40);

        // Assert
        check(server.computeOnServer(s -> !at(s, WEAK).lowered() && pearls(s, WEAK) == 2 && at(s, WEAK).amount() == 0.9F),
            "with less than a stroke uses its hood stays up: its pearls and vacuum stay");
    }

    /** Lines that bring it vacuum of strength 9, and of strength 9 and 10. */
    private void others(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos both = OTHERS.south(4), second = both.west(3).south();
        server.runOnServer(s -> {
            for (BlockPos at : List.of(OTHERS, both)) {
                line(s.overworld(), at, 1, -128);
                at(s, at).held().clear();
                tank(s, at.west(4)).held().clear();
                tank(s, at.west(4)).fill(9, 80, false);
            }
            s.overworld().setBlockAndUpdate(second, PressureBlocks.VACUUM_TANK.defaultBlockState());
            tank(s, second).fill(10, 80, false);
            s.overworld().setBlockAndUpdate(both.west(3), Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), s.overworld(), both.west(3)));
        });

        // Act
        context.waitTicks(60);
        String goggles = goggles(context, OTHERS);
        float kept = server.computeOnServer(s -> tank(s, OTHERS.west(4)).amount());
        boolean still = server.computeOnServer(s -> at(s, OTHERS).amount() == 0 && !at(s, OTHERS).lowered());
        int starts = 0;
        boolean before = true;
        for (int tick = 0; tick < 100; tick++) {
            context.waitTicks(1);
            boolean pulls = server.computeOnServer(s -> at(s, both).pulls());
            starts += pulls == before ? 0 : 1;
            before = pulls;
        }

        // Assert
        check(still && kept == 80, "vacuum of strength 9 stays on its line, and its hood stays up: " + kept);
        check(goggles.contains("Needs vacuum 10") && goggles.contains("Vacuum too weak"), "goggles say why: " + goggles);
        int made = server.computeOnServer(s -> matter(s, both));
        float weak = server.computeOnServer(s -> tank(s, both.west(4)).amount());
        check(starts == 0 && made == 100 && weak == 80, "with strength 10 on the same line it takes only that and never stops: " + starts + " times, " + made + " mB, " + weak + " of the 9 left");
    }

    private static String goggles(ClientGameTestContext context, BlockPos at) {
        return context.computeOnClient(client -> {
            List<Component> lines = new ArrayList<>();
            new DestabilizerGoggles((DestabilizerBlockEntity) client.level.getBlockEntity(at)).addToGoggleTooltip(lines, false);
            return lines.stream().map(Component::getString).toList().toString();
        });
    }

    /** A Destabilizer on its own with enough for one stroke, that loses half of it once it pulls. */
    private void waits(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> place(s.overworld(), WAITS, 1, new ItemStack(Items.ENDER_PEARL)));
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> at(s, WAITS).drain(0.5F));
        context.waitTicks(100);

        // Assert
        float progress = server.computeOnServer(s -> at(s, WAITS).progress());
        check(server.computeOnServer(s -> at(s, WAITS).lowered() && !at(s, WAITS).pulls()) && progress > 0.45F && progress < 0.56F,
            "alone, it pulls half a stroke and waits with its hood down once it is empty: " + progress);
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
            place(s.overworld(), OTHER, 10, new ItemStack(Items.STONE, 16));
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
        check(server.computeOnServer(s -> !at(s, OTHER).lowered() && at(s, OTHER).amount() == 10), "it does nothing to stone, which has no recipe");
    }

    private void stones(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        List<Item> stones = List.of(Items.COBBLESTONE, Items.OBSIDIAN), become = List.of(Items.END_STONE, Items.CRYING_OBSIDIAN);
        server.runOnServer(s -> {
            for (int i = 0; i < stones.size(); i++)
                line(s.overworld(), STONES.south(4 * i), new ItemStack(stones.get(i), 5), -128);
        });

        // Act
        context.waitTicks(3 * STROKE + 30);

        // Assert
        for (int i = 0; i < stones.size(); i++) {
            BlockPos at = STONES.south(4 * i);
            Item stone = stones.get(i), becomes = become.get(i);
            int left = server.computeOnServer(s -> basin(s, at).itemCapability.countItem(stone)), made = server.computeOnServer(s -> basin(s, at).itemCapability.countItem(becomes));
            check(left == 2 && made == 3, "three strokes turn three of five " + stone + " into " + becomes + ", one each: " + left + ", " + made);
            check(server.computeOnServer(s -> matter(s, at)) == 0, "and no Unstable Matter comes out of it");
        }
    }

    /** A tank with vacuum from the bottom of the void in it, half full. */
    private void halfFull(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos tank = HALF.west(4);
        float full = server.computeOnServer(s -> {
            line(s.overworld(), HALF, new ItemStack(Items.COBBLESTONE, 64), -128);
            PressureHolder holder = PressureHolder.at(s.overworld(), tank);
            holder.drain(holder.capacity() / 2);
            return holder.full();
        });

        // Act
        context.waitTicks(51 * STROKE + 60);

        // Assert
        int made = server.computeOnServer(s -> basin(s, HALF).itemCapability.countItem(Items.END_STONE));
        float left = server.computeOnServer(s -> PressureHolder.at(s.overworld(), tank).amount());
        check(full == 0.5F && made == 50 && left < 0.01F, "a half full tank is as strong as a full one: all 40 in it make 40 strokes, and what it held itself 10: " + made + ", " + left + " left");
    }

    /** What a world from before the rename has saved: the block, what is in it, its item, and the block in a schematic. */
    private void old(TestServerContext server) {
        // Arrange
        server.runOnServer(s -> place(s.overworld(), OLD, 7.5F, ItemStack.EMPTY));
        Identifier before = Identifier.parse("create_elsewhere:decompressor");
        ItemStack mined = new ItemStack(PressureMachines.DESTABILIZER);
        mined.set(ElsewhereDataComponents.STORED_PRESSURE, 7.5F);

        // Act
        BlockState block = server.computeOnServer(s -> BlockState.CODEC.parse(NbtOps.INSTANCE,
            renamed(BlockState.CODEC.encodeStart(NbtOps.INSTANCE, PressureMachines.DESTABILIZER.defaultBlockState()).getOrThrow(), before)).getOrThrow());
        BlockState schematic = server.computeOnServer(s -> NbtUtils.readBlockState(s.registryAccess().lookupOrThrow(Registries.BLOCK),
            (CompoundTag) renamed(NbtUtils.writeBlockState(PressureMachines.DESTABILIZER.defaultBlockState()), before)));
        BlockEntity machine = server.computeOnServer(s -> BlockEntity.loadStatic(OLD, block,
            (CompoundTag) renamed(at(s, OLD).saveWithFullMetadata(s.registryAccess()), before), s.registryAccess()));
        ItemStack item = server.computeOnServer(s -> {
            RegistryOps<Tag> ops = s.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            return ItemStack.CODEC.parse(ops, renamed(ItemStack.CODEC.encodeStart(ops, mined).getOrThrow(), before)).getOrThrow();
        });

        // Assert
        check(block.is(PressureMachines.DESTABILIZER) && schematic.is(PressureMachines.DESTABILIZER), "a Decompressor of an older world loads as a Destabilizer: " + block + ", " + schematic);
        check(machine instanceof DestabilizerBlockEntity loaded && loaded.amount() == 7.5F, "with its vacuum: " + machine);
        check(ItemStack.isSameItemSameComponents(item, mined), "and so does its item: " + item);
    }

    /** The saved {@code tag}, an id or something with an id, with the Destabilizer's id as it was. */
    private static Tag renamed(Tag tag, Identifier before) {
        String now = BuiltInRegistries.BLOCK.getKey(PressureMachines.DESTABILIZER).toString();
        if (tag.asString().filter(now::equals).isPresent())
            return StringTag.valueOf(before.toString());
        CompoundTag old = (CompoundTag) tag.copy();
        List<String> ids = old.keySet().stream().filter(key -> old.getStringOr(key, "").equals(now)).toList();
        if (ids.size() != 1)
            throw new AssertionError("one id expected in " + tag);
        old.putString(ids.getFirst(), before.toString());
        return old;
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
            level.setBlockAndUpdate(MINED, PressureMachines.DESTABILIZER.defaultBlockState());
            level.getBlockEntity(MINED).applyComponentsFromItemStack(drops.getFirst());
            return at(s, MINED).amount();
        });

        // Assert
        Held.Stored kept = drops.getFirst().get(ElsewhereDataComponents.STORED_VACUUM);
        check(drops.size() == 1 && drops.getFirst().is(PressureMachines.DESTABILIZER.asItem()) && new Held.Stored(10, 7.5).equals(kept),
            "mined, it keeps its vacuum on its item: " + drops);
        check(placed == 7.5F, "and has it again when placed: " + placed);
    }

    private void frosts(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        float[] fills = {0, 0.2F, 0.5F, 0.9F, 1};
        int[] levels = {0, 1, 2, 3, 4};
        server.runOnServer(s -> {
            for (int i = 0; i < fills.length; i++)
                place(s.overworld(), FROST.east(2 * i), fills[i], ItemStack.EMPTY);
        });

        // Act
        context.waitTicks(20);

        // Assert
        for (int i = 0; i < fills.length; i++) {
            BlockPos at = FROST.east(2 * i);
            int frost = context.computeOnClient(mc -> mc.level.getBlockEntity(at) instanceof DestabilizerBlockEntity destabilizer
                && destabilizer.getBehaviour(AnimationBehaviour.TYPE) instanceof DestabilizerHood hood ? hood.frost() : -1);
            check(frost == levels[i], "with " + fills[i] + " of what a stroke uses the frost on its hood is at level " + levels[i] + ": " + frost);
        }
    }

    /** A full tank, a line, a pump turned so fast, a line and the Destabilizer, west to east, with the Destabilizer there. */
    private static void line(ServerLevel level, BlockPos at, int pearls, int rpm) {
        line(level, at, new ItemStack(Items.ENDER_PEARL, pearls), rpm);
    }

    private static void line(ServerLevel level, BlockPos at, ItemStack items, int rpm) {
        BlockPos tank = at.west(4), pump = at.west(2);
        level.setBlockAndUpdate(tank, PressureBlocks.VACUUM_TANK.defaultBlockState());
        ((VacuumTankBlockEntity) level.getBlockEntity(tank)).fill(Held.BOTTOM, VacuumTankBlockEntity.SIZE * 10, false);
        place(level, at, 10, items);
        for (BlockPos pipe : List.of(tank.east(), pump.east()))
            level.setBlockAndUpdate(pipe, PressureBlocks.VACUUM_LINE.defaultBlockState());
        level.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.EAST));
        turn(level, pump, rpm);
    }

    /** A Destabilizer there, holding so much vacuum, over a Basin with that in it. */
    private static void place(ServerLevel level, BlockPos at, float amount, ItemStack items) {
        level.setBlockAndUpdate(at.below(3), Blocks.SMOOTH_STONE.defaultBlockState());
        level.setBlockAndUpdate(at.below(2), block("create:basin").defaultBlockState());
        level.setBlockAndUpdate(at, PressureMachines.DESTABILIZER.defaultBlockState());
        ((BasinBlockEntity) level.getBlockEntity(at.below(2))).itemCapability.setItem(0, items);
        ((DestabilizerBlockEntity) level.getBlockEntity(at)).fill(Held.BOTTOM, amount, false);
    }

    private static DestabilizerBlockEntity at(MinecraftServer server, BlockPos at) {
        return (DestabilizerBlockEntity) server.overworld().getBlockEntity(at);
    }

    private static BasinBlockEntity basin(MinecraftServer server, BlockPos at) {
        return (BasinBlockEntity) server.overworld().getBlockEntity(at.below(2));
    }

    private static int pearls(MinecraftServer server, BlockPos at) {
        return basin(server, at).itemCapability.countItem(Items.ENDER_PEARL);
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

    private static VacuumTankBlockEntity tank(MinecraftServer server, BlockPos at) {
        return (VacuumTankBlockEntity) server.overworld().getBlockEntity(at);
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
