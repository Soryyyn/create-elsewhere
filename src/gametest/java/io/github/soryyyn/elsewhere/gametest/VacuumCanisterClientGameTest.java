package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.contraptions.ControlledContraptionEntity;
import com.zurrtum.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.item.BeltConnectorItem;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity.Work;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterBlock;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * A Vacuum Canister in the hand empties into a tank and fills from it, only ever downhill, one off a stack at a time; it stands as a block
 * with what it holds, a pump fills it through its valve, and an empty hand takes it back. A Canister Pump fills the canisters that Mechanical Arms,
 * hoppers, belts and hands bring when a pump pumps into its line, low at the back or on top, and empties them when one pumps out of it.
 * It takes no canister it can do nothing with, gives none away before it is done, lets go of what gets no fuller, waits on a dry source, a full
 * tank and a standing pump, and loses nothing when it is saved, broken, robbed, turned or moved.
 */
public class VacuumCanisterClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(60, 160, 60);
    private static final int FAST = 256, FULL = 40;
    /** Ticks a pump at 256 RPM takes to move what a canister holds, with half as many to spare. */
    private static final int THROUGH = 1800;

    /** A Canister Pump that looks north, a Vacuum Pump on its line, which is low at the back or on top, and a tank behind that. */
    record Site(BlockPos at, boolean back) {
        List<BlockPos> pipes() {
            return back ? List.of(at.south(), at.south(2), at.south(3), pump().west()) : List.of(at.above(2), pump().west());
        }

        BlockPos pump() {
            return back ? at.south(3).west() : at.above(2).west();
        }

        BlockPos tank() {
            return pump().west(2);
        }
    }

    private final List<String> failures = new ArrayList<>();
    private final List<Track> tracks = new ArrayList<>();
    private int row;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "time set noon", "gamemode creative @a", "forceload add 40 40 100 170"))
                server.runCommand(command);
            look(server, BASE.offset(1, 1, -6), 0, 15);
            context.waitTicks(60);
            byHand(server);
            stackByHand(server);
            stands(context, server);
            shows(context, server);
            inAndOutByHand(server);
            twoHalves(context, server);
            moved(context, server);
            Site watched = byArms();
            onALine();
            throughHoppers();
            offABelt();
            letsGoOfTheWeak();
            regulated();
            leavesAlone();
            withoutALine();
            waits();
            saved();
            broken();
            sideBySide(context, server, watched);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Vacuum Canister test failed: " + failures);
    }

    private void byHand(TestServerContext server) {
        // Arrange
        BlockPos at = next().at;

        // Act
        List<String> seen = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            List<String> said = new ArrayList<>();
            tank(level, at, 0, Held.BOTTOM);
            click(s, at, canister(FULL, Held.BOTTOM), false);
            said.add(both(s, at));
            click(s, at, hand(s), false);
            said.add(both(s, at));
            tank(level, at, 60, Held.BOTTOM);
            click(s, at, canister(20, 50), false);
            said.add(both(s, at));
            click(s, at, canister(8, 50), true);
            said.add(both(s, at));
            level.setBlockAndUpdate(at, PressureMachines.CRYSTALLIZATION_CHAMBER.defaultBlockState());
            click(s, at, canister(FULL, Held.BOTTOM), false);
            said.add(both(s, at));
            level.setBlockAndUpdate(at, PressureMachines.CONDENSER.defaultBlockState());
            holder(s, at).held().add(Held.BOTTOM, 15);
            click(s, at, canister(20, Held.BOTTOM), false);
            said.add(both(s, at));
            clear(s);
            return said;
        });

        // Assert
        check(seen.get(0).equals("0.0 | 40.0"), "a full canister empties into an empty tank: " + seen.get(0));
        check(seen.get(1).equals("40.0 | 0.0"), "and that empty canister fills from it again: " + seen.get(1));
        check(seen.get(2).equals("20.0 | 60.0"), "a canister at 5 VU gives nothing to a tank at 7.5: " + seen.get(2));
        check(seen.get(3).equals("40.0 | 28.0"), "but sneaking it fills up from that: " + seen.get(3));
        check(seen.get(4).equals("20.0 | 20.0"), "a machine takes as much as it holds: " + seen.get(4));
        check(seen.get(5).equals("35.0 | 0.0"), "and one that only gives fills a canister that is not empty: " + seen.get(5));
    }

    private void stackByHand(TestServerContext server) {
        // Arrange
        BlockPos at = next().at;

        // Act
        int[] counts = server.computeOnServer(s -> {
            ServerPlayer player = player(s);
            player.setGameMode(GameType.SURVIVAL);
            tank(s.overworld(), at, 80, Held.BOTTOM);
            click(s, at, new ItemStack(PressureBlocks.VACUUM_CANISTER, 5), false);
            int left = hand(s).getCount(), full = 0;
            for (ItemStack stack : player.getInventory())
                if (holds(stack) == FULL && stack.getMaxStackSize() == 1)
                    full += stack.getCount();
            tank(s.overworld(), at, 0, Held.BOTTOM);
            click(s, at, canister(FULL, Held.BOTTOM), false);
            boolean stacks = ItemStack.isSameItemSameComponents(hand(s), new ItemStack(PressureBlocks.VACUUM_CANISTER)) && hand(s).getMaxStackSize() == 16;
            clear(s);
            player.setGameMode(GameType.CREATIVE);
            return new int[] {left, full, stacks ? 1 : 0};
        });

        // Assert
        check(counts[0] == 4 && counts[1] == 1, "of five empty ones a click fills one, which doesn't stack: " + counts[0] + " left, " + counts[1] + " full");
        check(counts[2] == 1, "an emptied one stacks with new ones again");
    }

    private void stands(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos at = next().at;
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(at.below(), Blocks.SMOOTH_STONE.defaultBlockState());
            player(s).setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.getDefaultInstance());
        });
        look(server, at.offset(0, -1, 3), 180, 10);

        // Act
        server.runOnServer(s -> {
            click(s, at.below(), canister(20, 70), false);
            clear(s);
        });
        context.waitTicks(20);
        String block = server.computeOnServer(s -> {
            BlockState state = s.overworld().getBlockState(at);
            return state.is(PressureBlocks.VACUUM_CANISTER) ? tenths(holder(s, at).held().total()) + " " + state.getValue(VacuumCanisterBlock.FILL) + " " + state.getValue(VacuumCanisterBlock.FACING) : state.toString();
        });
        float client = context.computeOnClient(mc -> mc.level.getBlockEntity(at) instanceof PressureHolder canister ? canister.vu() : -1F);
        context.takeScreenshot("vacuum_canister_stands");
        String picked = server.computeOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use(s, at, false);
            String got = holds(hand(s)) + " " + hand(s).get(ElsewhereDataComponents.PRESSURE_FROM) + " " + s.overworld().getBlockState(at).isAir();
            clear(s);
            return got;
        });
        List<ItemStack> mined = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            stand(level, at, 12);
            BlockState state = level.getBlockState(at);
            BlockEntity entity = level.getBlockEntity(at);
            level.removeBlock(at, false);
            player(s).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            return Block.getDrops(state, level, at, entity);
        });

        // Assert
        check(block.equals("20.0 4 south"), "set down it stands with what it held, its level halfway and that to the player: " + block);
        check(client == 5, "and the client knows: " + client);
        check(picked.startsWith("20.0 ") && !picked.contains("null") && picked.endsWith(" true"), "an empty hand picks it up with all of it: " + picked);
        check(mined.size() == 1 && holds(mined.getFirst()) == 12, "and so does mining it: " + mined);
    }

    /** Canisters as items: on a Depot, on a belt, in an item frame and dropped, for the picture. */
    private void shows(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos at = next().at;
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (BlockPos floor : BlockPos.betweenClosed(at.offset(-2, -1, 0), at.offset(3, -1, 1)))
                level.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
            for (BlockPos wall : BlockPos.betweenClosed(at.offset(-2, 0, 1), at.offset(3, 2, 1)))
                level.setBlockAndUpdate(wall, Blocks.SMOOTH_STONE.defaultBlockState());
            level.setBlockAndUpdate(at, AllBlocks.DEPOT.defaultBlockState());
            ((DepotBlockEntity) level.getBlockEntity(at)).setHeldItem(new TransportedItemStack(canister(FULL, Held.BOTTOM)));
            belt(level, at.east(), at.east(2), 0);
            ItemFrame frame = new ItemFrame(level, at.above(), Direction.NORTH);
            frame.setItem(canister(FULL, Held.BOTTOM));
            level.addFreshEntity(frame);
            level.addFreshEntity(new ItemEntity(level, at.getX() - 0.5, at.getY(), at.getZ() + 0.5, new ItemStack(PressureBlocks.VACUUM_CANISTER), 0, 0, 0));
        });
        look(server, at.offset(1, 0, -2), 0, 25);
        context.waitTicks(5);

        // Act
        server.runOnServer(s -> {
            TransportedItemStack rides = new TransportedItemStack(canister(20, Held.BOTTOM));
            rides.beltPosition = rides.prevBeltPosition = 1;
            BeltBlockEntity belt = BeltHelper.getSegmentBE(s.overworld(), at.east()).getControllerBE();
            belt.getInventory().addItem(rides);
            belt.notifyUpdate();
        });
        context.waitTicks(20);
        context.takeScreenshot("vacuum_canister_items");
        List<Float> aside = server.computeOnServer(s -> Stream.concat(Stream.of(depot(s, at).getHeldItem()),
            Stream.generate(() -> new TransportedItemStack(canister(20, Held.BOTTOM))).limit(20)).map(canister -> canister.angle % 90 + canister.sideOffset).distinct().toList());

        // Assert
        check(aside.equals(List.of(0F)), "a canister stands straight in the middle of a belt or Depot: " + aside);
    }

    private void inAndOutByHand(TestServerContext server) {
        // Arrange
        Site site = next();

        // Act
        List<String> seen = server.computeOnServer(s -> {
            List<String> said = new ArrayList<>();
            player(s).setGameMode(GameType.SURVIVAL);
            place(s.overworld(), site.at);
            click(s, site.at, new ItemStack(PressureBlocks.VACUUM_CANISTER, 3), false);
            said.add(canisterPump(s, site).canister().getCount() + " in, " + hand(s).getCount() + " left");
            click(s, site.at.above(), canister(20, Held.BOTTOM), false);
            said.add(holds(canisterPump(s, site).canister()) + " in, " + hand(s).getCount() + " back");
            player(s).getInventory().clearContent();
            use(s, site.at.above(), false);
            said.add(canisterPump(s, site).canister().getCount() + " in, " + holds(hand(s)) + " out");
            clear(s);
            player(s).setGameMode(GameType.CREATIVE);
            return said;
        });

        // Assert
        check(seen.get(0).equals("1 in, 2 left"), "a click with a stack puts one canister into a Canister Pump: " + seen.get(0));
        check(seen.get(1).equals("20.0 in, 1 back"), "one with another canister, on its upper half, swaps them: " + seen.get(1));
        check(seen.get(2).equals("0 in, 20.0 out"), "and an empty hand takes it out: " + seen.get(2));
    }

    private void twoHalves(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos at = next().at;
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(at.below(), Blocks.SMOOTH_STONE.defaultBlockState());
            s.overworld().setBlockAndUpdate(at.above(), Blocks.SMOOTH_STONE.defaultBlockState());
            player(s).setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.getDefaultInstance());
        });
        look(server, at.offset(0, 0, -3), 0, 0);

        // Act
        List<String> seen = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            List<String> said = new ArrayList<>();
            click(s, at.below(), new ItemStack(PressureBlocks.CANISTER_PUMP), false);
            said.add(halves(level, at));
            level.removeBlock(at.above(), false);
            click(s, at.below(), new ItemStack(PressureBlocks.CANISTER_PUMP), false);
            said.add(halves(level, at));
            click(s, at.above(), AllItems.WRENCH.getDefaultInstance(), false);
            said.add(halves(level, at));
            List<ItemStack> lower = Block.getDrops(level.getBlockState(at), level, at, null), upper = Block.getDrops(level.getBlockState(at.above()), level, at.above(), null);
            said.add(lower.size() + " " + upper.size());
            player(s).setGameMode(GameType.SURVIVAL);
            click(s, at.above(), AllItems.WRENCH.getDefaultInstance(), true);
            said.add(halves(level, at) + " " + player(s).getInventory().countItem(PressureBlocks.CANISTER_PUMP.asItem()));
            clear(s);
            player(s).setGameMode(GameType.CREATIVE);
            click(s, at.below(), new ItemStack(PressureBlocks.CANISTER_PUMP), false);
            clear(s);
            player(s).gameMode.destroyBlock(at.above());
            said.add(halves(level, at) + " " + lies(s, at).size());
            click(s, at.below(), new ItemStack(PressureBlocks.CANISTER_PUMP), false);
            clear(s);
            return said;
        });
        context.waitTicks(20);
        context.takeScreenshot("canister_pump_empty");

        // Assert
        check(seen.get(0).equals("air | smooth_stone"), "a Canister Pump needs two blocks of room: " + seen.get(0));
        check(seen.get(1).equals("north lower | north upper"), "it looks at who sets it down: " + seen.get(1));
        check(seen.get(2).startsWith("east") && seen.get(2).contains("| east") || seen.get(2).startsWith("west") && seen.get(2).contains("| west"),
            "a wrench turns both halves: " + seen.get(2));
        check(seen.get(3).equals("1 0"), "only the lower half drops it: " + seen.get(3));
        check(seen.get(4).equals("air | air 1"), "sneaking, a wrench on the upper half takes all of it: " + seen.get(4));
        check(seen.get(5).equals("air | air 0"), "and breaking it in creative drops nothing: " + seen.get(5));
    }

    /** A bearing turns the block a Canister Pump with a canister in it stands on, and sets both down a quarter further. */
    private void moved(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site site = next();
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(site.at.below(), Blocks.SMOOTH_STONE.defaultBlockState());
            s.overworld().setBlockAndUpdate(site.at.below(2), AllBlocks.MECHANICAL_BEARING.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            place(s.overworld(), site.at);
            put(s, site, canister(20, Held.BOTTOM));
        });
        context.waitTicks(5);

        // Act
        int taken = server.computeOnServer(s -> {
            MechanicalBearingBlockEntity bearing = (MechanicalBearingBlockEntity) s.overworld().getBlockEntity(site.at.below(2));
            bearing.assemble();
            ControlledContraptionEntity turning = bearing.getMovedContraption();
            if (turning == null)
                return 0;
            turning.setAngle(90);
            bearing.disassemble();
            return turning.getContraption().getBlocks().size();
        });
        context.waitTicks(10);

        // Assert
        String there = server.computeOnServer(s -> halves(s.overworld(), site.at));
        float holds = server.computeOnServer(s -> s.overworld().getBlockEntity(site.at) instanceof CanisterPumpBlockEntity machine ? holds(machine.canister()) : -1F);
        int lies = server.computeOnServer(s -> lies(s, site.at).size());
        check(taken == 3 && (there.equals("east lower | east upper") || there.equals("west lower | west upper")),
            "a contraption takes both halves and sets them down turned: " + taken + ", " + there);
        check(holds == 20 && lies == 0, "with the canister in it: " + holds + ", " + lies + " dropped");
    }

    /** The one that is watched: one arm brings canisters off a Depot, another takes them to the next. The tank has enough for two. */
    private Site byArms() {
        // Arrange
        Site site = next(true);
        BlockPos from = site.at.west(4), to = site.at.east(4);
        Track track = track(s -> {
            ServerLevel level = s.overworld();
            line(s, site, true, 80, Held.BOTTOM, FAST);
            place(level, site.at);
            for (BlockPos depot : List.of(from, to))
                level.setBlockAndUpdate(depot, AllBlocks.DEPOT.defaultBlockState());
            arm(level, site.at.west(2), from, site.at);
            arm(level, site.at.east(2), site.at, to);
        });

        // Act
        track.after(5, s -> depot(s, from).setHeldItem(new TransportedItemStack(new ItemStack(PressureBlocks.VACUUM_CANISTER, 3))))
            .then(s -> canisterPump(s, site).grips()).then(s -> !onDepot(s, to).isEmpty())
            .then(s -> !canisterPump(s, site).canister().isEmpty() && isDone(s, site)).after(60, s -> {});

        // Assert
        track.asserts(server -> {
            List<String> there = server.computeOnServer(s -> said(List.of(onDepot(s, from), canisterPump(s, site).canister(), onDepot(s, to))));
            double left = left(server, site);
            check(track.at.size() > 1, "an arm sets an empty canister down in a Canister Pump, and its hood drops on it: " + track.at);
            check(track.done() && there.equals(List.of("1 with 0.0", "1 with 40.0", "1 with 40.0")),
                "another takes it out once it is full, and the next one comes in and waits for room: " + track.at + ", " + there);
            check(left < 0.1, "with what the tank lost: " + left);
        });
        return site;
    }

    private void onALine() {
        // Arrange
        Site site = next();
        Track track = track(s -> {
            stand(s.overworld(), site.at.above(), 10);
            line(s, site, true, 80, Held.BOTTOM, FAST);
        });

        // Act
        track.then(s -> holder(s, site.at.above()).vu() > 9.99F);

        // Assert
        track.asserts(server -> {
            double left = left(server, site);
            check(track.done(), "a pump at 256 RPM fills one that stands by itself through its valve: " + track.at);
            check(Math.abs(left - 50) < 0.1, "with what the tank lost: " + left);
        });
    }

    /** One hopper puts in what it can, another under the Canister Pump takes out what is done. */
    private void throughHoppers() {
        // Arrange
        Site site = next();
        BlockPos in = site.at.east(), out = site.at.below();
        Track track = track(s -> {
            ServerLevel level = s.overworld();
            place(level, site.at);
            line(s, site, true, 80, Held.BOTTOM, FAST);
            level.setBlockAndUpdate(out, Blocks.HOPPER.defaultBlockState());
            level.setBlockAndUpdate(in, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.WEST));
        });

        // Act
        track.after(25, s -> {
            Container hopper = hopper(s, in);
            hopper.setItem(0, new ItemStack(Blocks.COBBLESTONE, 2));
            hopper.setItem(1, canister(FULL, Held.BOTTOM));
            hopper.setItem(2, new ItemStack(PressureBlocks.VACUUM_CANISTER, 2));
        }).then(s -> inside(hopper(s, out)).size() == 2);

        // Assert
        track.asserts(server -> {
            List<String> left = server.computeOnServer(s -> said(inside(hopper(s, in)))), done = server.computeOnServer(s -> said(inside(hopper(s, out))));
            check(track.done() && done.equals(List.of("1 with 40.0", "1 with 40.0")), "hoppers put canisters in and take full ones out: " + track.at + ", " + done);
            check(left.equals(List.of("2 with 0.0", "1 with 40.0")), "but put nothing in that isn't a canister, or is full: " + left);
        });
    }

    /** Off the end of a belt into a Canister Pump that empties, and a hopper under it. */
    private void offABelt() {
        // Arrange
        Site site = next();
        BlockPos out = site.at.below(), first = site.at.west(4);
        Track track = track(s -> {
            ServerLevel level = s.overworld();
            place(level, site.at);
            line(s, site, false, 0, Held.BOTTOM, FAST);
            level.setBlockAndUpdate(out, Blocks.HOPPER.defaultBlockState());
            belt(level, first, site.at.west(), 64);
        });

        // Act
        track.after(25, s -> put(s.overworld(), first, canister(20, Held.BOTTOM))).after(30, s -> put(s.overworld(), first, canister(20, Held.BOTTOM)))
            .then(s -> inside(hopper(s, out)).stream().mapToInt(ItemStack::getCount).sum() == 2);

        // Assert
        track.asserts(server -> {
            List<String> done = server.computeOnServer(s -> said(inside(hopper(s, out))));
            double left = left(server, site);
            check(track.done() && done.equals(List.of("2 with 0.0")), "a belt brings canisters, a pump out of the line empties them, and they stack again: " + track.at + ", " + done);
            check(Math.abs(left - FULL) < 0.1, "and all of it is in the tank: " + left);
        });
    }

    /** From a tank at 6 VU a canister gets to 6 and no further, so there is no use in waiting. */
    private void letsGoOfTheWeak() {
        // Arrange
        Site site = next();
        Track track = track(s -> {
            place(s.overworld(), site.at);
            line(s, site, true, 48, 60, FAST);
        });

        // Act
        track.after(25, s -> put(s, site, canister(8, 60))).then(s -> isDone(s, site));

        // Assert
        track.asserts(server -> {
            double holds = tenths(server.computeOnServer(s -> holds(canisterPump(s, site).canister())));
            check(track.done() && holds == 24, "a source at 6 VU fills a canister to 6 VU, then the hood lets go: " + track.at + ", " + holds);
        });
    }

    private void regulated() {
        // Arrange
        Site site = next();
        Track track = track(s -> {
            ServerLevel level = s.overworld();
            place(level, site.at);
            line(s, site, true, 80, Held.BOTTOM, 0);
            level.setBlockAndUpdate(site.pump(), PressureBlocks.VACUUM_REGULATOR.defaultBlockState().setValue(VacuumRegulatorBlock.FACING, Direction.EAST));
            ((VacuumRegulatorBlockEntity) level.getBlockEntity(site.pump())).set(4);
        });

        // Act
        track.after(25, s -> put(s, site, new ItemStack(PressureBlocks.VACUUM_CANISTER))).then(s -> isDone(s, site));

        // Assert
        track.asserts(server -> {
            double holds = tenths(server.computeOnServer(s -> holds(canisterPump(s, site).canister())));
            check(track.done() && holds == 16, "behind a Vacuum Regulator at 4 VU it lets go at 4 VU: " + track.at + ", " + holds);
        });
    }

    /** A hand can put in any canister, but the hood stays up over one there is nothing to do with. */
    private void leavesAlone() {
        // Arrange
        Site fills = next(), empties = next();
        boolean[] gripped = {false}, takes = new boolean[4];
        Track track = track(s -> {
            for (Site site : List.of(fills, empties)) {
                place(s.overworld(), site.at);
                line(s, site, site == fills, site == fills ? 80 : 0, Held.BOTTOM, FAST);
            }
        });

        // Act
        track.after(25, s -> {
            takes[0] = canisterPump(s, fills).seat().canPlaceItem(0, canister(FULL, Held.BOTTOM));
            takes[1] = canisterPump(s, empties).seat().canPlaceItem(0, new ItemStack(PressureBlocks.VACUUM_CANISTER));
            takes[2] = canisterPump(s, fills).seat().canPlaceItem(0, new ItemStack(PressureBlocks.VACUUM_CANISTER));
            takes[3] = canisterPump(s, empties).seat().canPlaceItem(0, canister(FULL, Held.BOTTOM));
            put(s, fills, canister(FULL, Held.BOTTOM));
            put(s, empties, new ItemStack(PressureBlocks.VACUUM_CANISTER));
        });
        for (int i = 0; i < 40; i++)
            track.after(1, s -> gripped[0] |= canisterPump(s, fills).grips() || canisterPump(s, empties).grips());
        track.then(s -> isDone(s, fills) && isDone(s, empties));

        // Assert
        track.asserts(server -> {
            check(!takes[0] && !takes[1] && takes[2] && takes[3], "machines can't put a full canister into a Canister Pump that fills, or an empty one into one that empties: "
                + Arrays.toString(takes));
            check(track.done() && !gripped[0], "and one a hand put there is left alone, and free to go: " + track.at);
        });
    }

    /** Nothing pumps, so whatever joins it can use the canister, and as nothing does the hood lets go. */
    private void withoutALine() {
        // Arrange
        Site site = next();
        boolean[] same = {false};
        Track track = track(s -> place(s.overworld(), site.at));

        // Act
        track.after(25, s -> put(s, site, canister(20, Held.BOTTOM))).then(s -> canisterPump(s, site).vu() == 5,
            s -> same[0] = holder(s, site.at) == holder(s, site.at.above())).then(s -> isDone(s, site));

        // Assert
        track.asserts(server -> {
            check(same[0], "under the hood both halves are the canister: " + track.at);
            check(track.done() && track.at.getLast() < 100 && server.computeOnServer(s -> holds(canisterPump(s, site).canister())) == 20,
                "without a pump the hood lets go of it a second later: " + track.at);
        });
    }

    private void waits() {
        // Arrange
        Site dry = next(), full = next(), still = next();
        List<Site> all = List.of(dry, full, still);
        boolean[] wait = {false};
        Track track = track(s -> {
            all.forEach(site -> place(s.overworld(), site.at));
            line(s, dry, true, 0, Held.BOTTOM, FAST);
            line(s, full, false, 80, Held.BOTTOM, FAST);
            line(s, still, true, 80, Held.BOTTOM, 0);
        });

        // Act
        track.after(25, s -> all.forEach(site -> put(s, site, canister(20, Held.BOTTOM)))).after(300, s -> {
            wait[0] = all.stream().allMatch(site -> canisterPump(s, site).grips());
            tank(s.overworld(), dry.tank(), 80, Held.BOTTOM);
            tank(s.overworld(), full.tank(), 0, Held.BOTTOM);
            turn(s.overworld(), still.pump(), FAST);
        }).then(s -> all.stream().allMatch(site -> isDone(s, site)));

        // Assert
        track.asserts(server -> {
            check(wait[0], "a canister waits for a dry source, a full tank and a standing pump");
            check(track.done(), "and is done once they are ready: " + track.at);
        });
    }

    private void saved() {
        // Arrange
        Site site = next(true);
        Track track = track(s -> {
            place(s.overworld(), site.at);
            line(s, site, true, 80, Held.BOTTOM, FAST);
        });

        // Act
        track.after(25, s -> put(s, site, new ItemStack(PressureBlocks.VACUUM_CANISTER))).then(s -> canisterPump(s, site).vu() > 4, s -> {
            ServerLevel level = s.overworld();
            CompoundTag saved = canisterPump(s, site).saveWithFullMetadata(s.registryAccess());
            level.setBlockEntity(BlockEntity.loadStatic(site.at, level.getBlockState(site.at), saved, s.registryAccess()));
        }).then(s -> isDone(s, site) && holds(canisterPump(s, site).canister()) > 0);

        // Assert
        track.asserts(server -> {
            double holds = tenths(server.computeOnServer(s -> holds(canisterPump(s, site).canister()))), left = left(server, site);
            check(track.done() && track.at.getLast() - track.at.get(1) < THROUGH / 2 && holds == FULL,
                "saved with a canister half full in it, it goes on with that: " + track.at + ", " + holds);
            check(Math.abs(left - FULL) < 0.1, "and nothing is lost or made: " + left);
        });
    }

    private void broken() {
        // Arrange
        Site lower = next(), upper = next(), robbed = next();
        List<Site> all = List.of(lower, upper, robbed);
        List<ItemStack> first = new ArrayList<>(), second = new ArrayList<>();
        ItemStack[] taken = {ItemStack.EMPTY};
        Track track = track(s -> all.forEach(site -> {
            place(s.overworld(), site.at);
            line(s, site, true, 80, Held.BOTTOM, FAST);
        }));

        // Act
        track.after(25, s -> all.forEach(site -> put(s, site, new ItemStack(PressureBlocks.VACUUM_CANISTER))))
            .then(s -> all.stream().allMatch(site -> canisterPump(s, site).vu() > 4), s -> {
                s.overworld().destroyBlock(lower.at, true);
                s.overworld().destroyBlock(upper.at.above(), true);
                clear(s);
                use(s, robbed.at, false);
                taken[0] = hand(s).copy();
                clear(s);
            }).after(5, s -> {
                first.addAll(lies(s, lower.at));
                second.addAll(lies(s, upper.at));
            });

        // Assert
        track.asserts(server -> {
            for (List<ItemStack> lies : List.of(first, second))
                check(lies.size() == 2 && lies.stream().anyMatch(stack -> holds(stack) > 15) && lies.stream().anyMatch(stack -> stack.is(PressureBlocks.CANISTER_PUMP.asItem())),
                    "a Canister Pump broken at either half drops itself and the canister it had in it: " + track.at + ", " + lies);
            String there = server.computeOnServer(s -> halves(s.overworld(), lower.at) + ", " + halves(s.overworld(), upper.at));
            check(there.equals("air | air, air | air"), "and nothing of it stays: " + there);
            check(holds(taken[0]) > 15, "a hand can take a canister out before it is done, with what it has so far: " + said(List.of(taken[0])));
            check(server.computeOnServer(s -> !canisterPump(s, robbed).grips()), "and the hood lets go");
        });
    }

    /** What happens at one place, step by step, while the others go on beside it. */
    private static class Track {
        private record Step(Predicate<MinecraftServer> when, int ticks, Consumer<MinecraftServer> does) {
        }

        private final Consumer<MinecraftServer> builds;
        private final List<Step> steps = new ArrayList<>();
        /** The tick at which each step came. */
        private final List<Integer> at = new ArrayList<>();
        private Consumer<TestServerContext> asserts;

        private Track(Consumer<MinecraftServer> builds) {
            this.builds = builds;
        }

        Track after(int ticks, Consumer<MinecraftServer> does) {
            steps.add(new Step(s -> true, ticks, does));
            return this;
        }

        Track then(Predicate<MinecraftServer> when) {
            return then(when, s -> {});
        }

        Track then(Predicate<MinecraftServer> when, Consumer<MinecraftServer> does) {
            steps.add(new Step(when, 0, does));
            return this;
        }

        void asserts(Consumer<TestServerContext> asserts) {
            this.asserts = asserts;
        }

        boolean done() {
            return at.size() == steps.size();
        }

        void tick(MinecraftServer server, int tick) {
            if (done())
                return;
            Step step = steps.get(at.size());
            if (tick - (at.isEmpty() ? 0 : at.getLast()) < step.ticks || !step.when.test(server))
                return;
            step.does.accept(server);
            at.add(tick);
        }
    }

    private Track track(Consumer<MinecraftServer> builds) {
        Track track = new Track(builds);
        tracks.add(track);
        return track;
    }

    /** Lets all of them run at once, looks at the first one while its canister is filled and after, and then checks each. */
    private void sideBySide(ClientGameTestContext context, TestServerContext server, Site watched) {
        server.runOnServer(s -> {
            tracks.forEach(track -> track.builds.accept(s));
            player(s).setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.getDefaultInstance());
        });
        look(server, watched.at.offset(0, 0, -5), 0, 8);
        boolean carried = false, seen = false, shot = false;
        for (int tick = 0; tick < 2 * THROUGH && tracks.stream().anyMatch(track -> !track.done()); tick++) {
            context.waitTick();
            int now = tick;
            server.runOnServer(s -> tracks.forEach(track -> track.tick(s, now)));
            if (!carried && server.computeOnServer(s -> !((ArmBlockEntity) s.overworld().getBlockEntity(watched.at.west(2))).heldItem.isEmpty())) {
                carried = true;
                context.waitTicks(4);
                context.takeScreenshot("canister_pump_arm_brings");
            }
            if (!seen && server.computeOnServer(s -> canisterPump(s, watched).vu() > 5)) {
                seen = true;
                check(context.computeOnClient(mc -> mc.level.getBlockEntity(watched.at) instanceof CanisterPumpBlockEntity machine
                    && machine.grips() && machine.work() == Work.FILLS && machine.vu() > 4), "the client sees a canister filled");
                context.takeScreenshot("canister_pump_fills");
            }
            if (!shot && server.computeOnServer(s -> !onDepot(s, watched.at.east(4)).isEmpty())) {
                shot = true;
                context.takeScreenshot("canister_pump_filled");
            }
        }
        tracks.forEach(track -> track.asserts.accept(server));
    }

    /** The next free place in the Overworld. */
    private Site next() {
        return next(false);
    }

    private Site next(boolean back) {
        int at = row++;
        return new Site(BASE.offset(at % 2 * 14, 0, at / 2 * 7), back);
    }

    static void place(ServerLevel level, BlockPos at) {
        BlockState lower = PressureBlocks.CANISTER_PUMP.defaultBlockState();
        level.setBlockAndUpdate(at, lower);
        level.setBlockAndUpdate(at.above(), lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
    }

    /** What stands there, and what over it. */
    private static String halves(ServerLevel level, BlockPos at) {
        return Stream.of(at, at.above()).map(level::getBlockState).map(state -> state.is(PressureBlocks.CANISTER_PUMP)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) + " " + state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)
            : BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()).collect(Collectors.joining(" | "));
    }

    /** A Mechanical Arm that takes from the one place and gives to the other, its cog on a motor behind it. */
    static void arm(ServerLevel level, BlockPos at, BlockPos from, BlockPos to) {
        BlockPos cog = at.south();
        level.setBlockAndUpdate(cog.below(), AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        level.setBlockAndUpdate(cog, AllBlocks.COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        level.setBlockAndUpdate(at, AllBlocks.MECHANICAL_ARM.defaultBlockState());
        ArmInteractionPoint takes = ArmInteractionPoint.create(level, from, level.getBlockState(from)), gives = ArmInteractionPoint.create(level, to, level.getBlockState(to));
        takes.cycleMode();
        ListTag points = new ListTag();
        ArmBlockEntity.appendEncodedPoints(List.of(takes, gives), ArmInteractionPoint.getCodec(level, at), points);
        ((ArmBlockEntity) level.getBlockEntity(at)).interactionPointTag = points;
        motor(level, cog.below()).generatedSpeed.setValue(64);
    }

    /** A belt from there to there, further east, with a motor behind its start. */
    static void belt(ServerLevel level, BlockPos from, BlockPos to, int rpm) {
        for (BlockPos end : List.of(from, to))
            level.setBlockAndUpdate(end, AllBlocks.SHAFT.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        BeltConnectorItem.createBelts(level, from, to);
        if (rpm == 0)
            return;
        level.setBlockAndUpdate(from.south(), AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        motor(level, from.south()).generatedSpeed.setValue(rpm);
    }

    private static CreativeMotorBlockEntity motor(ServerLevel level, BlockPos at) {
        return (CreativeMotorBlockEntity) level.getBlockEntity(at);
    }

    /** The line of what stands there, a pump that way at so many RPM, and a tank with so much of that strength. */
    static void line(MinecraftServer server, Site site, boolean into, float tank, int strength, int rpm) {
        ServerLevel level = server.overworld();
        tank(level, site.tank(), tank, strength);
        level.setBlockAndUpdate(site.pump(), PressureBlocks.VACUUM_PUMP.defaultBlockState()
            .setValue(VacuumPumpBlock.FACING, into ? Direction.EAST : Direction.WEST));
        for (BlockPos pipe : site.pipes())
            level.setBlockAndUpdate(pipe, Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), level, pipe));
        level.setBlockAndUpdate(site.pump().north(), AllBlocks.COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(site.pump().north().west(), AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        turn(level, site.pump(), rpm);
    }

    private static void turn(ServerLevel level, BlockPos pump, int rpm) {
        motor(level, pump.north().west()).generatedSpeed.setValue(rpm);
    }

    private static void tank(ServerLevel level, BlockPos at, float holds, int strength) {
        if (!level.getBlockState(at).is(PressureBlocks.VACUUM_TANK))
            level.setBlockAndUpdate(at, PressureBlocks.VACUUM_TANK.defaultBlockState());
        PressureHolder tank = PressureHolder.at(level, at);
        tank.held().clear();
        tank.held().add(strength, holds);
        tank.setChanged();
    }

    private static void stand(ServerLevel level, BlockPos at, float holds) {
        level.setBlockAndUpdate(at, PressureBlocks.VACUUM_CANISTER.defaultBlockState());
        PressureHolder.at(level, at).held().add(Held.BOTTOM, holds);
    }

    /** One with so much of that strength in it. */
    private static ItemStack canister(float holds, int strength) {
        ItemStack canister = new ItemStack(PressureBlocks.VACUUM_CANISTER);
        DataComponentMap.Builder components = DataComponentMap.builder();
        Held held = new Held();
        held.add(strength, holds);
        held.write(components, ElsewhereDataComponents.STORED_PRESSURE);
        canister.applyComponents(components.set(DataComponents.MAX_STACK_SIZE, 1).build());
        return canister;
    }

    private static float holds(ItemStack canister) {
        return canister.is(PressureBlocks.VACUUM_CANISTER.asItem()) ? canister.getOrDefault(ElsewhereDataComponents.STORED_PRESSURE, 0F) : 0;
    }

    private static PressureHolder holder(MinecraftServer server, BlockPos at) {
        return PressureHolder.at(server.overworld(), at);
    }

    /** What the canister in the hand and the block there hold. */
    private static String both(MinecraftServer server, BlockPos at) {
        return tenths(holds(hand(server))) + " | " + tenths(holder(server, at).held().total());
    }

    private static double tenths(double lungs) {
        return Math.round(lungs * 10) / 10.0;
    }

    private static List<String> said(List<ItemStack> canisters) {
        return canisters.stream().map(stack -> stack.getCount() + " with " + tenths(holds(stack))).toList();
    }

    /** What is left in the tank. */
    private static double left(TestServerContext server, Site site) {
        return server.computeOnServer(s -> holder(s, site.tank()).held().total());
    }

    private static CanisterPumpBlockEntity canisterPump(MinecraftServer server, Site site) {
        return (CanisterPumpBlockEntity) server.overworld().getBlockEntity(site.at);
    }

    /** Whether a machine could take the canister out now. */
    private static boolean isDone(MinecraftServer server, Site site) {
        Container seat = canisterPump(server, site).seat();
        return !canisterPump(server, site).grips() && seat.canTakeItem(seat, 0, seat.getItem(0));
    }

    private static void put(MinecraftServer server, Site site, ItemStack canister) {
        canisterPump(server, site).seat().setItem(0, canister);
    }

    private static void put(ServerLevel level, BlockPos belt, ItemStack stack) {
        ItemStack left = BlockEntityBehaviour.get(level, belt, DirectBeltInputBehaviour.TYPE).handleInsertion(stack, Direction.UP, false);
        if (!left.isEmpty())
            throw new IllegalStateException("The belt at " + belt + " did not take " + stack);
    }

    private static DepotBlockEntity depot(MinecraftServer server, BlockPos at) {
        return (DepotBlockEntity) server.overworld().getBlockEntity(at);
    }

    private static ItemStack onDepot(MinecraftServer server, BlockPos at) {
        TransportedItemStack held = depot(server, at).getHeldItem();
        return held == null ? ItemStack.EMPTY : held.stack;
    }

    private static Container hopper(MinecraftServer server, BlockPos at) {
        return (Container) server.overworld().getBlockEntity(at);
    }

    private static List<ItemStack> inside(Container container) {
        List<ItemStack> inside = new ArrayList<>();
        for (int slot = 0; slot < container.getContainerSize(); slot++)
            if (!container.getItem(slot).isEmpty())
                inside.add(container.getItem(slot));
        return inside;
    }

    /** What lies about there. */
    private static List<ItemStack> lies(MinecraftServer server, BlockPos at) {
        return server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(4, 80, 2.5)).stream().map(item -> item.getItem().copy()).toList();
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static ItemStack hand(MinecraftServer server) {
        return player(server).getMainHandItem();
    }

    private static void clear(MinecraftServer server) {
        player(server).getInventory().clearContent();
        player(server).inventoryMenu.broadcastFullState();
    }

    private static void click(MinecraftServer server, BlockPos at, ItemStack with, boolean sneaking) {
        player(server).setItemInHand(InteractionHand.MAIN_HAND, with);
        use(server, at, sneaking);
    }

    private static void use(MinecraftServer server, BlockPos at, boolean sneaking) {
        ServerPlayer player = player(server);
        player.setShiftKeyDown(sneaking);
        player.gameMode.useItemOn(player, server.overworld(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false));
        player.setShiftKeyDown(false);
    }

    private static void look(TestServerContext server, BlockPos from, float yaw, float pitch) {
        server.runOnServer(s -> {
            player(s).getAbilities().flying = true;
            player(s).onUpdateAbilities();
            player(s).teleportTo(s.overworld(), from.getX() + 0.5, from.getY(), from.getZ() + 0.5, Set.of(), yaw, pitch, true);
        });
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
