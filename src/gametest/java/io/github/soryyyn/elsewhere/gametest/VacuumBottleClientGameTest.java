package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.item.BeltConnectorItem;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumBottleBlock;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumCouplerBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.bottle.VacuumCouplerBlockEntity.Work;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * A Vacuum Bottle in the hand empties into a tank and fills from it, only ever downhill, one off a stack at a time; it stands as a block
 * with what it holds, a pump fills it through its valve, and an empty hand takes it back. A Vacuum Coupler fills those on a belt or Depot
 * when a pump pumps into its line and empties them when one pumps out of it, stacks one by one, lets go of what gets no fuller, lets
 * everything else through, waits on a dry source, a full tank and a standing pump, and loses nothing when it is saved, broken or robbed.
 */
public class VacuumBottleClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(60, 160, 60);
    private static final int HALF = 3, FAST = 256, FULL = 40;
    /** Ticks a pump at 256 RPM takes to move what a bottle holds, with half as many to spare. */
    private static final int THROUGH = 1800;

    /** A coupler, two above the middle of a belt or Depot, a pump on its line and a tank behind that, everything along x. */
    private record Site(BlockPos at) {
        BlockPos below() {
            return at.below(2);
        }

        BlockPos pump() {
            return at.above().west();
        }

        BlockPos tank() {
            return at.above().west(3);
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
            Site watched = fillsOnABelt();
            onALine();
            emptiesOnABelt();
            onADepot(context);
            stackOnABelt();
            letsGoOfTheWeak();
            regulated();
            letsThrough();
            waits();
            saved();
            robbed();
            sideBySide(context, server, watched);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Vacuum bottle test failed: " + failures);
    }

    private void byHand(TestServerContext server) {
        // Arrange
        BlockPos at = next().at;

        // Act
        List<String> seen = server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            List<String> said = new ArrayList<>();
            tank(level, at, 0, Held.BOTTOM);
            click(s, at, bottle(FULL, Held.BOTTOM), false);
            said.add(both(s, at));
            click(s, at, hand(s), false);
            said.add(both(s, at));
            tank(level, at, 60, Held.BOTTOM);
            click(s, at, bottle(20, 50), false);
            said.add(both(s, at));
            click(s, at, bottle(8, 50), true);
            said.add(both(s, at));
            level.setBlockAndUpdate(at, PressureMachines.CRYSTALLIZATION_CHAMBER.defaultBlockState());
            click(s, at, bottle(FULL, Held.BOTTOM), false);
            said.add(both(s, at));
            level.setBlockAndUpdate(at, PressureMachines.CONDENSER.defaultBlockState());
            holder(s, at).held().add(Held.BOTTOM, 15);
            click(s, at, bottle(20, Held.BOTTOM), false);
            said.add(both(s, at));
            clear(s);
            return said;
        });

        // Assert
        check(seen.get(0).equals("0.0 | 40.0"), "a full bottle empties into an empty tank: " + seen.get(0));
        check(seen.get(1).equals("40.0 | 0.0"), "and that empty bottle fills from it again: " + seen.get(1));
        check(seen.get(2).equals("20.0 | 60.0"), "a bottle at 5 VU gives nothing to a tank at 7.5: " + seen.get(2));
        check(seen.get(3).equals("40.0 | 28.0"), "but sneaking it fills up from that: " + seen.get(3));
        check(seen.get(4).equals("20.0 | 20.0"), "a machine takes as much as it holds: " + seen.get(4));
        check(seen.get(5).equals("35.0 | 0.0"), "and one that only gives fills a bottle that is not empty: " + seen.get(5));
    }

    private void stackByHand(TestServerContext server) {
        // Arrange
        BlockPos at = next().at;

        // Act
        int[] counts = server.computeOnServer(s -> {
            ServerPlayer player = player(s);
            player.setGameMode(GameType.SURVIVAL);
            tank(s.overworld(), at, 80, Held.BOTTOM);
            click(s, at, new ItemStack(PressureBlocks.VACUUM_BOTTLE, 5), false);
            int left = hand(s).getCount(), full = 0;
            for (ItemStack stack : player.getInventory())
                if (holds(stack) == FULL && stack.getMaxStackSize() == 1)
                    full += stack.getCount();
            tank(s.overworld(), at, 0, Held.BOTTOM);
            click(s, at, bottle(FULL, Held.BOTTOM), false);
            boolean stacks = ItemStack.isSameItemSameComponents(hand(s), new ItemStack(PressureBlocks.VACUUM_BOTTLE)) && hand(s).getMaxStackSize() == 16;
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
        look(server, at.offset(0, -1, -3), 0, 10);

        // Act
        server.runOnServer(s -> {
            click(s, at.below(), bottle(20, 70), false);
            clear(s);
        });
        context.waitTicks(20);
        String block = server.computeOnServer(s -> {
            BlockState state = s.overworld().getBlockState(at);
            return state.is(PressureBlocks.VACUUM_BOTTLE) ? tenths(holder(s, at).held().total()) + " " + state.getValue(VacuumBottleBlock.FLOAT) : state.toString();
        });
        float client = context.computeOnClient(mc -> mc.level.getBlockEntity(at) instanceof PressureHolder bottle ? bottle.vu() : -1F);
        context.takeScreenshot("vacuum_bottle_stands");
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
        check(block.equals("20.0 3"), "set down it stands with what it held, its float halfway: " + block);
        check(client == 5, "and the client knows: " + client);
        check(picked.startsWith("20.0 ") && !picked.contains("null") && picked.endsWith(" true"), "an empty hand picks it up with all of it: " + picked);
        check(mined.size() == 1 && holds(mined.getFirst()) == 12, "and so does mining it: " + mined);
    }

    private void onALine() {
        // Arrange
        Site site = next();
        Track track = track(s -> {
            stand(s.overworld(), site.at, 10);
            line(s, site, true, 80, Held.BOTTOM, FAST);
        });

        // Act
        track.then(s -> holder(s, site.at).vu() > 9.99F);

        // Assert
        track.asserts(server -> {
            double left = left(server, site);
            check(track.done(), "a pump at 256 RPM fills one through its valve: " + track.at);
            check(Math.abs(left - 50) < 0.1, "with what the tank lost: " + left);
        });
    }

    /** The one that is watched: from nothing to full, so it takes the longest. */
    private Site fillsOnABelt() {
        // Arrange
        Site site = next();
        Track track = track(s -> belt(s, site, true, 80, Held.BOTTOM, FAST));

        // Act
        track.after(5, s -> put(s, site, new ItemStack(PressureBlocks.VACUUM_BOTTLE))).then(s -> coupler(s, site).grips()).then(s -> past(s, site) == 1);

        // Assert
        track.asserts(server -> {
            List<ItemStack> there = server.computeOnServer(s -> bottles(s, site));
            double left = left(server, site);
            check(track.at.size() > 1, "a coupler with a pump into its line grips an empty bottle on the belt: " + track.at);
            check(track.done() && one(there, FULL), "and lets it ride on full: " + track.at + ", " + there);
            check(Math.abs(left - FULL) < 0.1, "with what the tank lost: " + left);
        });
        return site;
    }

    private void emptiesOnABelt() {
        // Arrange
        Site site = next();
        Track track = track(s -> belt(s, site, false, 0, Held.BOTTOM, FAST));

        // Act
        track.after(5, s -> put(s, site, bottle(20, Held.BOTTOM))).then(s -> past(s, site) == 1);

        // Assert
        track.asserts(server -> {
            List<ItemStack> there = server.computeOnServer(s -> bottles(s, site));
            double left = left(server, site);
            check(track.done() && there.size() == 1 && holds(there.getFirst()) == 0 && there.getFirst().getMaxStackSize() == 16,
                "a coupler with a pump out of its line empties one, which stacks again: " + track.at + ", " + there);
            check(Math.abs(left - 20) < 0.1, "and all of it is in the tank: " + left);
        });
    }

    private void onADepot(ClientGameTestContext context) {
        // Arrange
        Site site = next();
        Track track = track(s -> {
            s.overworld().setBlockAndUpdate(site.below(), AllBlocks.DEPOT.defaultBlockState());
            s.overworld().setBlockAndUpdate(site.at, PressureBlocks.VACUUM_COUPLER.defaultBlockState());
            line(s, site, true, 80, Held.BOTTOM, FAST);
        });

        // Act
        track.after(5, s -> depot(s, site).setHeldItem(new TransportedItemStack(bottle(20, Held.BOTTOM))))
            .then(s -> !coupler(s, site).grips() && holds(depot(s, site).getHeldItem().stack) > FULL - 0.1F);

        // Assert
        track.asserts(server -> {
            int again = 0;
            for (int tick = 0; tick < 60; tick++) {
                context.waitTick();
                again += server.computeOnServer(s -> coupler(s, site).grips()) ? 1 : 0;
            }
            check(track.done(), "one on a Depot is filled too: " + track.at);
            check(again == 0, "and then left alone: gripped for " + again + " ticks more");
        });
    }

    /** The tank has enough for two, so the third waits. */
    private void stackOnABelt() {
        // Arrange
        Site site = next();
        List<ItemStack> first = new ArrayList<>();
        Track track = track(s -> belt(s, site, true, 80, Held.BOTTOM, FAST));

        // Act
        track.after(5, s -> put(s, site, new ItemStack(PressureBlocks.VACUUM_BOTTLE, 3)))
            .then(s -> past(s, site) == 1, s -> first.addAll(bottles(s, site))).then(s -> past(s, site) == 2).after(100, s -> {});

        // Assert
        track.asserts(server -> {
            String last = server.computeOnServer(s -> past(s, site) + " past, " + count(s, site) + " in all, grips " + coupler(s, site).grips());
            check(one(first, FULL), "of a stack of three one after the other is filled: " + track.at + ", " + first);
            check(track.done(), "then the next: " + track.at);
            check(last.equals("2 past, 3 in all, grips true"), "and the last waits for more in the tank, none is lost: " + last);
        });
    }

    /** From a tank at 6 VU a bottle gets to 6 and no further, so there is no use in waiting. */
    private void letsGoOfTheWeak() {
        // Arrange
        Site site = next();
        Track track = track(s -> belt(s, site, true, 48, 60, FAST));

        // Act
        track.after(5, s -> put(s, site, bottle(8, 60))).then(s -> past(s, site) == 1);

        // Assert
        track.asserts(server -> {
            List<ItemStack> there = server.computeOnServer(s -> bottles(s, site));
            check(track.done() && one(there, 24), "a source at 6 VU fills a bottle to 6 VU, then it rides on: " + track.at + ", " + there);
        });
    }

    private void regulated() {
        // Arrange
        Site site = next();
        Track track = track(s -> {
            belt(s, site, true, 80, Held.BOTTOM, 0);
            ServerLevel level = s.overworld();
            level.setBlockAndUpdate(site.pump(), PressureBlocks.VACUUM_REGULATOR.defaultBlockState().setValue(VacuumRegulatorBlock.FACING, Direction.EAST));
            ((VacuumRegulatorBlockEntity) level.getBlockEntity(site.pump())).set(4);
        });

        // Act
        track.after(5, s -> put(s, site, new ItemStack(PressureBlocks.VACUUM_BOTTLE))).then(s -> past(s, site) == 1);

        // Assert
        track.asserts(server -> {
            List<ItemStack> there = server.computeOnServer(s -> bottles(s, site));
            check(track.done() && one(there, 16), "behind a Vacuum Regulator at 4 VU it lets go at 4 VU: " + track.at + ", " + there);
        });
    }

    private void letsThrough() {
        // Arrange
        Site fills = next(), empties = next();
        Track track = track(s -> {
            belt(s, fills, true, 80, Held.BOTTOM, FAST);
            belt(s, empties, false, 0, Held.BOTTOM, FAST);
        });

        // Act
        track.after(5, s -> {
            put(s, fills, bottle(FULL, Held.BOTTOM));
            put(s, empties, new ItemStack(PressureBlocks.VACUUM_BOTTLE, 2));
        }).after(20, s -> {
            put(s, fills, new ItemStack(Blocks.COBBLESTONE, 9));
            put(s, empties, new ItemStack(Blocks.COBBLESTONE, 9));
        }).then(s -> past(s, fills) == 2 && past(s, empties) == 2);

        // Assert
        track.asserts(server -> check(track.done() && track.at.getLast() < 200,
            "full ones pass one that fills, empty ones one that empties, and other things both: " + track.at));
    }

    private void waits() {
        // Arrange
        Site dry = next(), full = next(), still = next();
        boolean[] wait = {false};
        Track track = track(s -> {
            belt(s, dry, true, 0, Held.BOTTOM, FAST);
            belt(s, full, false, 80, Held.BOTTOM, FAST);
            belt(s, still, true, 80, Held.BOTTOM, 0);
        });

        // Act
        track.after(5, s -> {
            put(s, dry, bottle(20, Held.BOTTOM));
            put(s, full, bottle(20, Held.BOTTOM));
            put(s, still, bottle(20, Held.BOTTOM));
        }).after(300, s -> {
            wait[0] = Stream.of(dry, full, still).allMatch(site -> coupler(s, site).grips() && past(s, site) == 0);
            tank(s.overworld(), dry.tank(), 80, Held.BOTTOM);
            tank(s.overworld(), full.tank(), 0, Held.BOTTOM);
            turn(s.overworld(), still.pump(), FAST);
        }).then(s -> Stream.of(dry, full, still).allMatch(site -> past(s, site) == 1));

        // Assert
        track.asserts(server -> {
            check(wait[0], "a bottle waits for a dry source, a full tank and a standing pump");
            check(track.done(), "and goes once they are ready: " + track.at);
        });
    }

    private void saved() {
        // Arrange
        Site site = next();
        List<ItemStack> there = new ArrayList<>();
        Track track = track(s -> belt(s, site, true, 80, Held.BOTTOM, FAST));

        // Act
        track.after(5, s -> put(s, site, new ItemStack(PressureBlocks.VACUUM_BOTTLE, 2))).then(s -> coupler(s, site).vu() > 4, s -> {
            ServerLevel level = s.overworld();
            CompoundTag saved = coupler(s, site).saveWithFullMetadata(s.registryAccess());
            level.setBlockEntity(BlockEntity.loadStatic(site.at, level.getBlockState(site.at), saved, s.registryAccess()));
        }).then(s -> past(s, site) == 1, s -> there.addAll(bottles(s, site)));

        // Assert
        track.asserts(server -> {
            int count = server.computeOnServer(s -> count(s, site));
            double all = left(server, site) + server.computeOnServer(s -> bottles(s, site).stream().mapToDouble(stack -> holds(stack)).sum());
            check(track.done() && track.at.getLast() - track.at.get(1) < THROUGH / 2 && one(there, FULL),
                "saved with half a bottle in it, it goes on with that one: " + track.at + ", " + said(there));
            check(count == 2 && Math.abs(all - 80) < 0.1, "and nothing is lost or made: " + count + " bottles, " + all + " in all");
        });
    }

    private void robbed() {
        // Arrange
        Site broken = next(), robbed = next();
        List<ItemStack> first = new ArrayList<>(), second = new ArrayList<>();
        Track track = track(s -> {
            belt(s, broken, true, 80, Held.BOTTOM, FAST);
            belt(s, robbed, true, 80, Held.BOTTOM, FAST);
        });

        // Act
        track.after(5, s -> {
            put(s, broken, new ItemStack(PressureBlocks.VACUUM_BOTTLE, 2));
            put(s, robbed, new ItemStack(PressureBlocks.VACUUM_BOTTLE, 2));
        }).then(s -> coupler(s, broken).vu() > 4 && coupler(s, robbed).vu() > 4, s -> {
            s.overworld().destroyBlock(broken.at, false);
            belt(s, robbed).getInventory().getTransportedItems().clear();
        }).then(s -> lies(s, broken).size() == 2, s -> first.addAll(lies(s, broken)))
            .then(s -> !lies(s, robbed).isEmpty(), s -> second.addAll(lies(s, robbed)));

        // Assert
        track.asserts(server -> {
            check(first.stream().mapToInt(ItemStack::getCount).sum() == 2 && first.stream().anyMatch(stack -> holds(stack) > 15),
                "a broken coupler drops the bottle it had in it: " + track.at + ", " + said(first));
            check(second.size() == 1 && holds(second.getFirst()) > 15, "and so does one whose stack is taken away: " + said(second));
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

    /** Lets all of them run at once, looks at the first one's bottle while it is filled and after, and then checks each. */
    private void sideBySide(ClientGameTestContext context, TestServerContext server, Site watched) {
        server.runOnServer(s -> {
            tracks.forEach(track -> track.builds.accept(s));
            player(s).setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.getDefaultInstance());
        });
        look(server, watched.at.offset(0, -1, -4), 0, 10);
        boolean seen = false, shot = false;
        for (int tick = 0; tick < 2 * THROUGH && tracks.stream().anyMatch(track -> !track.done()); tick++) {
            context.waitTick();
            int now = tick;
            server.runOnServer(s -> tracks.forEach(track -> track.tick(s, now)));
            if (!seen && server.computeOnServer(s -> coupler(s, watched).vu() > 5)) {
                seen = true;
                check(context.computeOnClient(mc -> mc.level.getBlockEntity(watched.at) instanceof VacuumCouplerBlockEntity coupler
                    && coupler.grips() && coupler.work() == Work.FILLS && coupler.vu() > 4), "the client sees a bottle filled");
                context.takeScreenshot("vacuum_coupler_fills");
            }
            if (!shot && server.computeOnServer(s -> past(s, watched) == 1)) {
                shot = true;
                context.takeScreenshot("vacuum_coupler_filled");
            }
        }
        tracks.forEach(track -> track.asserts.accept(server));
    }

    /** The next free place in the Overworld. */
    private Site next() {
        int at = row++;
        return new Site(BASE.offset(at % 2 * 14, 0, at / 2 * 6));
    }

    /** A coupler over a running belt that ends at a wall, so that nothing falls off. */
    private static void belt(MinecraftServer server, Site site, boolean into, float tank, int strength, int rpm) {
        ServerLevel level = server.overworld();
        BlockPos from = site.below().west(HALF), to = site.below().east(HALF);
        BlockState shaft = AllBlocks.SHAFT.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
        level.setBlockAndUpdate(from, shaft);
        level.setBlockAndUpdate(to, shaft);
        BeltConnectorItem.createBelts(level, from, to);
        BlockPos motor = from.north();
        level.setBlockAndUpdate(motor, AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
        ((CreativeMotorBlockEntity) level.getBlockEntity(motor)).generatedSpeed.setValue(64);
        for (BlockPos end : List.of(from.west(), to.east()))
            level.setBlockAndUpdate(end, Blocks.SMOOTH_STONE.defaultBlockState());
        level.setBlockAndUpdate(site.at, PressureBlocks.VACUUM_COUPLER.defaultBlockState());
        line(server, site, into, tank, strength, rpm);
    }

    /** A line on top of what stands there, a pump that way at so many RPM, and a tank with so much of that strength. */
    private static void line(MinecraftServer server, Site site, boolean into, float tank, int strength, int rpm) {
        ServerLevel level = server.overworld();
        tank(level, site.tank(), tank, strength);
        for (BlockPos pipe : List.of(site.at.above(), site.tank().east()))
            level.setBlockAndUpdate(pipe, PressureBlocks.VACUUM_LINE.defaultBlockState());
        level.setBlockAndUpdate(site.pump(), PressureBlocks.VACUUM_PUMP.defaultBlockState()
            .setValue(VacuumPumpBlock.FACING, into ? Direction.EAST : Direction.WEST));
        level.setBlockAndUpdate(site.pump().north(), AllBlocks.COGWHEEL.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        level.setBlockAndUpdate(site.pump().north().west(), AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        turn(level, site.pump(), rpm);
    }

    private static void turn(ServerLevel level, BlockPos pump, int rpm) {
        ((CreativeMotorBlockEntity) level.getBlockEntity(pump.north().west())).generatedSpeed.setValue(rpm);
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
        level.setBlockAndUpdate(at, PressureBlocks.VACUUM_BOTTLE.defaultBlockState());
        PressureHolder.at(level, at).held().add(Held.BOTTOM, holds);
    }

    /** One with so much of that strength in it. */
    private static ItemStack bottle(float holds, int strength) {
        ItemStack bottle = new ItemStack(PressureBlocks.VACUUM_BOTTLE);
        DataComponentMap.Builder components = DataComponentMap.builder();
        Held held = new Held();
        held.add(strength, holds);
        held.write(components, ElsewhereDataComponents.STORED_PRESSURE);
        bottle.applyComponents(components.set(DataComponents.MAX_STACK_SIZE, 1).build());
        return bottle;
    }

    private static float holds(ItemStack bottle) {
        return bottle.is(PressureBlocks.VACUUM_BOTTLE.asItem()) ? bottle.getOrDefault(ElsewhereDataComponents.STORED_PRESSURE, 0F) : 0;
    }

    private static PressureHolder holder(MinecraftServer server, BlockPos at) {
        return PressureHolder.at(server.overworld(), at);
    }

    /** What the bottle in the hand and the block there hold. */
    private static String both(MinecraftServer server, BlockPos at) {
        return tenths(holds(hand(server))) + " | " + tenths(holder(server, at).held().total());
    }

    private static double tenths(double lungs) {
        return Math.round(lungs * 10) / 10.0;
    }

    private static boolean one(List<ItemStack> bottles, float holds) {
        return bottles.stream().filter(stack -> Math.abs(holds(stack) - holds) < 0.1F).mapToInt(ItemStack::getCount).sum() == 1;
    }

    private static List<String> said(List<ItemStack> bottles) {
        return bottles.stream().map(stack -> stack.getCount() + " with " + tenths(holds(stack))).toList();
    }

    /** What is left in the tank. */
    private static double left(TestServerContext server, Site site) {
        return server.computeOnServer(s -> holder(s, site.tank()).held().total());
    }

    private static VacuumCouplerBlockEntity coupler(MinecraftServer server, Site site) {
        return (VacuumCouplerBlockEntity) server.overworld().getBlockEntity(site.at);
    }

    private static DepotBlockEntity depot(MinecraftServer server, Site site) {
        return (DepotBlockEntity) server.overworld().getBlockEntity(site.below());
    }

    private static BeltBlockEntity belt(MinecraftServer server, Site site) {
        return BeltHelper.getSegmentBE(server.overworld(), site.below()).getControllerBE();
    }

    private static void put(MinecraftServer server, Site site, ItemStack stack) {
        BlockPos first = site.below().relative(belt(server, site).getMovementFacing(), -HALF);
        ItemStack left = BlockEntityBehaviour.get(server.overworld(), first, DirectBeltInputBehaviour.TYPE).handleInsertion(stack, Direction.UP, false);
        if (!left.isEmpty())
            throw new IllegalStateException("The belt at " + first + " did not take " + stack);
    }

    private static List<ItemStack> bottles(MinecraftServer server, Site site) {
        return belt(server, site).getInventory().getTransportedItems().stream().map(item -> item.stack.copy())
            .filter(stack -> stack.is(PressureBlocks.VACUUM_BOTTLE.asItem())).toList();
    }

    /** All bottles on the belt, and the one the coupler took off its stack. */
    private static int count(MinecraftServer server, Site site) {
        CompoundTag saved = coupler(server, site).saveWithFullMetadata(server.registryAccess());
        return bottles(server, site).stream().mapToInt(ItemStack::getCount).sum() + (saved.contains("Inside") ? 1 : 0);
    }

    /** How many stacks are on the belt behind the coupler. */
    private static int past(MinecraftServer server, Site site) {
        BeltBlockEntity belt = belt(server, site);
        float way = Math.signum(belt.getDirectionAwareBeltMovementSpeed()), middle = BeltHelper.getSegmentBE(server.overworld(), site.below()).index + 0.5F;
        return (int) belt.getInventory().getTransportedItems().stream().filter(item -> (item.beltPosition - middle) * way > 0.4F).count();
    }

    /** What lies about there or fell onto the belt. */
    private static List<ItemStack> lies(MinecraftServer server, Site site) {
        List<ItemStack> lies = new ArrayList<>(bottles(server, site));
        server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(site.at).inflate(4, 80, 2.5)).forEach(item -> lies.add(item.getItem().copy()));
        return lies;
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
