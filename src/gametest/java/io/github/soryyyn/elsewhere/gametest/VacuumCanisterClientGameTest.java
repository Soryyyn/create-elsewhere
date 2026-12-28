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
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterRackBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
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
import net.minecraft.world.entity.player.Inventory;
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
 * A Vacuum Canister in the hand empties into a tank and fills from it, but never with vacuum of another strength, one off a stack at a time; it stands as a block
 * with what it holds, a pump fills it through its valve, and an empty hand takes it back. A Canister Pump fills the canisters that Mechanical Arms,
 * hoppers, belts and hands bring when a pump pumps into its line, low at the back or on top. It takes no canister it can do nothing with, gives none
 * away before it is done, leaves alone what holds vacuum of another strength, waits on a dry source and a standing pump, and loses nothing when it is saved, broken,
 * robbed, turned or moved. Canister Racks that touch are one tank that only gives, through the top and the bottom of any of them: its canisters keep
 * their own strength and run empty one after another, and machines bring full ones and take the empty ones out.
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
            rackByHand(server);
            racksTogether(context, server);
            rackMoved(context, server);
            Site watched = byArms();
            onALine();
            throughHoppers();
            leavesOtherStrengths();
            racksOfTwoStrengths();
            regulated();
            leavesAlone();
            withoutALine();
            waits();
            saved();
            broken();
            racksRunEmpty();
            racksByArms();
            offABelt();
            rackOnAnEngine();
            rackSavedAndBroken();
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
            click(s, at, canister(20, 5), false);
            said.add(both(s, at));
            click(s, at, canister(8, 5), true);
            said.add(both(s, at));
            click(s, at, canister(8, Held.BOTTOM), true);
            said.add(both(s, at));
            level.setBlockAndUpdate(at, PressureMachines.CRYSTALLIZATION_CHAMBER.defaultBlockState());
            ((CrystallizationChamberBlockEntity) level.getBlockEntity(at)).add(new ItemStack(DepthsItems.HADALITE_DUST));
            click(s, at, canister(FULL, Held.BOTTOM), false);
            said.add(both(s, at));
            level.setBlockAndUpdate(at, PressureMachines.CONDENSER.defaultBlockState());
            holder(s, at).held().add(CondenserBlockEntity.STRENGTH, 15);
            click(s, at, canister(20, Held.BOTTOM), false);
            said.add(both(s, at));
            click(s, at, canister(20, CondenserBlockEntity.STRENGTH), false);
            said.add(both(s, at));
            clear(s);
            return said;
        });

        // Assert
        check(seen.get(0).equals("0.0 | 40.0"), "a full canister empties into an empty tank: " + seen.get(0));
        check(seen.get(1).equals("40.0 | 0.0"), "and that empty canister fills from it again: " + seen.get(1));
        check(seen.get(2).equals("20.0 | 60.0") && seen.get(3).equals("8.0 | 60.0"),
            "a canister of strength 5 gives nothing to a tank of strength 10, and sneaking takes nothing from it: " + seen.get(2) + ", " + seen.get(3));
        check(seen.get(4).equals("40.0 | 28.0"), "but sneaking, one of the same strength fills up from it: " + seen.get(4));
        check(seen.get(5).equals("20.0 | 20.0"), "a machine takes as much as it holds: " + seen.get(5));
        check(seen.get(6).equals("20.0 | 15.0") && seen.get(7).equals("35.0 | 0.0"),
            "and one that only gives fills a canister that is not empty, if that has its strength: " + seen.get(6) + ", " + seen.get(7));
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
        });
        look(server, at.offset(0, -1, 3), 180, 10);

        // Act
        server.runOnServer(s -> {
            click(s, at.below(), canister(20, 7), false);
            clear(s);
            player(s).setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.getDefaultInstance());
        });
        context.waitTicks(20);
        String block = server.computeOnServer(s -> {
            BlockState state = s.overworld().getBlockState(at);
            return state.is(PressureBlocks.VACUUM_CANISTER) ? tenths(holder(s, at).held().amount()) + " " + state.getValue(VacuumCanisterBlock.FILL) + " " + state.getValue(VacuumCanisterBlock.FACING) : state.toString();
        });
        float client = context.computeOnClient(mc -> mc.level.getBlockEntity(at) instanceof PressureHolder canister ? canister.full() : -1F);
        Hud.shot(context, "vacuum_canister_stands");
        String picked = server.computeOnServer(s -> {
            player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            use(s, at, false);
            String got = holds(hand(s)) + " " + hand(s).get(ElsewhereDataComponents.STORED_VACUUM) + " " + s.overworld().getBlockState(at).isAir();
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
        check(client == 0.5F, "and the client knows: " + client);
        check(picked.equals("20.0 " + new Held.Stored(7, 20) + " true"), "an empty hand picks it up with all of it: " + picked);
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
            Inventory hotbar = player(s).getInventory();
            hotbar.setItem(1, new ItemStack(PressureBlocks.VACUUM_CANISTER));
            for (int quarters = 1; quarters <= 4; quarters++)
                hotbar.setItem(1 + quarters, canister(FULL * quarters / 4F, Held.BOTTOM));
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
        server.runOnServer(s -> player(s).getInventory().clearContent());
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
            player(s).setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.getDefaultInstance());
            return said;
        });
        // it fell while it was in survival
        look(server, at.offset(0, 0, -3), 0, 0);
        context.waitTicks(20);
        Hud.shot(context, "canister_pump_empty");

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
        track.then(s -> holder(s, site.at.above()).amount() > FULL - 0.01F);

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

    /** Off the end of a belt into a Canister Rack, and a hopper under it. */
    private void offABelt() {
        // Arrange
        Site site = next();
        BlockPos rack = site.at.above(), out = site.at, first = rack.west(4);
        Track track = track(s -> {
            ServerLevel level = s.overworld();
            rack(level, rack, ItemStack.EMPTY);
            line(s, site, false, 0, Held.BOTTOM, FAST);
            level.setBlockAndUpdate(out, Blocks.HOPPER.defaultBlockState());
            belt(level, first, rack.west(), 64);
        });

        // Act
        track.after(25, s -> put(s.overworld(), first, canister(20, Held.BOTTOM))).after(30, s -> put(s.overworld(), first, canister(10, Held.BOTTOM)))
            .then(s -> inside(hopper(s, out)).stream().mapToInt(ItemStack::getCount).sum() == 2);

        // Assert
        track.asserts(server -> {
            List<String> done = server.computeOnServer(s -> said(inside(hopper(s, out))));
            double left = left(server, site);
            check(track.done() && done.equals(List.of("2 with 0.0")), "a belt brings canisters into a rack, a hopper takes them out empty, and they stack again: " + track.at + ", " + done);
            check(Math.abs(left - 30) < 0.1, "and all of it is in the tank: " + left);
        });
    }

    private void rackByHand(TestServerContext server) {
        // Arrange
        BlockPos at = next().at;

        // Act
        List<String> seen = server.computeOnServer(s -> {
            List<String> said = new ArrayList<>();
            player(s).setGameMode(GameType.SURVIVAL);
            rack(s.overworld(), at, ItemStack.EMPTY);
            click(s, at, new ItemStack(PressureBlocks.VACUUM_CANISTER, 3), false);
            said.add(rack(s, at).canister().getCount() + " in, " + hand(s).getCount() + " left");
            click(s, at, canister(20, Held.BOTTOM), false);
            said.add(holds(rack(s, at).canister()) + " in, " + hand(s).getCount() + " back");
            clear(s);
            click(s, at, new ItemStack(PressureBlocks.VACUUM_CANISTER), true);
            said.add(holds(rack(s, at).canister()) + " in, " + holds(hand(s)) + " in the hand");
            click(s, at, ItemStack.EMPTY, false);
            said.add(rack(s, at).canister().getCount() + " in, " + hand(s).getCount() + " out");
            Container seat = rack(s, at).seat();
            said.add(seat.canPlaceItem(0, new ItemStack(PressureBlocks.VACUUM_CANISTER)) + " " + seat.canPlaceItem(0, new ItemStack(Blocks.COBBLESTONE)) + " "
                + seat.canPlaceItem(0, canister(1, 4)));
            seat.setItem(0, canister(1, 4));
            said.add(seat.canPlaceItem(0, canister(1, 4)) + " " + seat.canTakeItem(seat, 0, seat.getItem(0)));
            clear(s);
            player(s).setGameMode(GameType.CREATIVE);
            return said;
        });

        // Assert
        check(seen.get(0).equals("1 in, 2 left"), "a hand puts one canister into a Canister Rack, an empty one too: " + seen.get(0));
        check(seen.get(1).equals("20.0 in, 1 back"), "one with another canister swaps them: " + seen.get(1));
        check(seen.get(2).equals("0.0 in, 20.0 in the hand"), "sneaking, a canister in the hand fills from the one in the rack: " + seen.get(2));
        check(seen.get(3).equals("0 in, 1 out"), "an empty hand takes the canister out: " + seen.get(3));
        check(seen.get(4).equals("false false true"), "machines put in only canisters that hold something: " + seen.get(4));
        check(seen.get(5).equals("false false"), "one at a time, and leave it there while it does: " + seen.get(5));
    }

    /** Three racks in an L are one tank, a fourth beside them is not, and without the one in the corner nothing holds them together. */
    private void racksTogether(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos corner = next().at, beside = corner.east(), over = corner.above(), apart = corner.east(3);
        server.runOnServer(s -> {
            rack(s.overworld(), corner, ItemStack.EMPTY);
            rack(s.overworld(), beside, canister(FULL, Held.BOTTOM));
            rack(s.overworld(), over, canister(20, Held.BOTTOM));
            rack(s.overworld(), apart, canister(8, Held.BOTTOM));
            player(s).setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.getDefaultInstance());
        });
        look(server, beside.offset(0, -1, -3), 0, 0);
        context.waitTicks(20);

        // Act
        boolean[] one = server.computeOnServer(s -> new boolean[] {holder(s, corner) == holder(s, beside) && holder(s, corner) == holder(s, over),
            holder(s, corner) != holder(s, apart), PressureHolder.at(s.overworld(), corner, Direction.UP) != null
                && PressureHolder.at(s.overworld(), corner, Direction.DOWN) != null, PressureHolder.at(s.overworld(), corner, Direction.WEST) == null,
            !holder(s, corner).takes()});
        float full = server.computeOnServer(s -> holder(s, corner).full());
        String client = context.computeOnClient(mc -> mc.level.getBlockEntity(corner) instanceof CanisterRackBlockEntity rack
            ? rack.full() + " " + rack.left() + " of " + rack.canisters() : "none");
        Hud.shot(context, "canister_rack_together");
        server.runOnServer(s -> s.overworld().removeBlock(corner, false));
        context.waitTicks(3);
        List<Float> split = server.computeOnServer(s -> List.of(holder(s, beside).full(), holder(s, over).full()));
        server.runOnServer(s -> {
            rack(s.overworld(), corner, new ItemStack(PressureBlocks.VACUUM_CANISTER));
            player(s).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        });
        context.waitTicks(3);
        float again = server.computeOnServer(s -> holder(s, beside).full());

        // Assert
        check(one[0] && one[1], "racks that touch are one, one that stands apart is not: " + Arrays.toString(one));
        check(one[2] && one[3], "lines join them on top and below, not at the sides: " + Arrays.toString(one));
        check(one[4], "and nothing fills them");
        check(full == 0.75F && client.equals("0.75 2 of 2"), "they are as full as their canisters are together, and the client knows: " + full + ", " + client);
        check(split.equals(List.of(1F, 0.5F)), "without the one between them they are two: " + split);
        check(again == 0.5F, "and with it one again, its empty canister counted: " + again);
    }

    /** A bearing turns two racks, one on the other, and sets them down with their canisters. */
    private void rackMoved(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site site = next();
        server.runOnServer(s -> {
            s.overworld().setBlockAndUpdate(site.at.below(), AllBlocks.MECHANICAL_BEARING.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            rack(s.overworld(), site.at, canister(20, Held.BOTTOM));
        });
        context.waitTicks(5);

        // Act
        int taken = server.computeOnServer(s -> {
            MechanicalBearingBlockEntity bearing = (MechanicalBearingBlockEntity) s.overworld().getBlockEntity(site.at.below());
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
        String there = server.computeOnServer(s -> s.overworld().getBlockEntity(site.at) instanceof CanisterRackBlockEntity rack
            ? rack.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getAxis() + " " + holds(rack.canister()) + " " + rack.full() : "none");
        int lies = server.computeOnServer(s -> lies(s, site.at).size());
        check(taken == 1 && there.equals("x 20.0 0.5") && lies == 0, "a contraption turns a rack and sets it down with its canister: " + taken + ", " + there + ", " + lies + " dropped");
    }

    /** Three racks under one line: the canister with the least runs empty first, and the others hold all of theirs until it has. */
    private void racksRunEmpty() {
        // Arrange
        Site site = next();
        List<BlockPos> racks = List.of(site.at.above(), site.at.above().east(), site.at.east());
        List<List<Double>> held = new ArrayList<>();
        List<Boolean> free = new ArrayList<>();
        Track track = track(s -> {
            rack(s.overworld(), racks.get(0), canister(20, Held.BOTTOM));
            rack(s.overworld(), racks.get(1), canister(5, Held.BOTTOM));
            rack(s.overworld(), racks.get(2), canister(10, Held.BOTTOM));
            line(s, site, false, 0, Held.BOTTOM, FAST);
        });

        // Act
        for (int next : new int[] {1, 2, 0})
            track.then(s -> holds(rack(s, racks.get(next)).canister()) == 0, s -> {
                held.add(racks.stream().map(at -> tenths(holds(rack(s, at).canister()))).toList());
                racks.forEach(at -> free.add(rack(s, at).seat().canTakeItem(rack(s, at).seat(), 0, rack(s, at).canister())));
            });

        // Assert
        track.asserts(server -> {
            double left = left(server, site);
            check(track.done() && held.get(0).get(0) == 20 && held.get(0).get(2) > 9.5 && held.get(1).get(0) > 19.5 && held.get(2).equals(List.of(0.0, 0.0, 0.0)),
                "racks give out of one canister after another, the one with the least first: " + track.at + ", " + held);
            check(free.equals(List.of(false, true, false, false, true, true, true, true, true)), "and machines can take each as soon as it is empty: " + free);
            check(Math.abs(left - 35) < 0.1, "all of it is in the tank: " + left);
        });
    }

    /** Side by side in two racks: a tank with some of the weaker takes only that. */
    private void racksOfTwoStrengths() {
        // Arrange
        Site site = next();
        BlockPos strong = site.at.above(), weak = strong.east();
        List<Integer> strengths = new ArrayList<>();
        Track track = track(s -> {
            rack(s.overworld(), strong, canister(10, Held.BOTTOM));
            rack(s.overworld(), weak, canister(20, 3));
            line(s, site, false, 5, 3, FAST);
            strengths.addAll(holder(s, strong).strengths());
        });

        // Act
        track.then(s -> holds(rack(s, weak).canister()) == 0).after(100, s -> {});

        // Assert
        track.asserts(server -> {
            String left = server.computeOnServer(s -> strong(rack(s, strong).canister()) + " | " + tenths(holder(s, site.tank()).amount()) + " of strength " + holder(s, site.tank()).strength());
            check(strengths.equals(List.of(3, Held.BOTTOM)), "canisters of two strengths stand side by side: " + strengths);
            check(track.done() && left.equals("10.0 of strength 10 | 25.0 of strength 3"), "and a line takes from the one that fits: " + track.at + ", " + left);
        });
    }

    /** One arm brings full canisters off a Depot, another takes the empty ones to the next. */
    private void racksByArms() {
        // Arrange
        Site site = next();
        BlockPos from = site.at.west(4), to = site.at.east(4);
        List<ItemStack> out = new ArrayList<>();
        Track track = track(s -> {
            ServerLevel level = s.overworld();
            rack(level, site.at, ItemStack.EMPTY);
            level.setBlockAndUpdate(site.at.above(), PressureBlocks.VACUUM_LINE.defaultBlockState());
            line(s, site, false, 0, Held.BOTTOM, FAST);
            level.setBlockAndUpdate(site.at.above(), Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), level, site.at.above()));
            for (BlockPos depot : List.of(from, to))
                level.setBlockAndUpdate(depot, AllBlocks.DEPOT.defaultBlockState());
            arm(level, site.at.west(2), from, site.at);
            arm(level, site.at.east(2), site.at, to);
        });

        // Act
        track.after(5, s -> depot(s, from).setHeldItem(new TransportedItemStack(canister(20, Held.BOTTOM)))).then(s -> onDepot(s, from).isEmpty(),
            s -> depot(s, from).setHeldItem(new TransportedItemStack(canister(20, Held.BOTTOM)))).then(s -> !onDepot(s, to).isEmpty(), s -> {
                out.add(onDepot(s, to));
                depot(s, to).setHeldItem(null);
            }).then(s -> !onDepot(s, to).isEmpty(), s -> out.add(onDepot(s, to)));

        // Assert
        track.asserts(server -> {
            double left = left(server, site);
            check(track.done() && said(out).equals(List.of("1 with 0.0", "1 with 0.0")), "arms bring full canisters to a rack and take the empty ones out: " + track.at + ", " + said(out));
            check(Math.abs(left - FULL) < 0.1, "and all they held is in the tank: " + left);
        });
    }

    private void rackOnAnEngine() {
        // Arrange
        Site site = next();
        float[] holds = {0};
        Track track = track(s -> {
            rack(s.overworld(), site.at, canister(FULL, Held.BOTTOM));
            s.overworld().setBlockAndUpdate(site.at.above(), PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        });

        // Act
        track.after(200, s -> holds[0] = holds(rack(s, site.at).canister()));

        // Assert
        track.asserts(server -> check(holds[0] < FULL && holds[0] > FULL - 2, "an Atmospheric Engine on a rack runs on its canister: " + holds[0]));
    }

    private void rackSavedAndBroken() {
        // Arrange
        Site site = next();
        List<ItemStack> lies = new ArrayList<>();
        String[] loaded = {""};
        Track track = track(s -> rack(s.overworld(), site.at, canister(20, Held.BOTTOM)));

        // Act
        track.after(5, s -> {
            ServerLevel level = s.overworld();
            CompoundTag saved = rack(s, site.at).saveWithFullMetadata(s.registryAccess());
            level.setBlockEntity(BlockEntity.loadStatic(site.at, level.getBlockState(site.at), saved, s.registryAccess()));
        }).after(5, s -> {
            loaded[0] = rack(s, site.at).strength() + " " + rack(s, site.at).amount() + " " + s.overworld().getBlockState(site.at).getValue(VacuumCanisterBlock.FILL);
            s.overworld().destroyBlock(site.at, true);
        }).after(5, s -> lies.addAll(lies(s, site.at)));

        // Assert
        track.asserts(server -> {
            check(loaded[0].equals("10 20.0 4"), "a rack is saved with its canister: " + loaded[0]);
            check(lies.size() == 2 && lies.stream().anyMatch(stack -> holds(stack) == 20) && lies.stream().anyMatch(stack -> stack.is(PressureBlocks.CANISTER_RACK.asItem())),
                "and broken drops itself and that, with what it holds: " + lies);
        });
    }

    /** Vacuum of strength 6 goes into a canister that holds some of that, and one that holds some from the bottom is left alone. */
    private void leavesOtherStrengths() {
        // Arrange
        Site same = next(), other = next();
        boolean[] says = {false, false};
        Track track = track(s -> {
            for (Site site : List.of(same, other)) {
                place(s.overworld(), site.at);
                line(s, site, true, 48, 6, FAST);
            }
        });

        // Act
        track.after(25, s -> {
            put(s, same, canister(8, 6));
            put(s, other, canister(8, Held.BOTTOM));
        });
        track.then(s -> isDone(s, same) && isDone(s, other), s -> {
            says[0] = canisterPump(s, same).refuses();
            says[1] = canisterPump(s, other).refuses();
        });

        // Assert
        track.asserts(server -> {
            List<String> there = server.computeOnServer(s -> Stream.of(same, other).map(site -> strong(canisterPump(s, site).canister())).toList());
            double left = left(server, other);
            check(track.done() && there.equals(List.of("40.0 of strength 6", "8.0 of strength 10")),
                "a source of strength 6 fills a canister of that strength and leaves one of strength 10 as it is: " + track.at + ", " + there);
            check(Math.abs(left - 48) < 0.1, "and keeps its vacuum: " + left);
            check(!says[0] && says[1], "the Canister Pump knows that it is another strength: " + Arrays.toString(says));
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
            String holds = server.computeOnServer(s -> strong(canisterPump(s, site).canister()));
            check(track.done() && holds.equals("40.0 of strength 4"), "behind a Vacuum Regulator at 4 it gets full of that strength: " + track.at + ", " + holds);
        });
    }

    /** A hand can put in any canister, but the hood stays up over one there is nothing to do with. */
    private void leavesAlone() {
        // Arrange
        Site fills = next(), unfed = next();
        boolean[] gripped = {false}, takes = new boolean[4];
        Track track = track(s -> {
            for (Site site : List.of(fills, unfed)) {
                place(s.overworld(), site.at);
                line(s, site, site == fills, site == fills ? 80 : 0, Held.BOTTOM, FAST);
            }
        });

        // Act
        track.after(25, s -> {
            takes[0] = canisterPump(s, fills).seat().canPlaceItem(0, canister(FULL, Held.BOTTOM));
            takes[1] = canisterPump(s, unfed).seat().canPlaceItem(0, new ItemStack(PressureBlocks.VACUUM_CANISTER));
            takes[2] = canisterPump(s, unfed).seat().canPlaceItem(0, canister(FULL, Held.BOTTOM));
            takes[3] = canisterPump(s, fills).seat().canPlaceItem(0, new ItemStack(PressureBlocks.VACUUM_CANISTER));
            put(s, fills, canister(FULL, Held.BOTTOM));
            put(s, unfed, canister(20, Held.BOTTOM));
        });
        for (int i = 0; i < 40; i++)
            track.after(1, s -> gripped[0] |= canisterPump(s, fills).grips() || canisterPump(s, unfed).grips());
        track.then(s -> isDone(s, fills) && isDone(s, unfed));

        // Assert
        track.asserts(server -> {
            check(!takes[0] && !takes[1] && !takes[2] && takes[3], "machines can't put a full canister into a Canister Pump, or any into one that nothing pumps into: "
                + Arrays.toString(takes));
            check(track.done() && !gripped[0], "and one a hand put there is left alone, and free to go: " + track.at);
            check(left(server, unfed) == 0 && server.computeOnServer(s -> holds(canisterPump(s, unfed).canister())) == 20, "a pump out of it draws nothing from a canister there");
        });
    }

    /** Its pump is taken away under way. */
    private void withoutALine() {
        // Arrange
        Site site = next();
        boolean[] same = {false};
        Track track = track(s -> {
            place(s.overworld(), site.at);
            line(s, site, true, 80, Held.BOTTOM, FAST);
        });

        // Act
        track.after(25, s -> put(s, site, canister(20, Held.BOTTOM))).then(s -> canisterPump(s, site).amount() > 20, s -> {
            same[0] = holder(s, site.at) == holder(s, site.at.above());
            s.overworld().removeBlock(site.pump(), false);
        }).then(s -> isDone(s, site));

        // Assert
        track.asserts(server -> {
            check(same[0], "under the hood both halves are the canister: " + track.at);
            check(track.done() && track.at.getLast() - track.at.get(1) < 60 && server.computeOnServer(s -> holds(canisterPump(s, site).canister())) > 20,
                "without its pump the hood lets go of it: " + track.at);
        });
    }

    private void waits() {
        // Arrange
        Site dry = next(), still = next();
        List<Site> all = List.of(dry, still);
        boolean[] wait = {false};
        Track track = track(s -> {
            all.forEach(site -> place(s.overworld(), site.at));
            line(s, dry, true, 0, Held.BOTTOM, FAST);
            line(s, still, true, 80, Held.BOTTOM, 0);
        });

        // Act
        track.after(25, s -> all.forEach(site -> put(s, site, canister(20, Held.BOTTOM)))).after(300, s -> {
            wait[0] = all.stream().allMatch(site -> canisterPump(s, site).grips());
            tank(s.overworld(), dry.tank(), 80, Held.BOTTOM);
            turn(s.overworld(), still.pump(), FAST);
        }).then(s -> all.stream().allMatch(site -> isDone(s, site)));

        // Assert
        track.asserts(server -> {
            check(wait[0], "a canister waits for a dry source and a standing pump");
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
        track.after(25, s -> put(s, site, new ItemStack(PressureBlocks.VACUUM_CANISTER))).then(s -> canisterPump(s, site).amount() > 16, s -> {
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
            .then(s -> all.stream().allMatch(site -> canisterPump(s, site).amount() > 16), s -> {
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
            if (!seen && server.computeOnServer(s -> canisterPump(s, watched).amount() > 20)) {
                seen = true;
                check(context.computeOnClient(mc -> mc.level.getBlockEntity(watched.at) instanceof CanisterPumpBlockEntity machine
                    && machine.grips() && machine.isFed() && machine.amount() > 16), "the client sees a canister filled");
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

    static void rack(ServerLevel level, BlockPos at, ItemStack canister) {
        level.setBlockAndUpdate(at, PressureBlocks.CANISTER_RACK.defaultBlockState());
        ((CanisterRackBlockEntity) level.getBlockEntity(at)).seat().setItem(0, canister);
    }

    private static CanisterRackBlockEntity rack(MinecraftServer server, BlockPos at) {
        return (CanisterRackBlockEntity) server.overworld().getBlockEntity(at);
    }

    /** What stands there, and what over it. */
    private static String halves(ServerLevel level, BlockPos at) {
        return Stream.of(at, at.above()).map(level::getBlockState).map(state -> state.is(PressureBlocks.CANISTER_PUMP)
            ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) + " " + state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)
            : BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()).collect(Collectors.joining(" | "));
    }

    static void arm(ServerLevel level, BlockPos at, BlockPos from, BlockPos to) {
        arm(level, at, List.of(from), List.of(to));
    }

    /** A Mechanical Arm that takes from the ones and gives to the others, its cog on a motor behind it. */
    static void arm(ServerLevel level, BlockPos at, List<BlockPos> from, List<BlockPos> to) {
        BlockPos cog = at.south();
        level.setBlockAndUpdate(cog.below(), AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        level.setBlockAndUpdate(cog, AllBlocks.COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        level.setBlockAndUpdate(at, AllBlocks.MECHANICAL_ARM.defaultBlockState());
        List<ArmInteractionPoint> all = Stream.concat(from.stream(), to.stream()).map(point -> ArmInteractionPoint.create(level, point, level.getBlockState(point))).toList();
        all.subList(0, from.size()).forEach(ArmInteractionPoint::cycleMode);
        ListTag points = new ListTag();
        ArmBlockEntity.appendEncodedPoints(all, ArmInteractionPoint.getCodec(level, at), points);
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
    static ItemStack canister(float holds, int strength) {
        ItemStack canister = Vacuums.item(PressureBlocks.VACUUM_CANISTER, strength, holds);
        canister.set(DataComponents.MAX_STACK_SIZE, 1);
        return canister;
    }

    private static float holds(ItemStack canister) {
        return canister.get(ElsewhereDataComponents.STORED_VACUUM) instanceof Held.Stored stored ? (float) stored.amount() : 0;
    }

    /** What a canister holds, and how strong that is. */
    private static String strong(ItemStack canister) {
        return canister.get(ElsewhereDataComponents.STORED_VACUUM) instanceof Held.Stored stored ? tenths(stored.amount()) + " of strength " + stored.strength() : "nothing";
    }

    private static PressureHolder holder(MinecraftServer server, BlockPos at) {
        return PressureHolder.at(server.overworld(), at);
    }

    /** What the canister in the hand and the block there hold. */
    private static String both(MinecraftServer server, BlockPos at) {
        return tenths(holds(hand(server))) + " | " + tenths(holder(server, at).held().amount());
    }

    private static double tenths(double lungs) {
        return Math.round(lungs * 10) / 10.0;
    }

    private static List<String> said(List<ItemStack> canisters) {
        return canisters.stream().map(stack -> stack.getCount() + " with " + tenths(holds(stack))).toList();
    }

    /** What is left in the tank. */
    private static double left(TestServerContext server, Site site) {
        return server.computeOnServer(s -> holder(s, site.tank()).held().amount());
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
