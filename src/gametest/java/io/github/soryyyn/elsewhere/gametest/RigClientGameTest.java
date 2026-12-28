package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.content.contraptions.glue.SuperGlueEntity;
import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.pulley.PulleyBlockEntity;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import com.zurrtum.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.zurrtum.create.content.kinetics.deployer.DeployerBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.filtering.ServerFilteringBehaviour;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.depths.CableItem;
import io.github.soryyyn.elsewhere.depths.pressure.AbyssalGlue;
import io.github.soryyyn.elsewhere.depths.pressure.FootValveBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.LineCable;
import io.github.soryyyn.elsewhere.depths.pressure.LineRun;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumLineBlockEntity;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** A vacuum line that hangs in the void: a Foot Valve at its end, a cable that holds it, and a gondola that builds all of it. */
public class RigClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos HAND = new BlockPos(500, 60, 0), FAR = new BlockPos(500, 60, 20), VALVE = new BlockPos(506, -500, 0);
    private static final BlockPos SHALLOW = new BlockPos(510, -100, 0), HOME = new BlockPos(506, 60, 6);
    private static final BlockPos BARE = new BlockPos(500, -40, 6), HELD = new BlockPos(504, -40, 6), SHORT = new BlockPos(508, -40, 6);
    private static final BlockPos PULLEY = new BlockPos(520, 14, 0), COLUMN = PULLEY.east(2);
    private static final BlockPos DEEP = new BlockPos(516, 10, 16);
    private static final int CAVES_IN = ElsewhereConfig.LINE_CREAK_TICKS + 60;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "gamemode spectator @a", "elsewhere weather clear 900"))
                server.runCommand(command);
            look(context, server, new Vec3(512, 20, 16));
            cables(context, server);
            reaches(server);
            pulls(context, server);
            cavesIn(context, server);
            builds(context, server);
            bottom(context, server);
            recipes(server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Rig test failed: " + failures);
    }

    private void cables(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos deep = HAND.atY(-200), over = HAND.atY(-120);
        server.runOnServer(s -> end(s).setBlockAndUpdate(player(s).blockPosition().below(), Blocks.BARRIER.defaultBlockState()));
        server.runCommand("gamemode survival @a");
        server.runOnServer(s -> {
            string(end(s), HAND, 40);
            string(end(s), deep, 3);
            string(end(s), over, 20);
        });

        // Act
        int one = use(server, HAND, DepthsItems.LITTORITE_CABLE);
        List<LineCable> first = cables(server, HAND, 40);
        int more = use(server, HAND, DepthsItems.LITTORITE_CABLE) + use(server, HAND, DepthsItems.LITTORITE_CABLE), full = use(server, HAND, DepthsItems.UMBRITE_CABLE);
        int short200 = use(server, deep, DepthsItems.LITTORITE_CABLE), long200 = use(server, deep.below(2), DepthsItems.PELAGITE_CABLE);
        int ends = use(server, over, DepthsItems.LITTORITE_CABLE) + use(server, over, DepthsItems.LITTORITE_CABLE), on = use(server, over, DepthsItems.PELAGITE_CABLE);

        // Assert
        check(one == 1 && first.equals(wound(40, 0, 16)), "a cable is used up and winds round 16 pieces: " + first + ", " + one + " of 2 left");
        check(more == 2 && cables(server, HAND, 40).equals(wound(40, 0, 40)), "used on the same piece, the next ones go on where it ends: " + cables(server, HAND, 40));
        check(full == 2, "a line that has cables all along takes no more: " + full + " of 2 left");
        check(short200 == 2 && long200 == 1, "at y -200 a Littorite Cable doesn't go on, a Pelagite one does");
        check(cables(server, deep, 3).equals(List.of(LineCable.NONE, LineCable.NONE, LineCable.PELAGITE)), "a cable never runs up: " + cables(server, deep, 3));
        check(ends == 3 && on == 1 && cables(server, over, 20).equals(IntStream.range(0, 20).mapToObj(down -> down <= 8 ? LineCable.LITTORITE : LineCable.PELAGITE).toList()),
            "a Littorite Cable ends at y -128, and a Pelagite one goes on from there: " + cables(server, over, 20));

        // Act
        server.runOnServer(s -> string(end(s), HAND.below(40), 10));
        context.waitTicks(30);

        // Assert
        check(cables(server, HAND, 50).equals(wound(50, 0, 48)), "what is left of a cable goes on along what is added: " + cables(server, HAND, 50));

        // Act
        server.runOnServer(s -> end(s).destroyBlock(HAND.below(4), true));
        context.waitTicks(50);
        List<LineCable> cut = cables(server, HAND, 50);
        server.runOnServer(s -> string(end(s), HAND.below(4), 1));
        context.waitTicks(30);

        // Assert
        check(cut.subList(0, 4).equals(wound(4, 0, 4)) && cut.subList(5, 50).equals(wound(45, 11, 43)) && lying(server, HAND, DepthsItems.LITTORITE_CABLE) == 0,
            "a line that is cut loses it below the cut, down to where the next one is tied: " + cut);
        check(cables(server, HAND, 50).equals(wound(50, 0, 48)), "and gets it back once it is whole: " + cables(server, HAND, 50));

        // Act
        server.runOnServer(s -> end(s).destroyBlock(HAND.below(16), true));
        context.waitTicks(5);

        // Assert
        check(lying(server, HAND.below(16), DepthsItems.LITTORITE_CABLE) == 1 && cables(server, HAND.below(17), 33).equals(wound(33, 15, 31)),
            "mined where one is tied, that one drops and the others stay: " + cables(server, HAND, 50));

        // Act
        InteractionResult wrenched = server.computeOnServer(s -> wrench(player(s), HAND.below(10)));
        InteractionResult bare = server.computeOnServer(s -> wrench(player(s), HAND.below(10)));

        // Assert
        check(wrenched == InteractionResult.SUCCESS && cables(server, HAND, 16).equals(wound(16, 0, 0)) && has(server, DepthsItems.LITTORITE_CABLE) == 1,
            "a wrench on any piece takes off the cable round it, and gives it back: " + has(server, DepthsItems.LITTORITE_CABLE));
        check(cables(server, HAND.below(32), 16).equals(wound(16, 0, 16)), "and only that one: " + cables(server, HAND.below(32), 16));
        check(bare == InteractionResult.PASS && missing(server, HAND, 16).isEmpty(), "a piece without one is left alone");
        server.runCommand("clear @a");
        server.runCommand("gamemode spectator @a");
    }

    private void reaches(TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            for (int i = 0; i < 100; i++)
                end(s).setBlock(FAR.east(i), PressureBlocks.VACUUM_LINE.defaultBlockState().setValue(PipeBlock.EAST, true).setValue(PipeBlock.WEST, true), Block.UPDATE_CLIENTS);
            end(s).setBlockAndUpdate(FAR.west(), PressureBlocks.VACUUM_TANK.defaultBlockState());
            end(s).setBlockAndUpdate(FAR.east(100), PressureBlocks.VACUUM_TANK.defaultBlockState());
        });

        // Act
        int plain = server.computeOnServer(s -> LineRun.of(end(s), FAR).holders().size());
        for (int i = 0; i < 3; i++)
            use(server, FAR.east(30), DepthsItems.LITTORITE_CABLE);
        LineRun wound = server.computeOnServer(s -> LineRun.of(end(s), FAR));
        long pieces = server.computeOnServer(s -> IntStream.range(0, 100).filter(i -> end(s).getBlockState(FAR.east(i)).getValue(VacuumLineBlock.CABLE) != LineCable.NONE).count());

        // Assert
        check(plain == 1, "a plain line of 100 doesn't carry vacuum to its other end: " + plain + " holder");
        check(pieces == 48, "along a line that lies flat 3 cables wind round 48 pieces too: " + pieces);
        check(wound.holders().size() == 2 && wound.pipes().size() == 100, "with those, it carries it: " + wound.holders().size() + " holders, "
            + wound.pipes().size() + " pieces");
    }

    private void pulls(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            for (BlockPos valve : List.of(VALVE, SHALLOW, HOME))
                end(s).setBlockAndUpdate(valve, PressureBlocks.FOOT_VALVE.defaultBlockState());
        });
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> {
            for (BlockPos valve : List.of(VALVE, SHALLOW))
                valve(end(s), valve).held().clear();
        });
        context.waitTicks(120);
        float deep = server.computeOnServer(s -> valve(end(s), VALVE).amount()), shallow = server.computeOnServer(s -> valve(end(s), SHALLOW).amount());
        float early = turned(context);
        context.waitTicks(700);
        float late = turned(context);
        context.waitTicks(20);

        // Assert
        float pull = 1 + 9 * 500 / 512F, high = 1 + 9 * 100 / 512F;
        check(Math.abs(deep * 10 - pull * pull / 5) < 1.5F, "at the bottom it gives about 20 a minute, two lungs: " + deep * 10);
        check(Math.abs(shallow * 10 - high * high / 5) < 0.4F, "at y -100 only " + high * high / 5 + ": " + shallow * 10);
        List<Integer> strengths = server.computeOnServer(s -> List.of(valve(end(s), VALVE).strength(), valve(end(s), SHALLOW).strength()));
        check(strengths.equals(List.of(10, 2)), "its vacuum is as strong as the void there, " + pull + " and " + high + " in whole numbers: " + strengths);
        check(early > 360 && Math.abs(turned(context) - late) < 0.5F, "the cube in it turns while it pulls, and stands still when it is full: " + early + ", " + late);
        check(server.computeOnServer(s -> valve(end(s), HOME).amount()) == 0, "above the void it holds nothing");
        check(server.computeOnServer(s -> !valve(end(s), VALVE).takes()), "nothing can be pumped into it");
    }

    private void cavesIn(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        look(context, server, new Vec3(504, -48, 22));
        server.runOnServer(s -> {
            string(end(s), BARE, 25);
            string(end(s), HELD, 40);
            string(end(s), SHORT, 16);
        });
        for (int i = 0; i < 3; i++)
            use(server, HELD, DepthsItems.LITTORITE_CABLE);

        // Act
        context.waitTicks(ElsewhereConfig.LINE_CREAK_TICKS / 2);

        // Assert
        List<Integer> strained = context.computeOnClient(mc -> IntStream.range(0, 25)
            .filter(down -> mc.level.getBlockEntity(BARE.below(down)) instanceof VacuumLineBlockEntity line && line.strain() > 0).boxed().toList());
        check(strained.equals(List.of(12)), "the client knows which piece is strained, the middle one: " + strained);
        float shakes = context.<Float, RuntimeException>computeOnClient(mc -> mc.level.getBlockEntity(BARE.below(12)) instanceof VacuumLineBlockEntity line ? line.shakes(1) : 0F);
        check(shakes > 0.35F && shakes < 0.7F, "which shakes harder and harder there: " + shakes);
        context.takeScreenshot(TestScreenshotOptions.of("rig_shakes").withSize(1280, 720).disableCounterPrefix());

        // Act
        context.waitTicks(CAVES_IN);

        // Assert
        check(missing(server, BARE, 25).equals(List.of(12)), "in the void a line without a cable loses the piece in its middle: " + missing(server, BARE, 25));
        check(missing(server, HELD, 40).isEmpty(), "one with cables along it holds: " + missing(server, HELD, 40));
        check(missing(server, SHORT, 16).isEmpty(), "a short one needs none: " + missing(server, SHORT, 16));

        // Act
        server.runOnServer(s -> {
            wrench(player(s), HELD.below(20));
            wrench(player(s), HELD.below(36));
        });
        context.waitTicks(CAVES_IN);

        // Assert
        check(missing(server, HELD, 40).equals(List.of(27)), "without its two lower cables, that one caves in between the first and its end: " + missing(server, HELD, 40));
        check(missing(server, BARE, 25).equals(List.of(12)), "what is left of a line stays: " + missing(server, BARE, 25));
    }

    /** A Rope Pulley lets it down: a Deployer lays the line, another one ties cables to it, and the Foot Valve hangs under it. */
    private void builds(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        look(context, server, Vec3.atCenterOf(PULLEY).add(1, -2, 12));
        server.runOnServer(s -> gondola(end(s), PULLEY));
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> ((CreativeMotorBlockEntity) end(s).getBlockEntity(PULLEY.west())).generatedSpeed.setValue(64));
        int waited = 0;
        double swung = 0;
        while (waited++ < 2400 && !server.computeOnServer(s -> PULLEY.getY() - ((PulleyBlockEntity) end(s).getBlockEntity(PULLEY)).offset <= -127)) {
            context.waitTicks(1);
            swung = Math.max(swung, server.computeOnServer(s -> {
                AbstractContraptionEntity hangs = ((PulleyBlockEntity) end(s).getBlockEntity(PULLEY)).movedContraption;
                return hangs == null ? 0 : Math.hypot(hangs.getX() - PULLEY.getX(), hangs.getZ() - PULLEY.getZ());
            }));
        }
        context.waitTicks(40);

        // Assert
        BlockPos valve = server.computeOnServer(s -> {
            for (int y = PULLEY.getY(); y > -160; y--)
                if (end(s).getBlockState(COLUMN.atY(y)).is(PressureBlocks.FOOT_VALVE))
                    return COLUMN.atY(y);
            return null;
        });
        LOGGER.info("RIG down after {} ticks, valve at {}, offset {}", waited, valve, server.computeOnServer(s -> ((PulleyBlockEntity) end(s).getBlockEntity(PULLEY)).offset));
        check(valve != null && valve.getY() < -120, "the gondola sets the Foot Valve down at the bottom of its rope: " + valve);
        if (valve == null)
            return;
        check(swung < 0.01, "it hangs straight all the way: " + swung);
        BlockPos top = COLUMN.above(2);
        int length = top.getY() - valve.getY();
        check(missing(server, top, length).isEmpty(), "a Deployer on it lays the line on the way, " + length + " pieces, missing: " + missing(server, top, length));
        int held = top.getY() - LineCable.LITTORITE.floor + 1;
        int left = server.computeOnServer(RigClientGameTest::cablesLeft);
        check(cables(server, top, held).equals(wound(held, 0, held)), "and another one ties cables to it, as deep as they reach: " + cables(server, top, length));
        check(left == 16 - (held + 15) / 16 + 1, "one for every 16 pieces, the first tied by hand: " + left + " of 16 left for " + held + " pieces");

        // Act
        pump(server, top);
        context.waitTicks(CAVES_IN + 200);

        // Assert
        float brought = server.computeOnServer(s -> ((PressureHolder) end(s).getBlockEntity(top.above(2))).amount());
        check(missing(server, top, length).isEmpty(), "it holds: missing " + missing(server, top, length));
        check(brought > 0.6F, "and a pump at home takes what the valve pulls: " + brought + " in " + (CAVES_IN + 200) + " ticks");
    }

    /** A string from home to the bottom, with Umbrite Cables along it. */
    private void bottom(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos valve = DEEP.atY(-510);
        int length = DEEP.getY() - valve.getY();
        server.runOnServer(s -> {
            string(end(s), DEEP, length);
            end(s).setBlockAndUpdate(valve, PressureBlocks.FOOT_VALVE.defaultBlockState());
        });

        int left = server.computeOnServer(s -> {
            ItemStack held = new ItemStack(DepthsItems.UMBRITE_CABLE, 64);
            for (int i = 0; i < 64; i++)
                use(player(s), DEEP, held);
            return held.getCount();
        });

        // Act
        pump(server, DEEP);
        context.waitTicks(CAVES_IN + 200);

        // Assert
        PressureHolder home = server.computeOnServer(s -> (PressureHolder) end(s).getBlockEntity(DEEP.above(2)));
        LOGGER.info("RIG {} pieces brought {} of strength {}", length, home.amount(), home.strength());
        check(left == 64 - (length + 15) / 16, "all of it can be wound from the top, a cable for every 16 of " + length + " pieces: " + left + " of 64 left");
        check(missing(server, DEEP, length).isEmpty(), "a string to the bottom holds: " + missing(server, DEEP, length));
        check(home.amount() > 9 && home.strength() == Held.BOTTOM, "and brings what its valve pulls up to a pump at home: " + home.amount() + " of strength " + home.strength() + " in " + (CAVES_IN + 200) + " ticks");
    }

    private void recipes(TestServerContext server) {
        check(server.computeOnServer(s -> s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
            Identifier.parse("create_elsewhere:mechanical_crafting/foot_valve"))).isPresent()), "Mechanical Crafters make a Foot Valve");
    }

    /** A pump on that line at 256 RPM, with a tank over it. */
    private static void pump(TestServerContext server, BlockPos top) {
        server.runOnServer(s -> pump(end(s), top).generatedSpeed.setValue(256));
    }

    /** The same, standing still, and the motor that turns it. */
    static CreativeMotorBlockEntity pump(ServerLevel end, BlockPos top) {
        BlockPos pump = top.above(), motor = pump.west().below();
        end.setBlockAndUpdate(pump, block("create_elsewhere:vacuum_pump").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        end.setBlockAndUpdate(pump.above(), PressureBlocks.VACUUM_TANK.defaultBlockState());
        end.setBlockAndUpdate(pump.west(), block("create:cogwheel").defaultBlockState());
        end.setBlockAndUpdate(motor, block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        return (CreativeMotorBlockEntity) end.getBlockEntity(motor);
    }

    /** A Rope Pulley with a motor that stands still, and under it a gondola that builds a rig 2 blocks to the east. */
    static void gondola(ServerLevel end, BlockPos pulley) {
        BlockPos chest = pulley.below(), foot = pulley.below(5), column = pulley.east(2);
        end.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        deployer(end, pulley.below(2), DepthsItems.LITTORITE_CABLE);
        deployer(end, pulley.below(3), PressureBlocks.VACUUM_LINE.asItem());
        for (BlockPos frame : List.of(pulley.below(4), foot, foot.east(), foot.east(2)))
            end.setBlockAndUpdate(frame, Blocks.SPRUCE_PLANKS.defaultBlockState());
        end.setBlockAndUpdate(column.below(4), PressureBlocks.FOOT_VALVE.defaultBlockState());
        string(end, column.above(2), 6);
        use(player(end.getServer()), column.above(2), new ItemStack(DepthsItems.LITTORITE_CABLE));
        ChestBlockEntity stock = (ChestBlockEntity) end.getBlockEntity(chest);
        for (int slot = 0; slot < 4; slot++)
            stock.setItem(slot, new ItemStack(PressureBlocks.VACUUM_LINE, 64));
        stock.setItem(4, new ItemStack(DepthsItems.LITTORITE_CABLE, 16));
        for (AABB glue : List.of(new AABB(chest).minmax(new AABB(foot)), new AABB(foot).minmax(new AABB(column.below(4))).setMaxY(foot.getY() + 1),
            new AABB(column.below(5)).minmax(new AABB(column.below(4))))) {
            SuperGlueEntity abyssal = new SuperGlueEntity(end, glue);
            AbyssalGlue.mark(abyssal);
            end.addFreshEntity(abyssal);
        }
        end.setBlockAndUpdate(pulley, block("create:rope_pulley").defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        ((CableItem.Holder) end.getBlockEntity(pulley)).create_elsewhere$cable(new ItemStack(DepthsItems.LITTORITE_CABLE));
        end.setBlockAndUpdate(pulley.west(), block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
    }

    private static ServerLevel end(net.minecraft.server.MinecraftServer server) {
        return server.getLevel(Level.END);
    }

    /** Goes there, and waits until everything around it moves. */
    private static void look(ClientGameTestContext context, TestServerContext server, Vec3 from) {
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(end(s), from.x, from.y, from.z, Set.of(), 180, 5, true));
        BlockPos middle = BlockPos.containing(from);
        for (int i = 0; i < 600 && !server.computeOnServer(s -> Stream.of(middle.east(48), middle.west(48), middle.north(48), middle.south(48))
            .allMatch(end(s)::isPositionEntityTicking)); i++)
            context.waitTicks(1);
        context.waitTicks(20);
    }

    /** So many pieces of line that hang from there. */
    static void string(ServerLevel end, BlockPos top, int pieces) {
        for (int down = 0; down < pieces; down++)
            end.setBlock(top.below(down), PressureBlocks.VACUUM_LINE.defaultBlockState().setValue(PipeBlock.UP, true).setValue(PipeBlock.DOWN, true), Block.UPDATE_CLIENTS);
    }

    private static void deployer(ServerLevel end, BlockPos at, Item uses) {
        end.setBlockAndUpdate(at, block("create:deployer").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST)
            .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
        ((SmartBlockEntity) end.getBlockEntity(at)).getBehaviour(ServerFilteringBehaviour.TYPE).setFilter(new ItemStack(uses));
    }

    /** The cables in the chest of the gondola that was set down, and in the hand of the Deployer under it. */
    private static int cablesLeft(net.minecraft.server.MinecraftServer server) {
        BlockPos chest = PULLEY.below(Math.round(((PulleyBlockEntity) end(server).getBlockEntity(PULLEY)).offset) + 1);
        ItemStack held = ((DeployerBlockEntity) end(server).getBlockEntity(chest.below())).heldItem;
        return ((ChestBlockEntity) end(server).getBlockEntity(chest)).countItem(DepthsItems.LITTORITE_CABLE)
            + (held.is(DepthsItems.LITTORITE_CABLE) ? held.getCount() : 0);
    }

    private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    /** What is left of two of them after using one on that line. */
    private static int use(TestServerContext server, BlockPos line, Item item) {
        return server.computeOnServer(s -> use(player(s), line, new ItemStack(item, 2)));
    }

    /** What is left in the hand. */
    static int use(ServerPlayer player, BlockPos line, ItemStack held) {
        ServerLevel end = player.level().getServer().getLevel(Level.END);
        end.getBlockState(line).useItemOn(held, end, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(line), Direction.NORTH, line, false));
        return held.getCount();
    }

    private static InteractionResult wrench(ServerPlayer player, BlockPos line) {
        ServerLevel end = player.level().getServer().getLevel(Level.END);
        BlockState state = end.getBlockState(line);
        return ((IWrenchable) state.getBlock()).onWrenched(state, new UseOnContext(end, player, InteractionHand.MAIN_HAND, new ItemStack(AllItems.WRENCH),
            new BlockHitResult(Vec3.atCenterOf(line), Direction.NORTH, line, false)));
    }

    /** How far below its top a string has no piece. */
    private static List<Integer> missing(TestServerContext server, BlockPos top, int pieces) {
        return server.computeOnServer(s -> IntStream.range(0, pieces).filter(down -> !end(s).getBlockState(top.below(down)).is(PressureBlocks.VACUUM_LINE)).boxed().toList());
    }

    /** The cable round each piece of a string. */
    private static List<LineCable> cables(TestServerContext server, BlockPos top, int pieces) {
        return server.computeOnServer(s -> IntStream.range(0, pieces).mapToObj(down -> end(s).getBlockState(top.below(down)))
            .map(state -> state.is(PressureBlocks.VACUUM_LINE) ? state.getValue(VacuumLineBlock.CABLE) : LineCable.NONE).toList());
    }

    /** So many pieces, with Littorite Cables from the one on and before the other. */
    private static List<LineCable> wound(int pieces, int from, int to) {
        return IntStream.range(0, pieces).mapToObj(down -> down >= from && down < to ? LineCable.LITTORITE : LineCable.NONE).toList();
    }

    private static int has(TestServerContext server, Item item) {
        return server.computeOnServer(s -> player(s).getInventory().countItem(item));
    }

    private static int lying(TestServerContext server, BlockPos near, Item item) {
        return server.computeOnServer(s -> end(s).getEntitiesOfClass(ItemEntity.class, new AABB(near).inflate(4, 30, 4), lies -> lies.getItem().is(item)).size());
    }

    /** How far the cube in the deep valve has turned, as the client shows it. */
    private static float turned(ClientGameTestContext context) {
        return context.<Float, RuntimeException>computeOnClient(mc -> mc.level.getBlockEntity(VALVE) instanceof FootValveBlockEntity valve ? valve.turn(1) : -1F);
    }

    private static FootValveBlockEntity valve(ServerLevel level, BlockPos at) {
        return (FootValveBlockEntity) level.getBlockEntity(at);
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
