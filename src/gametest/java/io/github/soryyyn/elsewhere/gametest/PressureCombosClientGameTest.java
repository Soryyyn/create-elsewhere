package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Every pressure machine with every other: each as the source and as the target of a pump, right beside it and through lines, with
 * engines on them, several on one line, and pumps in a row. Counts what each shows and does tick by tick, as a machine
 * that starts and stops all the time looks fine in a picture. The world's ticks run as fast as they can.
 */
public class PressureCombosClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos BASE = new BlockPos(0, 120, 0);
    private static final int COLUMNS = 14;
    /** What a condenser makes. */
    private static final int WEAK = Held.strength(CondenserBlockEntity.MOST);

    private enum Kind {
        LUNG, RECEIVER, TANK, CONDENSER, CHAMBER, DECOMPRESSOR;

        void place(ServerLevel level, BlockPos at) {
            switch (this) {
                case LUNG -> level.setBlockAndUpdate(at, PressureBlocks.VOID_LUNG.defaultBlockState());
                case RECEIVER -> level.setBlockAndUpdate(at, PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
                case TANK -> {
                    level.setBlockAndUpdate(at, PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
                    level.setBlockAndUpdate(at.above(), PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
                }
                case CONDENSER -> {
                    level.setBlockAndUpdate(at.below(), block("create:blaze_burner").defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
                    ((BlazeBurnerBlockEntity) level.getBlockEntity(at.below())).isCreative = true;
                    level.setBlockAndUpdate(at, PressureMachines.CONDENSER.defaultBlockState());
                }
                case CHAMBER -> level.setBlockAndUpdate(at,
                    Block.updateFromNeighbourShapes(PressureMachines.CRYSTALLIZATION_CHAMBER.defaultBlockState(), level, at));
                case DECOMPRESSOR -> {
                    level.setBlockAndUpdate(at.below(3), Blocks.SMOOTH_STONE.defaultBlockState());
                    level.setBlockAndUpdate(at.below(2), block("create:basin").defaultBlockState());
                    level.setBlockAndUpdate(at, PressureMachines.DECOMPRESSOR.defaultBlockState());
                }
            }
        }

        /** Keeps it in potions, water, dust and pearls, and takes out what it made. Says whether a potion went in. */
        boolean supply(ServerLevel level, BlockPos at) {
            if (this == CONDENSER && level.getBlockEntity(at) instanceof CondenserBlockEntity condenser) {
                condenser.takeBottles();
                return condenser.addPotion(PotionContents.createItemStack(Items.POTION, Potions.SLOW_FALLING));
            }
            if (this == CHAMBER && level.getBlockEntity(at) instanceof CrystallizationChamberBlockEntity chamber) {
                chamber.water().fill(1000);
                chamber.add(new ItemStack(DepthsItems.LITTORITE_DUST));
                chamber.takeShards();
            }
            if (this == DECOMPRESSOR && level.getBlockEntity(at.below(2)) instanceof BasinBlockEntity basin) {
                if (basin.itemCapability.getItem(0).isEmpty())
                    basin.itemCapability.setItem(0, new ItemStack(Items.ENDER_PEARL, 16));
                Storage<FluidVariant> fluids = FluidStorage.SIDED.find(level, at.below(2), Direction.UP);
                if (fluids != null)
                    try (Transaction out = Transaction.openOuter()) {
                        for (StorageView<FluidVariant> view : fluids)
                            if (!view.isResourceBlank())
                                fluids.extract(view.getResource(), view.getAmount(), out);
                        out.commit();
                    }
            }
            return false;
        }
    }

    /** Some machines, what keeps them supplied, and how often each of them changed what it shows. */
    private static final class Rig {
        final String name;
        final BlockPos at;
        final List<BlockPos> watched = new ArrayList<>(), pumps = new ArrayList<>();
        final List<Consumer<ServerLevel>> supplies = new ArrayList<>(), starts = new ArrayList<>();
        final Map<BlockPos, BlockState> last = new TreeMap<>();
        final Map<BlockPos, Boolean> turned = new TreeMap<>();
        final Map<String, Integer> changes = new TreeMap<>();
        final Map<String, BlockPos> holders = new TreeMap<>();
        final List<Consumer<ServerLevel>> checks = new ArrayList<>();
        final Map<String, Float> began = new TreeMap<>(), early = new TreeMap<>();
        final StringBuilder notes = new StringBuilder();
        int potions;
        float cooked;

        Rig(String name, BlockPos at) {
            this.name = name;
            this.at = at;
        }

        Rig holder(ServerLevel level, String label, Kind kind, BlockPos pos, float atm) {
            kind.place(level, pos);
            holders.put(label, pos);
            watched.add(pos);
            supplies.add(l -> potions += kind.supply(l, pos) ? 1 : 0);
            starts.add(l -> {
                if (kind == Kind.LUNG)
                    aim(l, pos);
                force(l, pos, atm);
            });
            return this;
        }

        /** Turns a lung's output to the line or pump beside it, or else to the engine. */
        private static void aim(ServerLevel level, BlockPos lung) {
            for (List<Block> joined : List.<List<Block>>of(List.of(PressureBlocks.VACUUM_LINE, PressureBlocks.VACUUM_PUMP), List.of(PressureBlocks.ATMOSPHERIC_ENGINE)))
                for (Direction side : Direction.values())
                    if (joined.contains(level.getBlockState(lung.relative(side)).getBlock())) {
                        level.setBlockAndUpdate(lung, level.getBlockState(lung).setValue(VoidLungBlock.FACING, side));
                        return;
                    }
        }

        Rig lines(ServerLevel level, BlockPos... at) {
            for (BlockPos pos : at) {
                level.setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(PressureBlocks.VACUUM_LINE.defaultBlockState(), level, pos));
                watched.add(pos);
            }
            return this;
        }

        /** A pump along x, with a cogwheel beside it and a motor on that, which starts with the others. */
        Rig pump(ServerLevel level, BlockPos pump, Direction facing, int rpm) {
            return pump(level, pump, facing, rpm, Direction.NORTH);
        }

        Rig pump(ServerLevel level, BlockPos pump, Direction facing, int rpm, Direction beside) {
            level.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, facing));
            BlockPos cog = pump.relative(beside), motor = cog.west();
            level.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            level.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
            ((CreativeMotorBlockEntity) level.getBlockEntity(motor)).generatedSpeed.setValue(0);
            starts.add(l -> ((CreativeMotorBlockEntity) l.getBlockEntity(motor)).generatedSpeed.setValue(-rpm));
            watched.add(pump);
            pumps.add(pump);
            return this;
        }

        Rig engine(ServerLevel level, BlockPos at, Direction facing) {
            level.setBlockAndUpdate(at, PressureBlocks.ATMOSPHERIC_ENGINE.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
            watched.add(at);
            return this;
        }

        void watch(ServerLevel level) {
            for (BlockPos pos : watched) {
                BlockState now = level.getBlockState(pos), before = last.put(pos, now);
                if (before != null && before != now) {
                    if (before.getBlock() != now.getBlock())
                        count("GONE " + name(before));
                    else
                        for (Property<?> property : now.getProperties())
                            if (!before.getValue(property).equals(now.getValue(property)))
                                count(name(now) + "." + property.getName() + " " + pos.subtract(at).toShortString());
                }
                if (level.getBlockEntity(pos) instanceof KineticBlockEntity kinetic) {
                    boolean turns = kinetic.getSpeed() != 0;
                    Boolean did = turned.put(pos, turns);
                    if (did != null && did != turns)
                        count(name(now) + " starts/stops " + pos.subtract(at).toShortString());
                }
            }
        }

        private void count(String what) {
            changes.merge(what, 1, Integer::sum);
        }

        float holds(ServerLevel level, String label) {
            return level.getBlockEntity(holders.get(label)) instanceof PressureHolder holder ? holder.pressure() : Float.NaN;
        }

        /** What all its holders hold together. */
        float sum(ServerLevel level) {
            float sum = 0;
            for (String label : holders.keySet())
                sum += holds(level, label);
            return sum;
        }

        String atms(ServerLevel level) {
            StringBuilder text = new StringBuilder();
            holders.forEach((label, pos) -> text.append(String.format(Locale.ROOT, "%s %.3f ", label,
                level.getBlockEntity(pos) instanceof PressureHolder holder ? holder.pressure() : Float.NaN)));
            return text.toString();
        }
    }

    private final List<Rig> rigs = new ArrayList<>();
    private final List<String> failures = new ArrayList<>(), wavering = new ArrayList<>(), broken = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            // Arrange
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamemode spectator @a", "time set noon"))
                server.runCommand(command);
            for (int x = 0; x < 16; x++)
                for (int z = 0; z < 16; z++) {
                    int chunkX = x, chunkZ = z;
                    server.runOnServer(s -> s.overworld().setChunkForced(chunkX, chunkZ, true));
                }
            context.waitTicks(40);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                pairs(level);
                chains(level);
                engines(level);
                shared(level);
                meshed(level);
            });

            // Act
            for (int[] part : new int[][] {{5, 0}, {100, 1}, {1300, 2}, {1200, 3}}) {
                for (int done = 0; done < part[0]; done += 100) {
                    int now = Math.min(100, part[0] - done);
                    server.runOnServer(s -> run(s.overworld(), now));
                    context.waitTick();
                }
                server.runOnServer(s -> after(s.overworld(), part[0], part[1]));
            }

            // Assert
            server.runOnServer(s -> {
                for (Rig rig : rigs) {
                    LOGGER.info("COMBO {}{}", rig.name, rig.notes);
                    rig.checks.forEach(check -> check.accept(s.overworld()));
                }
                check(wavering.isEmpty(), "no machine starts, stops or changes its looks more than once in 5 seconds, whatever it is joined to: "
                    + wavering.size() + " do " + wavering.stream().limit(12).toList());
                check(broken.isEmpty(), "and none breaks: " + broken);
                placed(s.overworld(), s.getPlayerList().getPlayers().getFirst());
                shortened(s.overworld());
                cut(s.overworld());
                mixed(s.overworld());
                kept(s.overworld());
                unloaded(s.overworld());
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Pressure combinations test failed: " + failures);
    }

    private void after(ServerLevel level, int ticks, int part) {
        for (Rig rig : rigs) {
            if (part == 0)
                rig.starts.forEach(start -> start.accept(level));
            for (String label : rig.holders.keySet())
                if (part == 0)
                    rig.began.put(label, rig.holds(level, label));
                else if (part == 1)
                    rig.early.put(label, rig.holds(level, label));
            if (part == 0) {
                rig.potions = 0;
                rig.cooked = cooked(level, rig);
            }
            rig.notes.append(" | ").append(rig.atms(level)).append(part == 0 ? "" : rig.changes.toString());
            rig.changes.forEach((what, times) -> {
                if (what.startsWith("GONE"))
                    broken.add(rig.name + ": " + what);
                else if (part > 1 && times > ticks / 100)
                    wavering.add(rig.name + ": " + what + " " + times + "x");
            });
            rig.changes.clear();
        }
    }

    private void run(ServerLevel level, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            for (Rig rig : rigs)
                rig.supplies.forEach(supply -> supply.accept(level));
            level.tick(() -> true);
            for (Rig rig : rigs)
                rig.watch(level);
        }
    }

    private Rig rig(String name) {
        int i = rigs.size();
        Rig rig = new Rig(name, BASE.offset(2 + i % COLUMNS * 16, 0, 4 + i / COLUMNS * 8));
        rigs.add(rig);
        return rig;
    }

    private void pairs(ServerLevel level) {
        for (Kind from : Kind.values())
            for (Kind to : Kind.values()) {
                Rig direct = rig("direct " + from + ">" + to);
                direct.holder(level, "from", from, direct.at, full(from)).pump(level, direct.at.east(), Direction.EAST, 64)
                    .holder(level, "to", to, direct.at.east(2), 0);
                pair(direct, from, to);
                Rig lined = rig("lines " + from + ">" + to);
                lined.holder(level, "from", from, lined.at, full(from)).lines(level, lined.at.east(), lined.at.east(3))
                    .pump(level, lined.at.east(2), Direction.EAST, 64).holder(level, "to", to, lined.at.east(4), 0);
                pair(lined, from, to);
            }
    }

    /** Only a condenser takes nothing and only a chamber gives nothing; else the pump moves a lung's -10 atm a minute, and loses none. */
    private void pair(Rig rig, Kind from, Kind to) {
        boolean moves = from != Kind.CHAMBER && to != Kind.CONDENSER;
        boolean still = from != Kind.CONDENSER && from != Kind.CHAMBER && from != Kind.DECOMPRESSOR;
        rig.checks.add(level -> {
            float to5 = rig.early.get("to"), from5 = rig.early.get("from");
            if (moves)
                check(to5 > 0.75F && to5 < 0.9F, rig.name + ", the pump fills the target: " + to5 + " in 5 seconds");
            else if (still || to != Kind.CONDENSER)
                check(from == Kind.CHAMBER ? to5 == 0 : from5 == rig.began.get("from"), rig.name + ", nothing moves: " + from5 + " to " + to5);
            if (from == Kind.CONDENSER && moves) {
                float atm = -PressureHolder.at(level, rig.holders.get("to")).atm();
                check(atm < 1.01F && (atm > 0.9F || to == Kind.RECEIVER || to == Kind.TANK), rig.name + ", what a condenser made never pulls harder than -1 atm: " + atm);
            }
            if (still && to.ordinal() <= Kind.TANK.ordinal())
                check(Math.abs(rig.sum(level) - rig.began.get("from")) < 0.01F, rig.name + ", nothing is lost: " + rig.sum(level));
        });
    }

    private void chains(ServerLevel level) {
        for (Kind from : List.of(Kind.TANK, Kind.CONDENSER))
            for (Kind to : Kind.values())
                for (int rpm : new int[] {1, 4, 16, 256})
                    for (boolean engine : to == Kind.LUNG ? new boolean[] {false} : new boolean[] {false, true}) {
                        Rig rig = rig("chain " + from + ">" + to + (engine ? ">ENGINE" : "") + " at " + rpm);
                        rig.holder(level, "from", from, rig.at, full(from)).lines(level, rig.at.east(), rig.at.east(3))
                            .pump(level, rig.at.east(2), Direction.EAST, rpm).holder(level, "to", to, rig.at.east(4), to == Kind.CONDENSER || from == Kind.CONDENSER && !engine ? 0 : 1);
                        if (engine)
                            rig.engine(level, rig.at.east(5), Direction.EAST);
                        else if (from == Kind.CONDENSER && to.ordinal() <= Kind.TANK.ordinal())
                            rig.checks.add(l -> {
                                float made = rig.sum(l) - rig.began.get("from") - rig.began.get("to"), cooked = rig.potions + cooked(l, rig) - rig.cooked;
                                check(Math.abs(made - cooked) < 0.1F, rig.name + ", a potion makes a lung's 1 atm however slowly it is drawn: "
                                    + cooked + " potions cooked, " + made + " made");
                            });
                    }
    }

    private static float cooked(ServerLevel level, Rig rig) {
        BlockPos from = rig.holders.get("from");
        return from != null && level.getBlockEntity(from) instanceof CondenserBlockEntity condenser ? condenser.progress() : 0;
    }

    private void engines(ServerLevel level) {
        for (Kind on : Kind.values())
            for (float atm : new float[] {0.5F, 1, 10}) {
                Rig rig = rig("engine on " + on + " at " + atm);
                rig.holder(level, "on", on, rig.at, on == Kind.CONDENSER ? Math.min(1, atm) : atm).engine(level, rig.at.east(), Direction.EAST);
                level.setBlockAndUpdate(rig.at.east(2), block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            }
    }

    /** A source, a pump and a line to two targets two blocks apart. */
    private Rig fork(ServerLevel level, String name, Kind near, Kind far, float atm, int rpm) {
        Rig rig = rig(name);
        return rig.holder(level, "from", Kind.TANK, rig.at, 10)
            .lines(level, rig.at.east(), rig.at.east(3), rig.at.east(3).south(), rig.at.east(3).south(2))
            .pump(level, rig.at.east(2), Direction.EAST, rpm).holder(level, "near", near, rig.at.east(4), atm)
            .holder(level, "far", far, rig.at.east(4).south(2), atm);
    }

    private void shared(ServerLevel level) {
        for (Kind kind : List.of(Kind.LUNG, Kind.RECEIVER, Kind.CHAMBER, Kind.DECOMPRESSOR)) {
            Rig out = fork(level, "one TANK to two " + kind, kind, kind, 0, 64);
            out.checks.add(l -> check(out.early.get("near") > 0.35F && Math.abs(out.early.get("near") - out.early.get("far")) < 0.05F,
                out.name + ", they share: " + out.early));
            Rig in = rig("two " + kind + " to one TANK");
            in.holder(level, "near", kind, in.at, 10).holder(level, "far", kind, in.at.south(2), 10)
                .lines(level, in.at.east(), in.at.east().south(), in.at.east().south(2), in.at.east(3))
                .pump(level, in.at.east(2), Direction.EAST, 64).holder(level, "to", Kind.TANK, in.at.east(4), 0);
            if (kind != Kind.CHAMBER)
                in.checks.add(l -> check(in.early.get("to") > 0.75F && Math.abs(in.early.get("near") - in.early.get("far")) < 0.65F,
                    in.name + ", it draws from both: " + in.early));
        }
        Rig mixed = fork(level, "one TANK to RECEIVER and DECOMPRESSOR", Kind.RECEIVER, Kind.DECOMPRESSOR, 0, 64);
        mixed.checks.add(l -> check(mixed.holds(l, "far") > 9, mixed.name + ", the Decompressor gets its part: " + mixed.atms(l)));
        fork(level, "one TANK to two DECOMPRESSOR at 32", Kind.DECOMPRESSOR, Kind.DECOMPRESSOR, 10, 32);
        for (int second : new int[] {64, 32, 0}) {
            Rig row = rig("two pumps in a row, the second at " + second);
            row.holder(level, "from", Kind.RECEIVER, row.at, 10).lines(level, row.at.east(), row.at.east(3), row.at.east(4), row.at.east(6))
                .pump(level, row.at.east(2), Direction.EAST, 64).pump(level, row.at.east(5), Direction.EAST, second)
                .holder(level, "to", Kind.RECEIVER, row.at.east(7), 0);
            row(row, second);
        }
        Rig touching = rig("two pumps touching, the second at 32");
        touching.holder(level, "from", Kind.RECEIVER, touching.at, 10).pump(level, touching.at.east(), Direction.EAST, 64)
            .pump(level, touching.at.east(2), Direction.EAST, 32, Direction.SOUTH).holder(level, "to", Kind.RECEIVER, touching.at.east(3), 0);
        row(touching, 32);
        Rig between = rig("two pumps in a row, a RECEIVER between");
        between.holder(level, "from", Kind.RECEIVER, between.at, 10).pump(level, between.at.east(2), Direction.EAST, 64).lines(level, between.at.east())
            .holder(level, "middle", Kind.RECEIVER, between.at.east(3), 0).lines(level, between.at.east(4)).pump(level, between.at.east(5), Direction.EAST, 64)
            .holder(level, "to", Kind.RECEIVER, between.at.east(6), 0);
        row(between, 64);
        for (int rpm : new int[] {64, -64})
            for (Direction facing : new Direction[] {Direction.EAST, Direction.WEST}) {
                Rig way = rig("pump facing " + facing + " turning " + rpm);
                way.holder(level, "west", Kind.RECEIVER, way.at, 5).pump(level, way.at.east(), facing, rpm).holder(level, "zeast", Kind.RECEIVER, way.at.east(2), 5);
                way.checks.add(l -> {
                    float gained = way.early.get(facing == Direction.EAST ? "zeast" : "west") - 40;
                    check(gained > 0.75F, way.name + ", it pumps to its front whichever way it turns, as Create's does: " + gained);
                });
            }
        big(level);
    }

    /**
     * Four condensers side by side, a pump at each, the pumps' cogs meshed so that every second one turns the other way, and
     * one line from all of them to a receiver: a build of the user's, where every second condenser kept its pressure.
     */
    private void meshed(ServerLevel level) {
        for (int rpm : new int[] {128, -128}) {
            Rig rig = rig("four condensers with meshed pumps at " + rpm);
            List<String> condensers = new ArrayList<>();
            for (int x = 0; x < 4; x++) {
                condensers.add("condenser " + (x + 1));
                rig.holder(level, condensers.get(x), Kind.CONDENSER, rig.at.east(x), 1);
                BlockPos pump = rig.at.offset(x, 0, 1);
                level.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.SOUTH));
                rig.watched.add(pump);
                rig.lines(level, pump.south());
            }
            rig.lines(level, rig.at.offset(2, 0, 3), rig.at.offset(2, 0, 4)).holder(level, "to", Kind.TANK, rig.at.offset(2, 0, 5), 0);
            level.setBlockAndUpdate(rig.at.offset(2, 2, 5), PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
            BlockPos cog = rig.at.offset(4, 0, 1), motor = cog.south();
            level.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            level.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
            ((CreativeMotorBlockEntity) level.getBlockEntity(motor)).generatedSpeed.setValue(0);
            rig.starts.add(l -> ((CreativeMotorBlockEntity) l.getBlockEntity(motor)).generatedSpeed.setValue(rpm));
            rig.checks.add(l -> {
                List<Float> early = condensers.stream().map(rig.early::get).toList(), late = condensers.stream().map(label -> rig.holds(l, label)).toList();
                check(early.stream().allMatch(left -> left < 0.5F) && late.stream().allMatch(left -> left < 0.01F), rig.name
                    + ", all four are pumped out: " + early + " after 5 seconds, then " + late + ", the receiver has " + rig.holds(l, "to"));
            });
        }
    }

    /** Pumps in a row bring as much as the slowest of them moves. */
    private void row(Rig rig, int slowest) {
        rig.checks.add(l -> {
            float got = rig.early.get("to"), most = slowest / 64F * 100 / 120;
            check(got <= most + 0.05F && got >= most - 0.1F, rig.name + ", as much comes through as the slower one moves, " + most + ": " + got);
            check(Math.abs(rig.sum(l) - 80) < 0.2F, rig.name + ", nothing is lost but what is still in a pump: " + rig.sum(l));
        });
    }

    /** The biggest tank there is, nearly full: so little a tick must still count beside so much. */
    private void big(ServerLevel level) {
        for (boolean in : new boolean[] {true, false}) {
            BlockPos corner = BASE.offset(in ? 100 : 130, 20, 180);
            for (int y = 0; y < 32; y++)
                for (int x = 0; x < 3; x++)
                    for (int z = 0; z < 3; z++)
                        level.setBlockAndUpdate(corner.offset(x, y, z), PressureBlocks.VACUUM_RECEIVER.defaultBlockState());
            Rig rig = new Rig(in ? "LUNG to the biggest tank at 4" : "the biggest tank to a LUNG at 4", corner);
            rigs.add(rig);
            rig.holder(level, "lung", Kind.LUNG, in ? corner.west(2) : corner.east(4), in ? 10 : 0)
                .pump(level, in ? corner.west() : corner.east(3), Direction.EAST, 4);
            rig.starts.add(l -> force(l, corner, 9));
            rig.checks.add(l -> {
                float tank = PressureHolder.at(l, corner).pressure() - 9 * 32 * 9 * 8, lung = rig.holds(l, "lung") - (in ? 10 : 0);
                check(Math.abs(lung) > 1 && Math.abs(tank + lung) < 0.03F, rig.name + ", none is lost or made: the tank " + tank + ", the lung " + lung);
            });
        }
    }

    /** Set down by hand on each side of a machine, looking every way. Of a lung, which stands with its output up, an engine takes only that side. */
    private void placed(ServerLevel level, ServerPlayer player) {
        // Arrange
        BlockPos at = BASE.offset(20, 40, 20);
        for (Kind kind : List.of(Kind.LUNG, Kind.RECEIVER, Kind.CONDENSER, Kind.CHAMBER, Kind.DECOMPRESSOR)) {
            kind.place(level, at);
            level.setBlockAndUpdate(at.below(), Blocks.AIR.defaultBlockState());
            List<String> pumps = new ArrayList<>(), engines = new ArrayList<>();

            // Act
            for (Direction side : Direction.values())
                for (boolean shaft : new boolean[] {false, true}) {
                    BlockPos there = at.relative(side), beside = there.relative(side.getClockWise(side.getAxis() == Direction.Axis.Y ? Direction.Axis.X : Direction.Axis.Y));
                    Direction.Axis along = side.getAxis() == Direction.Axis.Y ? Direction.Axis.Z : side.getClockWise().getAxis();
                    level.setBlockAndUpdate(beside, shaft ? block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, along) : Blocks.AIR.defaultBlockState());
                    for (int yaw = 0; yaw < 360; yaw += 30)
                        for (int pitch = -80; pitch <= 80; pitch += 40) {
                            player.setYRot(yaw);
                            player.setXRot(pitch);
                            BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(PressureBlocks.VACUUM_PUMP),
                                new BlockHitResult(Vec3.atCenterOf(at).relative(side, 0.5), side, at, false));
                            Direction pump = PressureBlocks.VACUUM_PUMP.getStateForPlacement(context).getValue(VacuumPumpBlock.FACING);
                            Direction engine = PressureBlocks.ATMOSPHERIC_ENGINE.getStateForPlacement(context).getValue(BlockStateProperties.FACING);
                            String look = side + (shaft ? " with a shaft" : "") + " " + yaw + "/" + pitch;
                            if (kind == Kind.CONDENSER && pump == side.getOpposite() || kind == Kind.CHAMBER && pump == side)
                                pumps.add(look);
                            if (engine != side && (kind != Kind.LUNG || side == Direction.UP))
                                engines.add(look);
                        }
                    level.setBlockAndUpdate(beside, Blocks.AIR.defaultBlockState());
                }

            // Assert
            check(pumps.isEmpty(), "a pump set down on a " + kind + " never pumps the way it cannot: " + pumps.size() + " " + pumps.stream().limit(3).toList());
            check(engines.isEmpty(), "an engine set down on a " + kind + " has it at its back: " + engines.size() + " not " + engines.stream().limit(3).toList());
            for (int y = -3; y < 3; y++)
                level.setBlockAndUpdate(at.above(y), Blocks.AIR.defaultBlockState());
        }
    }

    /** A pillar of three loses its top while a crystal grows. */
    private void shortened(ServerLevel level) {
        // Arrange
        BlockPos at = BASE.offset(40, 40, 20);
        for (int y = 0; y < 3; y++)
            Kind.CHAMBER.place(level, at.above(y));
        level.tick(() -> true);
        CrystallizationChamberBlockEntity chamber = (CrystallizationChamberBlockEntity) level.getBlockEntity(at);
        level.tick(() -> true);
        chamber.water().fill(3000);
        chamber.add(new ItemStack(DepthsItems.LITTORITE_DUST, 3));
        force(level, at, 10);
        for (int tick = 0; tick < 100; tick++)
            level.tick(() -> true);
        int grows = chamber.layers();

        // Act
        level.destroyBlock(at.above(2), false);
        for (int tick = 0; tick < 2500; tick++)
            level.tick(() -> true);

        // Assert
        int shards = chamber.hold().getItem(CrystallizationChamberBlockEntity.SHARDS).getCount();
        check(grows == 3 && shards == 2, "a pillar of " + grows + " that loses a layer while it grows gives a shard for each layer left: " + shards);
    }

    /** A line is broken while a pump moves pressure through it, and mended. */
    private void cut(ServerLevel level) {
        // Arrange
        BlockPos at = BASE.offset(60, 40, 20);
        Rig rig = new Rig("cut", at);
        rig.holder(level, "from", Kind.RECEIVER, at, 10).lines(level, at.east(), at.east(3), at.east(4), at.east(5))
            .pump(level, at.east(2), Direction.EAST, 64).holder(level, "to", Kind.RECEIVER, at.east(6), 0);
        run(level, 5);
        rig.starts.forEach(start -> start.accept(level));
        run(level, 40);

        // Act
        level.destroyBlock(at.east(4), false);
        run(level, 21);
        float cut = rig.holds(level, "to");
        run(level, 60);
        float after = rig.holds(level, "to");
        rig.lines(level, at.east(4));
        run(level, 60);

        // Assert
        check(cut > 0.2F && after == cut && rig.holds(level, "to") > cut + 0.25F, "a broken line stops the pump within a second, a mended one starts it again: "
            + cut + ", " + after + ", " + rig.holds(level, "to"));
    }

    /** Pressure of two strengths, from a condenser and from the bottom of the void, through one pump and through two in a row. */
    private void mixed(ServerLevel level) {
        for (boolean two : new boolean[] {false, true})
            for (float there : new float[] {0, 5}) {
                // Arrange
                BlockPos at = BASE.offset(80 + (two ? 16 : 0), 40, 20 + (int) there * 2);
                Rig rig = new Rig("mixed", at);
                rig.holder(level, "from", Kind.RECEIVER, at, 0).pump(level, at.east(), Direction.EAST, 256)
                    .holder(level, "to", Kind.LUNG, at.east(two ? 5 : 2), there);
                if (two)
                    rig.lines(level, at.east(2), at.east(3)).pump(level, at.east(4), Direction.EAST, 256);
                run(level, 5);
                rig.starts.forEach(start -> start.accept(level));
                PressureHolder from = PressureHolder.at(level, at), to = PressureHolder.at(level, rig.holders.get("to"));
                float weak = from.fill(WEAK, 100, false), strong = from.fill(Held.BOTTOM, 32, false), more = from.fill(WEAK, 100, true);

                // Act
                run(level, 600);

                // Assert
                String name = (two ? "two pumps" : "a pump") + " to a lung at -" + there + " atm: ";
                check(weak == 8 && strong == 32 && more == 0, name + "a receiver takes a condenser's pressure to -1 atm, then only stronger: " + weak + ", " + strong + ", " + more);
                check(Math.abs(to.pressure() - 10) < 0.01F, name + "the strong part tops it up to -10 atm: " + to.pressure());
                float passed = there == 0 ? 1 : 0;
                check(Math.abs(to.held().of(WEAK) - passed) < 0.01F, name + "the weak part goes first, but not where it pulls harder already: " + to.held().of(WEAK));
                float left = (float) from.held().of(WEAK);
                check(left <= 8 - passed && left > 7.8F - passed, name + "and the rest of it stays: " + left);
            }

        // Arrange
        BlockPos at = BASE.offset(80, 40, 50);
        Rig rig = new Rig("from -320", at);
        rig.holder(level, "from", Kind.RECEIVER, at, 0).pump(level, at.east(), Direction.EAST, 256).holder(level, "to", Kind.DECOMPRESSOR, at.east(2), 0);
        run(level, 5);
        rig.starts.forEach(start -> start.accept(level));
        PressureHolder from = PressureHolder.at(level, at);
        from.fill(Held.strength(6.625F), 40, false);

        // Act
        run(level, 600);

        // Assert
        check(Math.abs(rig.holds(level, "to") - 6.6F) < 0.01F, "a lung from y -320 brings a Decompressor to -6.6 atm: " + rig.holds(level, "to"));
        from.fill(Held.BOTTOM, 10, false);
        from.fill(WEAK, 100, false);
        float before = from.pressure();
        from.drain(2);
        check(from.held().strengths().equals(List.of(66, Held.BOTTOM)) && Math.abs(before - from.pressure() - 2) < 0.001F,
            "what is used up is the weakest first: " + from.held().strengths());
    }

    /** What remembers how strong its source was, through mining, saving, joining and splitting. */
    private void kept(ServerLevel level) {
        // Arrange
        BlockPos at = BASE.offset(100, 40, 50);
        Kind.TANK.place(level, at);
        run(level, 5);
        PressureHolder tank = PressureHolder.at(level, at);
        tank.fill(WEAK, 16, false);
        tank.fill(Held.BOTTOM, 64, false);
        BlockEntity top = level.getBlockEntity(at.above());

        // Act
        ItemStack mined = Block.getDrops(top.getBlockState(), level, at.above(), top).getFirst();
        ItemStack old = new ItemStack(PressureBlocks.VACUUM_RECEIVER);
        old.set(ElsewhereDataComponents.STORED_PRESSURE, 40F);
        level.destroyBlock(at.above(), false);
        run(level, 2);
        List<PressureHolder> placed = new ArrayList<>();
        for (ItemStack stack : List.of(mined, old)) {
            BlockPos there = at.east(3 + placed.size() * 3);
            Kind.RECEIVER.place(level, there);
            level.getBlockEntity(there).applyComponentsFromItemStack(stack);
            placed.add(PressureHolder.at(level, there));
        }
        CompoundTag saved = level.getBlockEntity(at).saveWithFullMetadata(level.registryAccess());
        PressureHolder loaded = (PressureHolder) BlockEntity.loadStatic(at, level.getBlockState(at), saved, level.registryAccess());

        // Assert
        Map<String, PressureHolder> all = new TreeMap<>(Map.of("the block left", PressureHolder.at(level, at), "the mined one", placed.getFirst(), "a saved one", loaded));
        all.forEach((name, holder) -> check(Math.abs(holder.held().of(WEAK) - 8) < 0.001F && Math.abs(holder.held().of(Held.BOTTOM) - 32) < 0.001F,
            name + " keeps its half of the weak and of the strong part: " + holder.held().of(WEAK) + ", " + holder.held().of(Held.BOTTOM)));
        check(placed.getLast().held().of(Held.BOTTOM) == 40, "one mined before the pressure remembered its source counts as from the bottom of the void");
    }

    /** A line of 60 out into chunks nobody loads. */
    private void unloaded(ServerLevel level) {
        // Arrange
        BlockPos pump = BASE.offset(15, 40, -200);
        for (int x = 0; x <= 4; x++)
            level.setChunkForced(x, pump.getZ() >> 4, true);
        Rig rig = new Rig("unloaded", pump);
        rig.holder(level, "from", Kind.RECEIVER, pump.west(2), 10).lines(level, pump.west());
        for (int x = 1; x <= 60; x++)
            rig.lines(level, pump.east(x));
        rig.pump(level, pump, Direction.EAST, 64);
        for (int x = 1; x <= 4; x++)
            level.setChunkForced(x, pump.getZ() >> 4, false);
        run(level, 5);

        // Act
        rig.starts.forEach(start -> start.accept(level));
        ChunkPos last = new ChunkPos(4, pump.getZ() >> 4);
        for (int tick = 0; tick < 400; tick++)
            level.tick(() -> true);

        // Assert
        check(level.getChunkSource().getChunkNow(last.x(), last.z()) == null, "a chunk nobody loads unloads");
        LineRun run = LineRun.reach(level, pump, Direction.EAST);
        check(run.pipes().size() > 10 && run.pipes().size() < 60, "and a pump's line ends there and does not load it: " + run.pipes().size() + " of 60");
    }

    private static float full(Kind kind) {
        return kind == Kind.CONDENSER ? 1 : 10;
    }

    /** Sets how hard a holder pulls, also where nothing can be put in or taken out. */
    private static void force(ServerLevel level, BlockPos pos, float atm) {
        PressureHolder holder = PressureHolder.at(level, pos);
        ItemStack stack = new ItemStack(level.getBlockState(pos).getBlock());
        float wanted = atm * holder.size();
        if (holder instanceof CondenserBlockEntity || holder instanceof CrystallizationChamberBlockEntity) {
            stack.set(ElsewhereDataComponents.STORED_PRESSURE, wanted);
            level.getBlockEntity(pos).applyComponentsFromItemStack(stack);
            return;
        }
        holder.drain(1000);
        holder.fill(Held.BOTTOM, wanted, false);
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }

    private static String name(BlockState state) {
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }
}
