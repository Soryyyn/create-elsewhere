package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.zurrtum.create.content.contraptions.gantry.GantryContraptionEntity;
import com.zurrtum.create.content.contraptions.piston.LinearActuatorBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.sticky.bumper.Bouncing;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Contraptions bounce off Slime Bumpers: a piston, a rope pulley and a gantry go back and forth for good, a bearing
 * swings like a windshield wiper, a piston hitting a bumper's back pushes it as any block, and a minecart rolls back.
 */
public class SlimeBumperClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final int Y = 200;
    static final int Y1 = Y + 1;
    /** How long each machine is watched, in ticks. */
    private static final int WATCH = 240;

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            build(context, server);
            BlockPos piston = PISTON, backwardsPiston = BACKWARDS_PISTON, pulley = PULLEY, bearing = BEARING;
            server.runOnServer(s -> {
                for (String id : List.of("crafting/slime_bumper", "filling/slime_bumper"))
                    check(s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
                        Identifier.parse("create_sticky:" + id))).isPresent(), "recipe " + id + " is there");
            });
            server.runCommand("summon minecraft:minecart 26.5 " + Y1 + " 20.5 {Motion:[0.5d,0.0d,0.0d]}");

            // watch them all for 12 s
            Track pistonTrack = new Track(), backwardsTrack = new Track(), pulleyTrack = new Track(),
                gantryTrack = new Track(), bearingTrack = new Track(), cartTrack = new Track();
            for (int t = 0; t < WATCH; t++) {
                context.waitTick();
                server.runOnServer(s -> {
                    pistonTrack.add(actuator(s, piston).offset);
                    backwardsTrack.add(actuator(s, backwardsPiston).offset);
                    pulleyTrack.add(actuator(s, pulley).offset);
                    GantryContraptionEntity gantry = gantry(s);
                    if (gantry != null)
                        gantryTrack.add(gantry.getX());
                    bearingTrack.add(((MechanicalBearingBlockEntity) s.overworld().getBlockEntity(bearing))
                        .getInterpolatedAngle(1));
                    s.overworld().getEntitiesOfClass(AbstractMinecart.class, new AABB(20, Y, 18, 34, Y + 4, 22))
                        .stream().findFirst().ifPresent(cart -> cartTrack.add(cart.getX()));
                });
                if (t == 60)
                    overview(context, server);
            }
            LOGGER.info("piston {}", pistonTrack);
            LOGGER.info("backwards piston {}", backwardsTrack);
            LOGGER.info("pulley {}", pulleyTrack);
            LOGGER.info("gantry {}", gantryTrack);
            LOGGER.info("bearing {}", bearingTrack);
            LOGGER.info("cart {}", cartTrack);
            server.runOnServer(s -> {
                check(pistonTrack.turns() >= 4 && pistonTrack.max() <= 3.05 && pistonTrack.min() <= 0.05
                    && actuator(s, piston).running, "the piston goes back and forth between the bumper and itself, "
                    + "still running: " + pistonTrack);
                check(backwardsTrack.turns() == 0 && s.overworld().getBlockState(backwardsPiston.east(6)).getBlock()
                    instanceof io.github.soryyyn.sticky.bumper.SlimeBumperBlock,
                    "a piston pushes a bumper from its back, as any block: " + backwardsTrack);
                check(pulleyTrack.turns() >= 2 && actuator(s, pulley).running,
                    "the pulley goes up and down between the bumper and the top: " + pulleyTrack);
                check(gantryTrack.turns() >= 3 && gantryTrack.min() >= 3 && gantryTrack.max() <= 11,
                    "the gantry goes back and forth between its bumpers: " + gantryTrack);
                check(bearingTrack.turns() >= 3 && bearingTrack.spread() < 120,
                    "the bearing swings back and forth like a wiper: " + bearingTrack);
                check(cartTrack.turns() >= 1 && cartTrack.max() < 31, "the minecart rolls back: " + cartTrack);
                check(((Bouncing) actuator(s, piston)).create_sticky$bounce() != Bouncing.NONE,
                    "the piston knows it bounced");
            });

            // the piston's casing hitting the pad, close up
            server.runOnServer(s -> look(player(s), new Vec3(8.5, Y1 + 1.2, 5.2), new Vec3(9.5, Y1 + 0.5, 2.5)));
            context.waitTicks(10);
            for (int frame = 0; frame < 4; frame++) {
                context.takeScreenshot("slime_bumper_piston_" + frame);
                context.waitTicks(6);
            }
        }
        if (!failures.isEmpty())
            throw new AssertionError("Slime Bumper test failed: " + failures);
        LOGGER.info("Slime Bumper test done");
    }

    static final BlockPos PISTON = new BlockPos(5, Y1, 2);
    static final BlockPos BACKWARDS_PISTON = new BlockPos(5, Y1, 5);
    static final BlockPos PULLEY = new BlockPos(14, Y1 + 6, 2);
    static final BlockPos BEARING = new BlockPos(24, Y1, 12);

    /**
     * Builds the machines and starts them: a piston and a rope pulley, each with one bumper, a piston running into a
     * bumper's back, a gantry and a bearing between two bumpers, and a rail ending at a bumper.
     */
    static void build(ClientGameTestContext context, TestServerContext server) {
        for (String command : List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a", "tp @a 16 " + (Y + 14) + " 26"))
            server.runCommand(command);
        context.waitTicks(20);
        server.runCommand("fill -2 " + (Y - 1) + " -2 34 " + Y + " 28 minecraft:smooth_stone");
        server.runCommand("fill -2 " + Y1 + " -2 34 " + (Y + 10) + " 28 minecraft:air");

        // a piston pushing a casing into a bumper's pad, and one pushing into a bumper's back (which it pushes on)
        for (BlockPos p : List.of(PISTON, BACKWARDS_PISTON)) {
            server.runCommand("fill 1 " + Y1 + " " + p.getZ() + " 4 " + Y1 + " " + p.getZ()
                + " create:piston_extension_pole[facing=east]");
            server.runCommand(setblock(p, "create:mechanical_piston[facing=east,axis_along_first=true]"));
            server.runCommand(setblock(p.east(), "create:andesite_casing"));
        }
        server.runCommand(setblock(PISTON.east(5), "create_sticky:slime_bumper[facing=west]"));
        server.runCommand(setblock(BACKWARDS_PISTON.east(5), "create_sticky:slime_bumper[facing=east]"));
        // a rope pulley lowering a casing onto a bumper facing up
        server.runCommand(setblock(PULLEY, "create:rope_pulley[axis=x]"));
        server.runCommand(setblock(PULLEY.below(), "create:andesite_casing"));
        server.runCommand(setblock(new BlockPos(14, Y1, 2), "create_sticky:slime_bumper[facing=up]"));
        // a gantry carriage between two bumpers
        server.runCommand("fill 1 " + Y1 + " 10 13 " + Y1 + " 10 create:gantry_shaft[facing=east]");
        BlockPos carriage = new BlockPos(7, Y1 + 1, 10);
        server.runCommand(setblock(carriage, "create:gantry_carriage[facing=up,axis_along_first=false]"));
        server.runCommand(setblock(carriage.above(), "create:andesite_casing"));
        server.runCommand(setblock(new BlockPos(11, Y1 + 2, 10), "create_sticky:slime_bumper[facing=west]"));
        server.runCommand(setblock(new BlockPos(3, Y1 + 2, 10), "create_sticky:slime_bumper[facing=east]"));
        server.runOnServer(s -> {
            ServerLevel level = s.overworld();
            for (int x = 1; x <= 13; x++) {
                BlockPos pos = new BlockPos(x, Y1, 10);
                level.setBlock(pos, Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos), 3);
            }
        });
        // a bearing swinging a glued arm between two bumpers facing each other across its swing, like a wiper
        server.runCommand(setblock(BEARING, "create:mechanical_bearing[facing=up]"));
        server.runCommand("fill 24 " + (Y1 + 1) + " 12 27 " + (Y1 + 1) + " 12 create:andesite_casing");
        server.runCommand(setblock(new BlockPos(26, Y1 + 1, 14), "create_sticky:slime_bumper[facing=north]"));
        server.runCommand(setblock(new BlockPos(26, Y1 + 1, 10), "create_sticky:slime_bumper[facing=south]"));
        server.runOnServer(s -> s.overworld().addFreshEntity(new com.zurrtum.create.content.contraptions.glue
            .SuperGlueEntity(s.overworld(), new AABB(24, Y1 + 1, 12, 28, Y1 + 2, 13))));
        // a rail running into a bumper
        server.runCommand("fill 22 " + Y1 + " 20 30 " + Y1 + " 20 minecraft:rail[shape=east_west]");
        server.runCommand(setblock(new BlockPos(31, Y1, 20), "create_sticky:slime_bumper[facing=west]"));
        context.waitTicks(5);


        // the motors, last, so everything assembles once it turns
        List<BlockPos> motors = List.of(PISTON.below(), BACKWARDS_PISTON.below(), PULLEY.west(),
            new BlockPos(0, Y1, 10), BEARING.below());
        server.runCommand(setblock(PISTON.below(), "create:creative_motor[facing=up]"));
        server.runCommand(setblock(BACKWARDS_PISTON.below(), "create:creative_motor[facing=up]"));
        server.runCommand(setblock(PULLEY.west(), "create:creative_motor[facing=east]"));
        server.runCommand(setblock(new BlockPos(0, Y1, 10), "create:creative_motor[facing=east]"));
        server.runCommand(setblock(BEARING.below(), "create:creative_motor[facing=up]"));
        context.waitTicks(2);
        server.runOnServer(s -> {
            for (BlockPos motor : motors)
                ((CreativeMotorBlockEntity) s.overworld().getBlockEntity(motor)).generatedSpeed.setValue(
                    motor.equals(BEARING.below()) ? 32 : 64);
            s.overworld().getEntitiesOfClass(AbstractMinecart.class, new AABB(20, Y, 18, 34, Y + 4, 22))
                .forEach(cart -> cart.discard());
        });
        context.waitTicks(30);
        // pistons push and pulleys lower one way of turning: any that didn't move gets its motor turned around
        server.runOnServer(s -> {
            for (BlockPos machine : List.of(PISTON, BACKWARDS_PISTON, PULLEY)) {
                LinearActuatorBlockEntity actuator = actuator(s, machine);
                LOGGER.info("{} at 30 ticks: speed {}, offset {}, running {}", machine, actuator.getSpeed(),
                    actuator.offset, actuator.running);
                if (actuator.offset <= 0.01f) {
                    BlockPos motor = machine.equals(PULLEY) ? PULLEY.west() : machine.below();
                    ((CreativeMotorBlockEntity) s.overworld().getBlockEntity(motor)).generatedSpeed.setValue(-64);
                }
            }
        });
    }

    private static void overview(ClientGameTestContext context, TestServerContext server) {
        server.runOnServer(s -> look(player(s), new Vec3(16, Y + 13, 27), new Vec3(16, Y1, 11)));
        context.waitTicks(10);
        context.takeScreenshot("slime_bumpers");
    }

    /** Positions a machine went through, and how often it turned round. */
    private static final class Track {
        private final List<Double> seen = new ArrayList<>();

        void add(double value) {
            seen.add(value);
        }

        int turns() {
            int turns = 0, way = 0;
            for (int i = 1; i < seen.size(); i++) {
                double step = seen.get(i) - seen.get(i - 1);
                if (Math.abs(step) < 1e-3 || Math.abs(step) > 180)
                    continue;
                int now = step > 0 ? 1 : -1;
                if (way != 0 && now != way)
                    turns++;
                way = now;
            }
            return turns;
        }

        double max() {
            return seen.stream().mapToDouble(d -> d).max().orElse(0);
        }

        double min() {
            return seen.stream().mapToDouble(d -> d).min().orElse(0);
        }

        /** For angles: how far round it went in all, unwrapped. */
        double spread() {
            double at = 0, low = 0, high = 0;
            for (int i = 1; i < seen.size(); i++) {
                double step = seen.get(i) - seen.get(i - 1);
                step = ((step + 540) % 360) - 180;
                at += step;
                low = Math.min(low, at);
                high = Math.max(high, at);
            }
            return high - low;
        }

        @Override
        public String toString() {
            StringBuilder every = new StringBuilder();
            for (int i = 0; i < seen.size(); i += 10)
                every.append(String.format(" %.1f", seen.get(i)));
            return "turns " + turns() + ", " + String.format("%.2f..%.2f", min(), max()) + ", spread "
                + String.format("%.0f", spread()) + ", every 10 ticks:" + every;
        }
    }

    private static LinearActuatorBlockEntity actuator(MinecraftServer s, BlockPos pos) {
        return (LinearActuatorBlockEntity) s.overworld().getBlockEntity(pos);
    }

    private static GantryContraptionEntity gantry(MinecraftServer s) {
        return s.overworld().getEntitiesOfClass(GantryContraptionEntity.class, new AABB(0, Y, 8, 14, Y + 6, 12))
            .stream().findFirst().orElse(null);
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Math.atan2(-d.x, d.z) * 180 / Math.PI);
        float pitch = (float) (-Math.atan2(d.y, d.horizontalDistance()) * 180 / Math.PI);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(player.level(), feet.x, feet.y, feet.z, Set.of(), yaw, pitch, true);
    }

    private void check(boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }
}
