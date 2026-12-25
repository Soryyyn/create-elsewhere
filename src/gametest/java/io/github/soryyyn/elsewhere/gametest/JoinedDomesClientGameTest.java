package io.github.soryyyn.elsewhere.gametest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.dome.DomeBubbleRenderer;
import io.github.soryyyn.elsewhere.depths.CableItem;
import io.github.soryyyn.elsewhere.depths.dome.Domes;
import io.github.soryyyn.elsewhere.depths.dome.Domes.Dome;
import io.github.soryyyn.elsewhere.registry.DepthsBlocks;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The bubbles of Void Domes that touch or overlap are one: only its outside is drawn, also while one moves past another, one walks
 * from the first into the last unharmed, and the mist stays out of all of it.
 */
public class JoinedDomesClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** In the open void of the Lightless, and in the mist over it. */
    private static final BlockPos ROW = new BlockPos(600, -200, 640), MISTY = new BlockPos(600, -128, 760), LIFT = new BlockPos(600, -200, 880);
    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        walls();
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule spawn_mobs false", "elsewhere weather clear 100000", "gamemode spectator @a"))
                server.runCommand(command);
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            row(context, server);
            misty(context, server);
            lift(context, server);
        } finally {
            context.runOnClient(mc -> {
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Joined domes test failed: " + failures);
    }

    /** What is drawn is the whole outside of all bubbles together and nothing in it, for some that share the blocks of the world and some that are between them. */
    private void walls() {
        // Arrange
        Dome one = dome(0, 0, 0, 4);
        List<List<Dome>> all = List.of(List.of(one), List.of(one, dome(6, 0, 0, 4)), List.of(one, dome(9, 0, 0, 4)), List.of(one, dome(12, 0, 0, 4)),
            List.of(one, dome(5, 2, 1, 3), dome(3, -3, 4, 6)), List.of(one, dome(1, 0, 0, 2)), List.of(one, dome(0, 0, 0, 4)),
            List.of(one, dome(5.5, 0, 0, 4)), List.of(one, dome(5.5, 1.5, -2.5, 3), dome(-4, 0.5, 0, 3.4)));
        for (List<Dome> domes : all) {
            // Act
            Walls walls = new Walls();
            for (int i = 0; i < domes.size(); i++) {
                Dome dome = domes.get(i);
                new DomeBubbleRenderer.Shell(dome, domes.stream().filter(dome::meets).toList(), 0, null).draw(new PoseStack().last(), walls);
            }
            long inside = walls.found.stream().filter(wall -> holds(domes, wall.at.add(wall.out.scale(0.05)))
                && holds(domes, wall.at.subtract(wall.out.scale(0.05)))).count();

            // Assert
            check(inside == 0, "no walls inside " + domes.size() + " bubbles, the last at " + domes.getLast().middle() + ": " + inside + " of " + walls.found.size());
            check(Math.abs(walls.area - outside(domes)) < 0.01, "and all of the outside, once: " + walls.area + " of " + outside(domes));
        }
    }

    private static Dome dome(double x, double y, double z, double radius) {
        Vec3 middle = new Vec3(x, y, z);
        return new Dome(middle, middle, radius, radius);
    }

    private static boolean holds(List<Dome> domes, Vec3 at) {
        return domes.stream().anyMatch(dome -> dome.holds(at.x, at.y, at.z));
    }

    /** How large the outside of all bubbles together is, counted in half blocks. */
    private static double outside(List<Dome> domes) {
        int sides = 0;
        for (int x = -30; x < 45; x++)
            for (int y = -30; y < 30; y++)
                for (int z = -30; z < 30; z++) {
                    Vec3 at = new Vec3(x / 2.0 + 0.25, y / 2.0 + 0.25, z / 2.0 + 0.25);
                    if (holds(domes, at))
                        for (Direction side : Direction.values())
                            if (!holds(domes, at.add(side.getUnitVec3().scale(0.5))))
                                sides++;
                }
        return sides * 0.25;
    }

    /** Three bubbles in a row, the first two in each other, the last one only touching: one goes through all of them. */
    private void row(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        clear(server, ROW, 24);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            floor(end, ROW, 16);
            dome(end, ROW, 32);
            dome(end, ROW.east(6), 32);
            dome(end, ROW.east(14), 16);
        });
        context.waitTicks(60);

        // Act
        look(context, server, ROW.offset(-5, 5, -15), -35, 14, "row");
        look(context, server, ROW.offset(-2, 1, 1), -100, 4, "row_inside");
        look(context, server, ROW.offset(7, 15, -4), -10, 72, "row_above");
        server.runCommand("gamemode survival @a");
        float before = health(server);
        for (double x = 0; x <= 15; x += 0.5) {
            double at = x;
            server.runOnServer(s -> teleport(s, ROW.getX() + at, ROW.getY(), ROW.getZ() + 1.5, -90, 0));
            context.waitTicks(3);
        }
        context.waitTicks(20);
        float after = health(server);
        server.runCommand("gamemode spectator @a");
        int joined = server.computeOnServer(s -> Domes.around(s.getLevel(Level.END), Vec3.atCenterOf(ROW)).size());

        // Assert
        check(before == 20 && after == 20, "one walks from the first bubble into the last unharmed: " + before + ", " + after);
        check(joined == 3, "all three are one bubble: " + joined);
    }

    /** Two joined bubbles in the mist: seen from the first, the second one is free of it too. */
    private void misty(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        clear(server, MISTY, 14);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            floor(end, MISTY, 10);
            dome(end, MISTY, 32);
            dome(end, MISTY.east(8), 32);
        });
        context.waitTicks(60);

        // Act
        look(context, server, MISTY.offset(-2, 1, 1), -100, 4, "misty");
        int joined = context.computeOnClient(mc -> Domes.around(mc.level, mc.gameRenderer.mainCamera().position()).size());

        // Assert
        check(joined == 2, "the bubble round the player's eye is both of them: " + joined);
    }

    /** A dome that a Rope Pulley takes past one that stands still. */
    private void lift(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        clear(server, LIFT, 14);
        BlockPos pulley = LIFT.offset(6, 5, 0);
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            dome(end, LIFT, 32);
            end.setBlockAndUpdate(pulley.below(), PressureMachines.VOID_DOME.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
            motor(end, pulley.below().east(), Direction.WEST, 32);
            end.setBlockAndUpdate(pulley, AllBlocks.ROPE_PULLEY.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
            ((CableItem.Holder) end.getBlockEntity(pulley)).create_elsewhere$cable(new ItemStack(DepthsItems.UMBRITE_CABLE));
        });
        context.waitTicks(60);

        // Act
        server.runOnServer(s -> motor(s.getLevel(Level.END), pulley.east(), Direction.WEST, -16));
        context.waitTicks(20);
        look(context, server, LIFT.offset(-3, 4, -14), -25, 14, "lift");
        double low = context.computeOnClient(mc -> Domes.in(mc.level).stream().filter(dome -> dome.middle().distanceTo(Vec3.atCenterOf(LIFT)) > 1)
            .mapToDouble(dome -> dome.middle().y).min().orElse(0));

        // Assert
        check(low < pulley.getY() - 1 && low > LIFT.getY() - 6, "it is on its way past the other: " + low);
    }

    private static void clear(TestServerContext server, BlockPos middle, int east) {
        server.runOnServer(s -> {
            teleport(s, middle.getX(), middle.getY() + 4, middle.getZ(), 0, 0);
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-14, -12, -20), middle.offset(east + 6, 16, 14)))
                if (!s.getLevel(Level.END).getBlockState(pos).isAir())
                    s.getLevel(Level.END).setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        });
    }

    private static void floor(ServerLevel level, BlockPos from, int east) {
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-2, -1, -1), from.offset(east, -1, 1)))
            level.setBlockAndUpdate(pos, DepthsBlocks.DARK_DRIFTSTONE_BRICKS.defaultBlockState());
    }

    private static void dome(ServerLevel level, BlockPos at, int rpm) {
        motor(level, at.below(), Direction.UP, rpm);
        level.setBlockAndUpdate(at, PressureMachines.VOID_DOME.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    private static void motor(ServerLevel level, BlockPos at, Direction facing, int rpm) {
        level.setBlockAndUpdate(at, AllBlocks.CREATIVE_MOTOR.defaultBlockState().setValue(BlockStateProperties.FACING, facing));
        ((CreativeMotorBlockEntity) level.getBlockEntity(at)).generatedSpeed.setValue(rpm);
    }

    private static void look(ClientGameTestContext context, TestServerContext server, BlockPos at, float yaw, float pitch, String name) {
        server.runOnServer(s -> teleport(s, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, yaw, pitch));
        context.waitTicks(12);
        context.waitFor(mc -> mc.level != null && mc.levelRenderer.hasRenderedAllSections(), 2400);
        context.waitTicks(20);
        context.takeScreenshot(TestScreenshotOptions.of("domes_" + name).withSize(1280, 720).disableCounterPrefix());
    }

    private static void teleport(MinecraftServer server, double x, double y, double z, float yaw, float pitch) {
        player(server).teleportTo(server.getLevel(Level.END), x, y, z, Set.of(), yaw, pitch, true);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static float health(TestServerContext server) {
        return server.computeOnServer(s -> player(s).getHealth());
    }

    private void check(boolean ok, String what) {
        if (!ok)
            failures.add(what);
        LOGGER.info("{} {}", ok ? "ok:" : "FAILED:", what);
    }

    private record Wall(Vec3 at, Vec3 out) {
    }

    /** Takes the walls of bubbles down instead of drawing them. */
    private static final class Walls implements VertexConsumer {
        private final List<Wall> found = new ArrayList<>();
        private final List<Vec3> corners = new ArrayList<>();
        private double area;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            corners.add(new Vec3(x, y, z));
            if (corners.size() == 4) {
                Vec3 out = corners.get(1).subtract(corners.get(0)).cross(corners.get(3).subtract(corners.get(0)));
                area += out.length();
                found.add(new Wall(corners.get(0).add(corners.get(2)).scale(0.5), out.normalize()));
                corners.clear();
            }
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int colour) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv3(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }
}
