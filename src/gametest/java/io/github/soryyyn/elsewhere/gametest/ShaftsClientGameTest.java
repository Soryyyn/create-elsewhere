package io.github.soryyyn.elsewhere.gametest;

import com.mojang.blaze3d.platform.NativeImage;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.client.depths.dome.VoidDomeRenderer;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Our machines on Create's shafts, one for every direction and for even and odd places, where Create turns shafts an eighth of
 * their sides apart. Screenshots (shaft_*) of each where the two meet, some as an overstressed network tints them.
 */
public class ShaftsClientGameTest implements FabricClientGameTest {
    private static final BlockPos FIRST = new BlockPos(0, -54, 0);
    /** Ticks the server falls behind: at the motor's 16 RPM a shaft turns 43 degrees in them, where a square one looks the most different. */
    private static final int LAG = 9;

    private record Joint(String name, Block machine, Direction shaft, BlockPos at) {
        Direction facing() {
            return machine == PressureMachines.VOID_DOME ? shaft.getOpposite() : shaft;
        }
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        checkRings();
        List<Joint> joints = joints();
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            TestServerContext server = singleplayer.getServer();
            server.runOnServer(s -> {
                joints.forEach(joint -> build(s.overworld(), joint));
                for (String command : List.of("gamemode spectator @a", "time set noon", "gamerule advance_time false"))
                    s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), command);
            });
            context.waitTicks(40);
            for (Joint joint : joints)
                shot(context, server, joint, false);
            for (Joint joint : joints)
                if (joint.shaft == Direction.UP)
                    shot(context, server, joint, true);
            checkAfterLag(context, server, joints.stream().filter(joint -> joint.machine == PressureBlocks.ATMOSPHERIC_ENGINE).toList());
            film(context, server);
        }
    }

    /** A dome's rings turn with its shaft, whichever way it faces, and never jump. */
    private static void checkRings() {
        // Arrange
        float speed = 32, step = speed * 0.15f * Mth.DEG_TO_RAD;
        for (Direction facing : Direction.values())
            for (int tick = 0; tick < 400; tick++) {
                // Act
                float turned = VoidDomeRenderer.ringAngle(tick + 1, speed, facing) - VoidDomeRenderer.ringAngle(tick, speed, facing);
                float alongAxis = turned * facing.getAxisDirection().getStep();
                // Assert
                if (Math.abs(Math.IEEEremainder(alongAxis - step, Mth.TWO_PI)) > 0.001)
                    throw new AssertionError("The rings of a dome facing " + facing + " turned by " + alongAxis + " at tick " + tick
                        + ", their shaft turns them by " + step);
            }
    }

    private static List<Joint> joints() {
        List<Joint> joints = new ArrayList<>();
        for (Direction shaft : Direction.values())
            for (int odd = 0; odd < 2; odd++) {
                BlockPos at = FIRST.offset(shaft.ordinal() * 8, 0, odd * 9);
                String name = shaft.getSerializedName() + (odd == 0 ? "_even" : "_odd");
                joints.add(new Joint("dome_" + name, PressureMachines.VOID_DOME, shaft, at));
                joints.add(new Joint("engine_" + name, PressureBlocks.ATMOSPHERIC_ENGINE, shaft, at.south(20)));
            }
        return joints;
    }

    private static void build(ServerLevel level, Joint joint) {
        level.setBlockAndUpdate(joint.at, joint.machine.defaultBlockState().setValue(BlockStateProperties.FACING, joint.facing()));
        for (int i = 1; i <= 2; i++)
            level.setBlockAndUpdate(joint.at.relative(joint.shaft, i),
                block("create:shaft").defaultBlockState().setValue(BlockStateProperties.AXIS, joint.shaft.getAxis()));
        level.setBlockAndUpdate(joint.at.relative(joint.shaft, 3),
            block("create:creative_motor").defaultBlockState().setValue(BlockStateProperties.FACING, joint.shaft.getOpposite()));
    }

    private static void shot(ClientGameTestContext context, TestServerContext server, Joint joint, boolean overstressed) {
        Vec3 out = Vec3.atLowerCornerOf(joint.shaft.getUnitVec3i());
        Vec3 beside = joint.shaft.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
        Vec3 over = joint.shaft.getAxis().isVertical() ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
        Vec3 target = Vec3.atCenterOf(joint.at).add(out.scale(0.5));
        Vec3 to = beside.scale(1.3).add(over.scale(0.9)).add(out.scale(0.5)).scale(-1), feet = target.subtract(to).subtract(0, 1.62, 0);
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch,
            true));
        context.waitTicks(10);
        if (overstressed) {
            context.runOnClient(mc -> {
                for (int i = 0; i <= 2; i++)
                    if (mc.level.getBlockEntity(joint.at.relative(joint.shaft, i)) instanceof KineticBlockEntity turning)
                        turning.effects.overStressedEffect = 1;
            });
            context.waitTicks(2);
        }
        context.takeScreenshot(TestScreenshotOptions.of("shaft_" + joint.name + (overstressed ? "_overstressed" : "")).withSize(480, 360)
            .disableCounterPrefix());
    }

    /** The server fell behind and set the client's time back: an engine's shaft still stands like the one it is joined to. */
    private static void checkAfterLag(ClientGameTestContext context, TestServerContext server, List<Joint> engines) {
        // Arrange
        server.runOnServer(s -> {
            s.getWorldData().overworldData().setGameTime(s.overworld().getGameTime() - LAG);
            for (Joint joint : engines)
                for (BlockPos at : BlockPos.betweenClosed(joint.at.offset(-3, -2, -3), joint.at.offset(3, 4, 3)))
                    if (at.distChessboard(joint.at) == 3 && s.overworld().getBlockState(at).isAir())
                        s.overworld().setBlockAndUpdate(at, Blocks.CONCRETE.lime().defaultBlockState());
        });
        context.waitTicks(45);
        List<String> wrong = new ArrayList<>();
        for (Joint joint : engines) {
            // Act
            int[] wide = besideTheJoint(context, server, joint);
            // Assert
            if (Math.abs(wide[0] - wide[1]) > 4)
                wrong.add(joint.name + ": the engine's shaft is " + wide[0] + " pixels wide, the one joined to it " + wide[1]);
        }
        if (!wrong.isEmpty())
            throw new AssertionError("Shafts out of step after the server lagged: " + wrong);
    }

    /** How wide the engine's shaft looks right before the joint and the other one right behind it, straight from the side. */
    private static int[] besideTheJoint(ClientGameTestContext context, TestServerContext server, Joint joint) {
        boolean lying = joint.shaft.getAxis() != Direction.Axis.Y;
        Vec3 eye = Vec3.atCenterOf(joint.at).add(Vec3.atLowerCornerOf(joint.shaft.getUnitVec3i()).scale(0.5))
            .add(joint.shaft.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1.3) : new Vec3(1.3, 0, 0));
        float yaw = joint.shaft.getAxis() == Direction.Axis.X ? 180 : 90;
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), eye.x, eye.y - 1.62, eye.z, Set.of(), yaw, 0, true));
        context.waitTicks(10);
        int ahead = joint.shaft == Direction.UP || joint.shaft == Direction.WEST || joint.shaft == Direction.SOUTH ? -1 : 1;
        try (InputStream file = Files.newInputStream(context.takeScreenshot(TestScreenshotOptions.of("lag_" + joint.name).withSize(480, 360)
            .disableCounterPrefix())); NativeImage picture = NativeImage.read(file)) {
            int[] wide = new int[2];
            for (int side = 0; side < 2; side++) {
                int along = (lying ? 240 : 180) + ahead * (side == 0 ? -5 : 5);
                for (int across = -80; across < 80; across++)
                    if (!lime(lying ? picture.getPixel(along, 180 + across) : picture.getPixel(240 + across, along)))
                        wide[side]++;
            }
            return wide;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean lime(int colour) {
        return ARGB.green(colour) > ARGB.red(colour) * 1.3 && ARGB.green(colour) > ARGB.blue(colour) * 2;
    }

    /** The rings of a running dome, a tick a picture, for a little longer than the shaft takes for a turn. */
    private static void film(ClientGameTestContext context, TestServerContext server) {
        if (System.getProperty("create_elsewhere.films") == null)
            return;
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.overworld(), 0.5, FIRST.getY() - 0.7, 2.4, Set.of(), 180, 8, true));
        context.waitTicks(20);
        for (int i = 0; i < 100; i++) {
            context.takeScreenshot(TestScreenshotOptions.of("rings_%03d".formatted(i)).withSize(480, 360).disableCounterPrefix());
            context.waitTick();
        }
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }
}
