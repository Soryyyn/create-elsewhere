package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import com.zurrtum.create.content.kinetics.motor.CreativeMotorBlockEntity;
import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.registry.StickyBlocks;
import io.github.soryyyn.sticky.slimeline.OozeEngineBlockEntity;
import io.github.soryyyn.sticky.slimeline.SlimeAccumulatorBlockEntity;
import io.github.soryyyn.sticky.slimeline.SqueezerBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * The Slime Accumulator: blocks join into one (2x2x2 here); a Squeezer on top, turned by a creative motor, charges it
 * with all the stress it takes; an Ooze Engine on its side turns a drill while it charges (a new one is empty, so it
 * passes on what comes in) and, charged, after the motor stops; run empty, it passes on only what comes in (and the
 * drill stops without it), until it has 5% again; full, the Squeezer lets go and presses again below 95%; a block broken out of it takes only its own share;
 * the engine drops off with the block it sat on. Goggles show the charge.
 * Screenshots: slime_accumulator (the test one, half charged, and a 3x3x6 one a third charged).
 */
public class SlimeAccumulatorClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    /** the 2x2x2 accumulator, from here */
    private static final BlockPos ACCUMULATOR = new BlockPos(0, Y1, 0);
    private static final BlockPos SQUEEZER = ACCUMULATOR.above(2);
    private static final BlockPos MOTOR = SQUEEZER.above();
    private static final BlockPos ENGINE = ACCUMULATOR.east(2);
    private static final BlockPos DRILL = ENGINE.east();
    /** the big one, for the screenshot */
    private static final BlockPos BIG = new BlockPos(-7, Y1, -1);
    private static final double BLOCK = StickyConfig.ACCUMULATOR_BLOCK_CHARGE;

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
            for (String command : scene())
                server.runCommand(command);
            context.waitTicks(10);

            check(server.computeOnServer(s -> {
                SlimeAccumulatorBlockEntity a = accumulator(s);
                return a != null && a.isController() && a.getWidth() == 2 && a.getHeight() == 2
                    && Math.abs(a.capacity() - 8 * BLOCK) < 1;
            }), "8 blocks join into one 2x2x2 accumulator holding 8 blocks' worth");
            check(server.computeOnServer(s -> {
                SlimeAccumulatorBlockEntity big = (SlimeAccumulatorBlockEntity) s.overworld().getBlockEntity(BIG);
                return big != null && big.getWidth() == 3 && big.getHeight() == 6
                    && Math.abs(big.maxOutput() - 9 * StickyConfig.ACCUMULATOR_OUTPUT_PER_FLOOR_BLOCK) < 1;
            }), "a 3x3x6 one forms, and gives 9 floor blocks' worth");
            check(server.computeOnServer(s -> s.overworld().getBlockEntity(BIG.west()) instanceof OozeEngineBlockEntity idle
                && idle.getGeneratedSpeed() == 0 && ((SlimeAccumulatorBlockEntity) s.overworld().getBlockEntity(BIG)).recharging()),
                "an Ooze Engine on an empty one stands still, even with nothing to turn");

            // charging: the motor turns the Squeezer, all its stress goes in
            server.runOnServer(s -> motor(s).generatedSpeed.setValue(256));
            context.waitTicks(20);
            check(server.computeOnServer(s -> squeezer(s).pressing()
                && Math.abs(accumulator(s).lastInput() - StickyConfig.SQUEEZER_IMPACT * 256) < 1
                && accumulator(s).charge() > 0), "the Squeezer presses " + StickyConfig.SQUEEZER_IMPACT * 256
                + " SU a tick into it: " + server.computeOnServer(s -> accumulator(s).lastInput()));

            // the engine turns a drill from it, while it charges
            server.runOnServer(s -> engine(s).generatedSpeed.setValue(256));
            context.waitTicks(10);
            check(server.computeOnServer(s -> Math.abs(drill(s).getSpeed()) == 256 && accumulator(s).lastOutput() > 0
                && accumulator(s).lastInput() > 0), "the Ooze Engine turns the drill at 256 RPM while it charges, out: "
                + server.computeOnServer(s -> accumulator(s).lastOutput()));
            double drillSu = server.computeOnServer(s -> accumulator(s).lastOutput());
            check(server.computeOnServer(s -> accumulator(s).recharging()),
                "a new one starts empty: it passes on only what comes in until it has 5%");

            // charged to 10%, the motor stops: the engine runs on from the charge
            server.runOnServer(s -> accumulator(s).charge(accumulator(s).capacity() * 0.1));
            context.waitTicks(3);
            server.runOnServer(s -> s.overworld().removeBlock(MOTOR, false));
            context.waitTicks(10);
            double before = server.computeOnServer(s -> accumulator(s).charge());
            context.waitTicks(20);
            check(server.computeOnServer(s -> Math.abs(drill(s).getSpeed()) == 256
                && accumulator(s).lastInput() == 0 && accumulator(s).charge() < before),
                "without the motor the drill turns on from the charge, which goes down: " + server.computeOnServer(s ->
                    "drill " + drill(s).getSpeed() + ", in " + accumulator(s).lastInput() + ", charge " + before
                    + " -> " + accumulator(s).charge()));
            check(Math.abs(before - server.computeOnServer(s -> accumulator(s).charge()) - 20 * drillSu) < drillSu,
                "it draws what the drill uses, a tick at a time");

            // run empty: no rotation in, so the drill stops
            server.runOnServer(s -> accumulator(s).draw(accumulator(s).charge()));
            context.waitTicks(10);
            check(server.computeOnServer(s -> accumulator(s).recharging() && drill(s).getSpeed() == 0),
                "run empty, the engine gives nothing with nothing coming in: the drill stops");

            // the motor comes back: it passes on what comes in, more than the drill needs, and charges with the rest
            server.runCommand(setblock(MOTOR, "create:creative_motor[facing=down]"));
            context.waitTicks(5);
            server.runOnServer(s -> motor(s).generatedSpeed.setValue(256));
            context.waitTicks(20);
            check(server.computeOnServer(s -> accumulator(s).recharging() && Math.abs(drill(s).getSpeed()) == 256
                && accumulator(s).charge() > 0), "recharging, it passes on what comes in: the drill turns again");
            server.runOnServer(s -> accumulator(s).charge(accumulator(s).capacity()
                * StickyConfig.ACCUMULATOR_RESTART_FRACTION));
            context.waitTicks(3);
            check(server.computeOnServer(s -> !accumulator(s).recharging()),
                "charged to " + StickyConfig.ACCUMULATOR_RESTART_FRACTION * 100 + "% it gives freely again");

            // full: the Squeezer lets go, and presses again once it is down to 95%
            server.runOnServer(s -> accumulator(s).charge(accumulator(s).capacity()));
            context.waitTicks(3);
            check(server.computeOnServer(s -> !squeezer(s).pressing() && squeezer(s).calculateStressApplied() == 0),
                "full, the Squeezer lets go: no load");
            server.runOnServer(s -> accumulator(s).draw(accumulator(s).capacity() * 0.02));
            context.waitTicks(3);
            check(server.computeOnServer(s -> !squeezer(s).pressing()), "at 98% it still rests");
            server.runOnServer(s -> accumulator(s).draw(accumulator(s).capacity() * 0.05));
            context.waitTicks(3);
            check(server.computeOnServer(s -> squeezer(s).pressing()), "below 95% it presses again");

            // goggles
            context.waitTicks(15);
            List<String> goggles = context.computeOnClient(mc -> gogglesOn(mc, ACCUMULATOR.above()));
            check(goggles.stream().anyMatch(line -> line.contains("Charged")), "goggles show the charge: " + goggles);

            // half charged, for the screenshot (and the big one a third)
            server.runOnServer(s -> {
                SlimeAccumulatorBlockEntity a = accumulator(s);
                a.draw(a.charge());
                a.charge(a.capacity() / 2);
                SlimeAccumulatorBlockEntity big = (SlimeAccumulatorBlockEntity) s.overworld().getBlockEntity(BIG);
                big.charge(big.capacity() / 3);
                look(player(s), new Vec3(4.5, Y1 + 2.5, 7.5), new Vec3(-1.5, Y1 + 1.5, 0.5));
            });
            context.waitTicks(40);
            context.takeScreenshot("slime_accumulator");

            // a block broken out of it takes only its share; the rest keep theirs
            double fill = server.computeOnServer(s -> accumulator(s).fill());
            server.runOnServer(s -> s.overworld().removeBlock(ACCUMULATOR.offset(1, 1, 1), false));
            context.waitTicks(10);
            double left = server.computeOnServer(s -> total(s.overworld()));
            check(Math.abs(left - 7 * fill * BLOCK) < BLOCK * 0.02,
                "7 blocks left keep 7 shares: " + Math.round(left) + " of " + Math.round(7 * fill * BLOCK));

            // the engine drops off with the block it sat on
            server.runOnServer(s -> s.overworld().removeBlock(ENGINE.west(), false));
            context.waitTicks(5);
            check(server.computeOnServer(s -> !s.overworld().getBlockState(ENGINE).is(StickyBlocks.OOZE_ENGINE)),
                "the Ooze Engine drops off with the accumulator block behind it");

            check(server.computeOnServer(s -> recipe(s, "create_sticky:slime_accumulator")
                && recipe(s, "create_sticky:squeezer") && recipe(s, "create_sticky:ooze_engine")),
                "the three recipes are there");
        }
        if (!failures.isEmpty())
            throw new AssertionError("Slime Accumulator test failed: " + failures);
        LOGGER.info("Slime Accumulator test passed");
    }

    private static List<String> scene() {
        return List.of(
            "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
            "gamemode creative @a",
            "fill -12 " + Y + " -8 10 " + Y + " 10 minecraft:smooth_stone",
            "fill -12 " + Y1 + " -8 10 " + (Y + 10) + " 10 minecraft:air",
            "fill 0 " + Y1 + " 0 1 " + (Y1 + 1) + " 1 create_sticky:slime_accumulator",
            setblock(SQUEEZER, "create_sticky:squeezer[facing=up]"),
            setblock(MOTOR, "create:creative_motor[facing=down]"),
            setblock(ENGINE, "create_sticky:ooze_engine[facing=east]"),
            setblock(DRILL, "create:mechanical_drill[facing=east]"),
            "fill " + BIG.getX() + " " + Y1 + " " + BIG.getZ() + " " + (BIG.getX() + 2) + " " + (Y1 + 5) + " "
                + (BIG.getZ() + 2) + " create_sticky:slime_accumulator",
            setblock(BIG.west(), "create_sticky:ooze_engine[facing=west]"),
            "tp @a 4 " + Y1 + " 7");
    }

    /** All the charge in the accumulator blocks around the test one, controllers and loose blocks alike. */
    private static double total(ServerLevel level) {
        double sum = 0;
        for (BlockPos pos : BlockPos.betweenClosed(ACCUMULATOR, ACCUMULATOR.offset(1, 1, 1)))
            if (level.getBlockEntity(pos) instanceof SlimeAccumulatorBlockEntity part)
                sum += part.charge();
        return sum;
    }

    private static String setblock(BlockPos pos, String block) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + block;
    }

    private static SlimeAccumulatorBlockEntity accumulator(MinecraftServer s) {
        return ((SlimeAccumulatorBlockEntity) s.overworld().getBlockEntity(ACCUMULATOR)).controllerAccumulator();
    }

    private static SqueezerBlockEntity squeezer(MinecraftServer s) {
        return (SqueezerBlockEntity) s.overworld().getBlockEntity(SQUEEZER);
    }

    private static OozeEngineBlockEntity engine(MinecraftServer s) {
        return (OozeEngineBlockEntity) s.overworld().getBlockEntity(ENGINE);
    }

    private static CreativeMotorBlockEntity motor(MinecraftServer s) {
        return (CreativeMotorBlockEntity) s.overworld().getBlockEntity(MOTOR);
    }

    private static KineticBlockEntity drill(MinecraftServer s) {
        return (KineticBlockEntity) s.overworld().getBlockEntity(DRILL);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static boolean recipe(MinecraftServer s, String id) {
        return s.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id))).isPresent();
    }

    private static List<String> gogglesOn(Minecraft mc, BlockPos pos) {
        List<Component> lines = new ArrayList<>();
        if (com.zurrtum.create.api.behaviour.BlockEntityBehaviour.get(mc.level, pos,
            com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour.TYPE)
            instanceof com.zurrtum.create.client.api.goggles.IHaveGoggleInformation info)
            info.addToGoggleTooltip(lines, false);
        return lines.stream().map(Component::getString).toList();
    }

    private static void look(ServerPlayer player, Vec3 feet, Vec3 target) {
        Vec3 eye = feet.add(0, player.getEyeHeight(), 0);
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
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
