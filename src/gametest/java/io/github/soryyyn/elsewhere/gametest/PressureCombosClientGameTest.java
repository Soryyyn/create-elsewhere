package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.zurrtum.create.infrastructure.fluids.BottleFluidInventory;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumPumpBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.Liquid;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Stream;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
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
    private enum Kind {
        LUNG, TANK, TALL_TANK, CONDENSER, CHAMBER, DESTABILIZER;

        void place(ServerLevel level, BlockPos at) {
            switch (this) {
                case LUNG -> level.setBlockAndUpdate(at, PressureBlocks.VOID_LUNG.defaultBlockState());
                case TANK -> level.setBlockAndUpdate(at, PressureBlocks.VACUUM_TANK.defaultBlockState());
                case TALL_TANK -> {
                    level.setBlockAndUpdate(at, PressureBlocks.VACUUM_TANK.defaultBlockState());
                    level.setBlockAndUpdate(at.above(), PressureBlocks.VACUUM_TANK.defaultBlockState());
                }
                case CONDENSER -> {
                    level.setBlockAndUpdate(at.below(), block("create:blaze_burner").defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED));
                    ((BlazeBurnerBlockEntity) level.getBlockEntity(at.below())).isCreative = true;
                    level.setBlockAndUpdate(at, PressureMachines.CONDENSER.defaultBlockState());
                }
                case CHAMBER -> level.setBlockAndUpdate(at,
                    Block.updateFromNeighbourShapes(PressureMachines.CRYSTALLIZATION_CHAMBER.defaultBlockState(), level, at));
                case DESTABILIZER -> {
                    level.setBlockAndUpdate(at.below(3), Blocks.SMOOTH_STONE.defaultBlockState());
                    level.setBlockAndUpdate(at.below(2), block("create:basin").defaultBlockState());
                    level.setBlockAndUpdate(at, PressureMachines.DESTABILIZER.defaultBlockState());
                }
            }
        }

        /** Of what it gives when it stands at the start of a line. */
        int strength() {
            return this == CONDENSER ? Liquid.WATER.strength : Held.BOTTOM;
        }

        /** Keeps it in water, dust that grows at that strength and pearls, and takes out what it made. Says whether a bottle went into a condenser. */
        boolean supply(ServerLevel level, BlockPos at, int strength) {
            if (this == CONDENSER && level.getBlockEntity(at) instanceof CondenserBlockEntity condenser) {
                return condenser.pour(PotionContents.createItemStack(Items.POTION, Potions.WATER));
            }
            if (this == CHAMBER && level.getBlockEntity(at) instanceof CrystallizationChamberBlockEntity chamber) {
                chamber.water().fill(1000);
                chamber.add(new ItemStack(strength == Held.BOTTOM ? DepthsItems.HADALITE_DUST : DepthsItems.LITTORITE_DUST));
                chamber.takeShards();
            }
            if (this == DESTABILIZER && level.getBlockEntity(at.below(2)) instanceof BasinBlockEntity basin) {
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
        /** Of the vacuum in all of it. */
        final int strength;
        int bottles;
        float left;

        Rig(String name, BlockPos at) {
            this(name, at, Held.BOTTOM);
        }

        Rig(String name, BlockPos at, int strength) {
            this.name = name;
            this.at = at;
            this.strength = strength;
        }

        /** @param tenths how full it is at the start */
        Rig holder(ServerLevel level, String label, Kind kind, BlockPos pos, float tenths) {
            kind.place(level, pos);
            holders.put(label, pos);
            watched.add(pos);
            supplies.add(l -> bottles += kind.supply(l, pos, strength) ? 1 : 0);
            starts.add(l -> {
                if (kind == Kind.LUNG || kind == Kind.CONDENSER)
                    aim(l, pos, kind == Kind.LUNG ? VoidLungBlock.FACING : CondenserBlock.FACING);
                force(l, pos, strength, tenths);
            });
            return this;
        }

        /** Turns the output of a lung or condenser to the line or pump beside it, or else to the engine. */
        private static void aim(ServerLevel level, BlockPos holder, EnumProperty<Direction> facing) {
            for (List<Block> joined : List.<List<Block>>of(List.of(PressureBlocks.VACUUM_LINE, PressureBlocks.VACUUM_PUMP), List.of(PressureBlocks.ATMOSPHERIC_ENGINE)))
                for (Direction side : Direction.values())
                    if (joined.contains(level.getBlockState(holder.relative(side)).getBlock())) {
                        level.setBlockAndUpdate(holder, level.getBlockState(holder).setValue(facing, side));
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
            return level.getBlockEntity(holders.get(label)) instanceof PressureHolder holder ? holder.amount() : Float.NaN;
        }

        /** What all its holders hold together. */
        float sum(ServerLevel level) {
            float sum = 0;
            for (String label : holders.keySet())
                sum += holds(level, label);
            return sum;
        }

        String amounts(ServerLevel level) {
            StringBuilder text = new StringBuilder();
            holders.forEach((label, pos) -> text.append(String.format(Locale.ROOT, "%s %.3f ", label,
                level.getBlockEntity(pos) instanceof PressureHolder holder ? holder.amount() : Float.NaN)));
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
                rig.bottles = 0;
                rig.left = left(level, rig);
            }
            rig.notes.append(" | ").append(rig.amounts(level)).append(part == 0 ? "" : rig.changes.toString());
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
        return rig(name, Held.BOTTOM);
    }

    private Rig rig(String name, int strength) {
        int i = rigs.size();
        Rig rig = new Rig(name, BASE.offset(2 + i % COLUMNS * 16, 0, 4 + i / COLUMNS * 8), strength);
        rigs.add(rig);
        return rig;
    }

    private void pairs(ServerLevel level) {
        for (Kind from : Kind.values())
            for (Kind to : Kind.values()) {
                Rig direct = rig("direct " + from + ">" + to, from.strength());
                direct.holder(level, "from", from, direct.at, 10).pump(level, direct.at.east(), Direction.EAST, 64)
                    .holder(level, "to", to, direct.at.east(2), 0);
                pair(direct, from, to);
                Rig lined = rig("lines " + from + ">" + to, from.strength());
                lined.holder(level, "from", from, lined.at, 10).lines(level, lined.at.east(), lined.at.east(3))
                    .pump(level, lined.at.east(2), Direction.EAST, 64).holder(level, "to", to, lined.at.east(4), 0);
                pair(lined, from, to);
            }
    }

    /** Only a condenser takes nothing and only a chamber gives nothing; else the pump moves what a lung holds a minute, and loses none. A Destabilizer takes none from a condenser. */
    private void pair(Rig rig, Kind from, Kind to) {
        boolean moves = from != Kind.CHAMBER && to != Kind.CONDENSER && !(from == Kind.CONDENSER && to == Kind.DESTABILIZER);
        boolean still = from != Kind.CONDENSER && from != Kind.CHAMBER && from != Kind.DESTABILIZER;
        rig.checks.add(level -> {
            float to5 = rig.early.get("to"), from5 = rig.early.get("from");
            if (moves)
                check(to5 > 0.75F && to5 < 0.9F, rig.name + ", the pump fills the target: " + to5 + " in 5 seconds");
            else if (from == Kind.CONDENSER && to == Kind.DESTABILIZER)
                check(to5 == 0 && rig.holds(level, "to") == 0, rig.name + ", what a condenser made is too weak for it: " + rig.holds(level, "to"));
            else if (still || to != Kind.CONDENSER)
                check(from == Kind.CHAMBER ? to5 == 0 : from5 == rig.began.get("from"), rig.name + ", nothing moves: " + from5 + " to " + to5);
            if (from == Kind.CONDENSER && moves) {
                int strength = PressureHolder.at(level, rig.holders.get("to")).strength();
                check(strength == Liquid.WATER.strength, rig.name + ", what a condenser made stays at strength 1: " + strength);
            }
            if (still && to.ordinal() <= Kind.TALL_TANK.ordinal())
                check(Math.abs(rig.sum(level) - rig.began.get("from")) < 0.01F, rig.name + ", nothing is lost: " + rig.sum(level));
        });
    }

    private void chains(ServerLevel level) {
        for (Kind from : List.of(Kind.TALL_TANK, Kind.CONDENSER))
            for (Kind to : Kind.values())
                for (int rpm : new int[] {1, 4, 16, 256})
                    for (boolean engine : to == Kind.LUNG ? new boolean[] {false} : new boolean[] {false, true}) {
                        Rig rig = rig("chain " + from + ">" + to + (engine ? ">ENGINE" : "") + " at " + rpm, from.strength());
                        rig.holder(level, "from", from, rig.at, 10).lines(level, rig.at.east(), rig.at.east(3))
                            .pump(level, rig.at.east(2), Direction.EAST, rpm).holder(level, "to", to, rig.at.east(4), to == Kind.CONDENSER || from == Kind.CONDENSER && !engine ? 0 : 1);
                        if (engine)
                            rig.engine(level, rig.at.east(5), Direction.EAST);
                        else if (from == Kind.CONDENSER && to.ordinal() <= Kind.TALL_TANK.ordinal())
                            rig.checks.add(l -> {
                                float made = rig.sum(l) - rig.began.get("from") - rig.began.get("to"), cooked = CondenserBlockEntity.BOTTLE_MAKES * (rig.left + rig.bottles - left(l, rig));
                                check(Math.abs(made - cooked) < 0.1F, rig.name + ", a bottle makes as much however slowly it is drawn: "
                                    + cooked + " cooked, " + made + " made");
                            });
                    }
    }

    /** Bottles of water in the condenser at its start. */
    private static float left(ServerLevel level, Rig rig) {
        BlockPos from = rig.holders.get("from");
        return from != null && level.getBlockEntity(from) instanceof CondenserBlockEntity condenser
            ? condenser.tank().getFluid().getAmount() / (float) BottleFluidInventory.CAPACITY : 0;
    }

    private void engines(ServerLevel level) {
        for (Kind on : Kind.values())
            for (float tenths : new float[] {0.5F, 1, 10}) {
                Rig rig = rig("engine on " + on + " at " + tenths, on.strength());
                rig.holder(level, "on", on, rig.at, tenths).engine(level, rig.at.east(), Direction.EAST);
                level.setBlockAndUpdate(rig.at.east(2), block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            }
    }

    /** A source, a pump and a line to two targets two blocks apart. */
    private Rig fork(ServerLevel level, String name, Kind near, Kind far, float tenths, int rpm) {
        Rig rig = rig(name);
        return rig.holder(level, "from", Kind.TALL_TANK, rig.at, 10)
            .lines(level, rig.at.east(), rig.at.east(3), rig.at.east(3).south(), rig.at.east(3).south(2))
            .pump(level, rig.at.east(2), Direction.EAST, rpm).holder(level, "near", near, rig.at.east(4), tenths)
            .holder(level, "far", far, rig.at.east(4).south(2), tenths);
    }

    private void shared(ServerLevel level) {
        for (Kind kind : List.of(Kind.LUNG, Kind.TANK, Kind.CHAMBER, Kind.DESTABILIZER)) {
            Rig out = fork(level, "one TALL_TANK to two " + kind, kind, kind, 0, 64);
            out.checks.add(l -> check(out.early.get("near") > 0.35F && Math.abs(out.early.get("near") - out.early.get("far")) < 0.05F,
                out.name + ", they share: " + out.early));
            Rig in = rig("two " + kind + " to one TALL_TANK");
            in.holder(level, "near", kind, in.at, 10).holder(level, "far", kind, in.at.south(2), 10)
                .lines(level, in.at.east(), in.at.east().south(), in.at.east().south(2), in.at.east(3))
                .pump(level, in.at.east(2), Direction.EAST, 64).holder(level, "to", Kind.TALL_TANK, in.at.east(4), 0);
            if (kind != Kind.CHAMBER)
                in.checks.add(l -> check(in.early.get("to") > 0.75F && Math.abs(in.early.get("near") - in.early.get("far")) < 0.65F,
                    in.name + ", it draws from both: " + in.early));
        }
        Rig mixed = fork(level, "one TALL_TANK to TANK and DESTABILIZER", Kind.TANK, Kind.DESTABILIZER, 0, 64);
        mixed.checks.add(l -> check(Math.abs(mixed.early.get("near") - mixed.early.get("far")) < 0.05F, mixed.name + ", the Destabilizer gets its part: " + mixed.early));
        fork(level, "one TALL_TANK to two DESTABILIZER at 32", Kind.DESTABILIZER, Kind.DESTABILIZER, 10, 32);
        for (int second : new int[] {64, 32, 0}) {
            Rig row = rig("two pumps in a row, the second at " + second);
            row.holder(level, "from", Kind.TANK, row.at, 10).lines(level, row.at.east(), row.at.east(3), row.at.east(4), row.at.east(6))
                .pump(level, row.at.east(2), Direction.EAST, 64).pump(level, row.at.east(5), Direction.EAST, second)
                .holder(level, "to", Kind.TANK, row.at.east(7), 0);
            row(row, second);
        }
        Rig touching = rig("two pumps touching, the second at 32");
        touching.holder(level, "from", Kind.TANK, touching.at, 10).pump(level, touching.at.east(), Direction.EAST, 64)
            .pump(level, touching.at.east(2), Direction.EAST, 32, Direction.SOUTH).holder(level, "to", Kind.TANK, touching.at.east(3), 0);
        row(touching, 32);
        Rig between = rig("two pumps in a row, a TANK between");
        between.holder(level, "from", Kind.TANK, between.at, 10).pump(level, between.at.east(2), Direction.EAST, 64).lines(level, between.at.east())
            .holder(level, "middle", Kind.TANK, between.at.east(3), 0).lines(level, between.at.east(4)).pump(level, between.at.east(5), Direction.EAST, 64)
            .holder(level, "to", Kind.TANK, between.at.east(6), 0);
        row(between, 64);
        for (int rpm : new int[] {64, -64})
            for (Direction facing : new Direction[] {Direction.EAST, Direction.WEST}) {
                Rig way = rig("pump facing " + facing + " turning " + rpm);
                way.holder(level, "west", Kind.TANK, way.at, 5).pump(level, way.at.east(), facing, rpm).holder(level, "zeast", Kind.TANK, way.at.east(2), 5);
                way.checks.add(l -> {
                    float gained = way.early.get(facing == Direction.EAST ? "zeast" : "west") - 40;
                    check(gained > 0.75F, way.name + ", it pumps to its front whichever way it turns, as Create's does: " + gained);
                });
            }
        big(level);
    }

    /**
     * Four condensers side by side, a pump at each, the pumps' cogs meshed so that every second one turns the other way, and
     * one line from all of them to a tank: a build of the user's, where every second condenser kept its vacuum.
     */
    private void meshed(ServerLevel level) {
        for (int rpm : new int[] {128, -128}) {
            Rig rig = rig("four condensers with meshed pumps at " + rpm, Liquid.WATER.strength);
            List<String> condensers = new ArrayList<>();
            for (int x = 0; x < 4; x++) {
                condensers.add("condenser " + (x + 1));
                rig.holder(level, condensers.get(x), Kind.CONDENSER, rig.at.east(x), 0.25F);
                BlockPos pump = rig.at.offset(x, 0, 1);
                level.setBlockAndUpdate(pump, PressureBlocks.VACUUM_PUMP.defaultBlockState().setValue(VacuumPumpBlock.FACING, Direction.SOUTH));
                rig.watched.add(pump);
                rig.lines(level, pump.south());
            }
            rig.lines(level, rig.at.offset(2, 0, 3), rig.at.offset(2, 0, 4)).holder(level, "to", Kind.TALL_TANK, rig.at.offset(2, 0, 5), 0);
            level.setBlockAndUpdate(rig.at.offset(2, 2, 5), PressureBlocks.VACUUM_TANK.defaultBlockState());
            BlockPos cog = rig.at.offset(4, 0, 1), motor = cog.south();
            level.setBlockAndUpdate(cog, block("create:cogwheel").defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            level.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
            ((CreativeMotorBlockEntity) level.getBlockEntity(motor)).generatedSpeed.setValue(0);
            rig.starts.add(l -> ((CreativeMotorBlockEntity) l.getBlockEntity(motor)).generatedSpeed.setValue(rpm));
            rig.checks.add(l -> {
                List<Float> early = condensers.stream().map(rig.early::get).toList(), late = condensers.stream().map(label -> rig.holds(l, label)).toList();
                check(early.stream().allMatch(left -> left < 0.5F) && late.stream().allMatch(left -> left < 0.01F), rig.name
                    + ", all four are pumped out: " + early + " after 5 seconds, then " + late + ", the tank has " + rig.holds(l, "to"));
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
                        level.setBlockAndUpdate(corner.offset(x, y, z), PressureBlocks.VACUUM_TANK.defaultBlockState());
            Rig rig = new Rig(in ? "LUNG to the biggest tank at 4" : "the biggest tank to a LUNG at 4", corner);
            rigs.add(rig);
            rig.holder(level, "lung", Kind.LUNG, in ? corner.west(2) : corner.east(4), in ? 10 : 0)
                .pump(level, in ? corner.west() : corner.east(3), Direction.EAST, 4);
            rig.starts.add(l -> force(l, corner, Held.BOTTOM, 9));
            rig.checks.add(l -> {
                float tank = PressureHolder.at(l, corner).amount() - 9 * 32 * 9 * 8, lung = rig.holds(l, "lung") - (in ? 10 : 0);
                check(Math.abs(lung) > 1 && Math.abs(tank + lung) < 0.03F, rig.name + ", none is lost or made: the tank " + tank + ", the lung " + lung);
            });
        }
    }

    /** Set down by hand on each side of a machine, looking every way. Of a lung, which stands with its output up, and a condenser they join only one. */
    private void placed(ServerLevel level, ServerPlayer player) {
        // Arrange
        BlockPos at = BASE.offset(20, 40, 20);
        for (Kind kind : List.of(Kind.LUNG, Kind.TANK, Kind.CONDENSER, Kind.CHAMBER, Kind.DESTABILIZER)) {
            kind.place(level, at);
            level.setBlockAndUpdate(at.below(), Blocks.AIR.defaultBlockState());
            List<String> pumps = new ArrayList<>(), engines = new ArrayList<>();

            // Act
            for (Direction side : Stream.of(Direction.values()).filter(side -> PressureHolder.at(level, at, side) != null).toList())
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
                            if (engine != side)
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
        force(level, at, 1, 10);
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

    /** A line is broken while a pump moves vacuum through it, and mended. */
    private void cut(ServerLevel level) {
        // Arrange
        BlockPos at = BASE.offset(60, 40, 20);
        Rig rig = new Rig("cut", at);
        rig.holder(level, "from", Kind.TANK, at, 10).lines(level, at.east(), at.east(3), at.east(4), at.east(5))
            .pump(level, at.east(2), Direction.EAST, 64).holder(level, "to", Kind.TANK, at.east(6), 0);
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

    /** A tank with vacuum from a condenser and one from the bottom of the void on one line, through one pump and through two in a row. */
    private void mixed(ServerLevel level) {
        List<Held.Stored> starts = List.of(new Held.Stored(Held.BOTTOM, 0), new Held.Stored(Held.BOTTOM, 5), new Held.Stored(Liquid.WATER.strength, 5));
        for (boolean two : new boolean[] {false, true})
            for (int i = 0; i < starts.size(); i++) {
                // Arrange
                Held.Stored start = starts.get(i);
                BlockPos at = BASE.offset(80 + (two ? 16 : 0), 40, 20 + i * 8), pump = at.offset(3, 0, 1);
                Rig rig = new Rig("mixed", at);
                rig.holder(level, "weak", Kind.TANK, at, 0).holder(level, "strong", Kind.TANK, at.south(2), 0)
                    .lines(level, at.east(), at.east().south(), at.east().south(2), pump.west())
                    .pump(level, pump, Direction.EAST, 256).holder(level, "to", Kind.LUNG, pump.east(two ? 4 : 1), 0);
                if (two)
                    rig.lines(level, pump.east(), pump.east(2)).pump(level, pump.east(3), Direction.EAST, 256);
                run(level, 5);
                rig.starts.forEach(begin -> begin.accept(level));
                PressureHolder weak = PressureHolder.at(level, at), strong = PressureHolder.at(level, at.south(2)), to = PressureHolder.at(level, rig.holders.get("to"));
                weak.fill(Liquid.WATER.strength, 8, false);
                strong.fill(Held.BOTTOM, 32, false);
                to.fill(start.strength(), (float) start.amount(), false);

                // Act
                run(level, 600);

                // Assert
                String name = (two ? "two pumps" : "a pump") + " to a lung with " + start.amount() + " of strength " + start.strength() + ": ";
                float moved = 10 - (float) start.amount(), still = start.strength() == Held.BOTTOM ? 8 - weak.amount() : 32 - strong.amount();
                float used = start.strength() == Held.BOTTOM ? 32 - strong.amount() : 8 - weak.amount();
                check(to.strength() == start.strength() && Math.abs(to.amount() - 10) < 0.01F, name + "it fills up with that strength: " + to.amount() + " of " + to.strength());
                check(Math.abs(used - moved) < 0.1F && still < 0.1F, name + "and the other stays where it is, but for what waits in a pump: " + used + ", " + still);
            }

        // Arrange
        BlockPos at = BASE.offset(80, 40, 50);
        Rig rig = new Rig("from -320", at);
        rig.holder(level, "from", Kind.TANK, at, 0).pump(level, at.east(), Direction.EAST, 256).holder(level, "to", Kind.DESTABILIZER, at.east(2), 0);
        run(level, 5);
        rig.starts.forEach(start -> start.accept(level));
        PressureHolder.at(level, at).fill(6, 40, false);

        // Act
        run(level, 600);

        // Assert
        check(rig.holds(level, "to") == 0 && rig.holds(level, "from") == 40, "vacuum from y -320 is too weak for a Destabilizer and stays in its tank: "
            + rig.holds(level, "to") + ", " + rig.holds(level, "from"));
    }

    /** What remembers how strong its source was, through mining, saving and splitting. */
    private void kept(ServerLevel level) {
        // Arrange
        BlockPos at = BASE.offset(100, 40, 50);
        Kind.TALL_TANK.place(level, at);
        run(level, 5);
        PressureHolder.at(level, at).fill(3, 80, false);
        BlockEntity top = level.getBlockEntity(at.above());

        // Act
        ItemStack mined = Block.getDrops(top.getBlockState(), level, at.above(), top).getFirst();
        level.destroyBlock(at.above(), false);
        run(level, 2);
        BlockPos there = at.east(3);
        Kind.TANK.place(level, there);
        level.getBlockEntity(there).applyComponentsFromItemStack(mined);
        CompoundTag saved = level.getBlockEntity(at).saveWithFullMetadata(level.registryAccess());
        PressureHolder loaded = (PressureHolder) BlockEntity.loadStatic(at, level.getBlockState(at), saved, level.registryAccess());

        // Assert
        Map<String, PressureHolder> all = new TreeMap<>(Map.of("the block left", PressureHolder.at(level, at), "the mined one", PressureHolder.at(level, there), "a saved one", loaded));
        all.forEach((name, holder) -> check(holder.strength() == 3 && Math.abs(holder.amount() - 40) < 0.001F,
            name + " keeps half of it, at strength 3: " + holder.amount() + " of strength " + holder.strength()));
    }

    /** A line of 60 out into chunks nobody loads. */
    private void unloaded(ServerLevel level) {
        // Arrange
        BlockPos pump = BASE.offset(15, 40, -200);
        for (int x = 0; x <= 4; x++)
            level.setChunkForced(x, pump.getZ() >> 4, true);
        Rig rig = new Rig("unloaded", pump);
        rig.holder(level, "from", Kind.TANK, pump.west(2), 10).lines(level, pump.west());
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

    /** Fills a holder to so many tenths with that strength, also where nothing can be put in or taken out. */
    private static void force(ServerLevel level, BlockPos pos, int strength, float tenths) {
        PressureHolder holder = PressureHolder.at(level, pos);
        float wanted = tenths / 10 * holder.capacity();
        holder.held().clear();
        if (holder instanceof CondenserBlockEntity || holder instanceof CrystallizationChamberBlockEntity)
            Vacuums.put(level, pos, strength, wanted);
        else
            holder.fill(strength, wanted, false);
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
