package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.client.pressure.VoidTapGoggles;
import io.github.soryyyn.elsewhere.pressure.Held;
import io.github.soryyyn.elsewhere.pressure.LineRun;
import io.github.soryyyn.elsewhere.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.pressure.VoidTapBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/** A Void Tap over the edge of the End: when it draws and when not, and that a line carries what it draws up to a pump. */
public class VoidTapClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final BlockPos FAR = new BlockPos(500, 60, 20), BESIDE = new BlockPos(506, 40, 6), OVER = new BlockPos(512, 40, 6);
    private static final BlockPos LOWER = new BlockPos(510, 20, 0), LOWEST = new BlockPos(506, 1, 0), HANGS = new BlockPos(516, 62, 16);
    private static final int PIPES = 64;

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
            reaches(server);
            draws(context, server);
            pumps(context, server);
            recipes(server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Void Tap test failed: " + failures);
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
        LineRun longer = server.computeOnServer(s -> LineRun.of(end(s), FAR));
        LineRun whole = server.computeOnServer(s -> {
            end(s).setBlockAndUpdate(FAR.east(PIPES), PressureBlocks.VACUUM_TANK.defaultBlockState());
            return LineRun.of(end(s), FAR);
        });

        // Assert
        check(longer.holders().size() == 1 && longer.pipes().size() == PIPES, "a line of 100 doesn't carry vacuum to its other end: " + longer.holders().size() + " holder, "
            + longer.pipes().size() + " pieces");
        check(whole.holders().size() == 2 && whole.pipes().size() == PIPES, "one of 64 does: " + whole.holders().size() + " holders, " + whole.pipes().size() + " pieces");
    }

    private void draws(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        List<BlockPos> hanging = List.of(BESIDE, LOWER, LOWEST);
        BlockPos stone = OVER.atY(2);
        server.runOnServer(s -> {
            for (BlockPos tap : List.of(BESIDE, LOWER, LOWEST, OVER)) {
                empty(end(s), tap);
                end(s).setBlockAndUpdate(tap, PressureBlocks.VOID_TAP.defaultBlockState());
            }
            end(s).setBlockAndUpdate(stone, Blocks.END_STONE.defaultBlockState());
            s.overworld().setBlockAndUpdate(OVER, PressureBlocks.VOID_TAP.defaultBlockState());
        });
        context.waitTicks(20);

        // Act
        server.runOnServer(s -> hanging.forEach(tap -> tap(end(s), tap).held().clear()));
        context.waitTicks(120);
        List<Float> drawn = server.computeOnServer(s -> hanging.stream().map(tap -> tap(end(s), tap).amount() * 10).toList());
        List<Integer> strengths = server.computeOnServer(s -> hanging.stream().map(tap -> tap(end(s), tap).strength()).toList());
        float drawing = open(context, BESIDE), blocked = open(context, OVER);
        List<String> tells = goggles(context, BESIDE), blockedTells = goggles(context, OVER);

        // Assert
        check(strengths.equals(List.of(10, 10, 10)), "its vacuum has strength 10 at any height: " + strengths);
        check(drawn.stream().allMatch(minute -> Math.abs(minute - 20) < 1.5F), "it draws 20 a minute, as much as ten engines use, at any height: " + drawn);
        check(drawing > 0.95F && blocked == 0, "its flap hangs open while it draws, and is shut over a block: " + drawing + ", " + blocked);
        check(server.computeOnServer(s -> tap(end(s), OVER).amount()) == 0, "with a block under it, 38 below, it holds nothing");
        check(server.computeOnServer(s -> tap(s.overworld(), OVER).amount()) == 0, "nor outside the End");
        check(tells.size() == 2 && tells.getFirst().equals("Vacuum: 10") && tells.getLast().matches("(1[6-9]|2[0-2])% left"), "goggles say how strong it is and how much it has: " + tells);
        check(blockedTells.equals(List.of("Needs nothing but void below it")), "and why it draws nothing: " + blockedTells);
        check(server.computeOnServer(s -> !tap(end(s), BESIDE).takes()), "nothing can be pumped into it");
        check(server.computeOnServer(s -> Stream.of(Direction.values()).filter(tap(end(s), BESIDE)::opensAt).toList()).equals(List.of(Direction.UP)),
            "a line joins it only on top");

        // Act
        server.runOnServer(s -> {
            end(s).removeBlock(stone, false);
            end(s).setBlockAndUpdate(BESIDE.below(30), Blocks.END_STONE.defaultBlockState());
        });
        context.waitTicks(20);

        // Assert
        check(server.computeOnServer(s -> tap(end(s), OVER).amount()) > 0, "once the block is gone it draws");
        check(server.computeOnServer(s -> tap(end(s), BESIDE).amount()) == 0, "one that gets a block under it loses what it holds");

        // Act
        context.waitTicks(700);

        // Assert
        check(server.computeOnServer(s -> tap(end(s), OVER).full()) == 1 && open(context, OVER) < 0.01F, "full, it shuts: " + open(context, OVER));
    }

    private void pumps(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos tap = HANGS.below(PIPES - 4);
        server.runOnServer(s -> {
            string(end(s), HANGS, PIPES - 4);
            empty(end(s), tap);
            end(s).setBlockAndUpdate(tap, PressureBlocks.VOID_TAP.defaultBlockState());
        });

        // Act
        pump(server, HANGS);
        context.waitTicks(400);

        // Assert
        PressureHolder home = server.computeOnServer(s -> (PressureHolder) end(s).getBlockEntity(HANGS.above(2)));
        LOGGER.info("VOID TAP 60 pieces brought {} of strength {}", home.amount(), home.strength());
        check(home.amount() > 5 && home.strength() == Held.STRONGEST, "a pump at home brings up what it draws: " + home.amount() + " of strength " + home.strength()
            + " in 400 ticks");
    }

    private void recipes(TestServerContext server) {
        check(server.computeOnServer(s -> s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
            Identifier.parse("create_elsewhere:void_tap"))).isPresent()), "a Void Tap can be crafted");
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

    /** How far a Tap's flap is open, as the client shows it. */
    private static float open(ClientGameTestContext context, BlockPos at) {
        return context.<Float, RuntimeException>computeOnClient(mc -> mc.level.getBlockEntity(at) instanceof VoidTapBlockEntity tap ? tap.open(1) : -1F);
    }

    /** What goggles show of a Tap, without its name. */
    private static List<String> goggles(ClientGameTestContext context, BlockPos at) {
        return context.computeOnClient(mc -> {
            List<Component> lines = new ArrayList<>();
            new VoidTapGoggles((VoidTapBlockEntity) mc.level.getBlockEntity(at)).addToGoggleTooltip(lines, false);
            return lines.stream().skip(1).map(line -> line.getString().strip()).toList();
        });
    }

    private static VoidTapBlockEntity tap(ServerLevel level, BlockPos at) {
        return (VoidTapBlockEntity) level.getBlockEntity(at);
    }

    /** Takes out all that is under that block. */
    static void empty(ServerLevel end, BlockPos under) {
        for (int y = under.getY() - 1; y >= end.getMinY(); y--)
            if (!end.getBlockState(under.atY(y)).isAir())
                end.setBlock(under.atY(y), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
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
