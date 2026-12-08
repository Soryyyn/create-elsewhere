package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.bee.BeeFlowers;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.Bees;
import io.github.soryyyn.sticky.flight.Caves;
import io.github.soryyyn.sticky.flight.FlightTimes;
import io.github.soryyyn.sticky.hive.HiveDirectory;
import io.github.soryyyn.sticky.ticker.HiveEta;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Sculk and lush bees: an echo shard makes a Sculk bee; it is silent and sets off no sculk sensor while it gathers
 * nectar at one (a plain bee beside another sensor does set it off); only Sculk bees fly to and from caves, and the Hive
 * Link says so; a bee born in lush caves is a lush bee.
 */
public class SculkBeeClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos SCULK_SENSOR = new BlockPos(4, Y1, 24);
    private static final BlockPos PLAIN_SENSOR = new BlockPos(28, Y1, 24);
    private static final BlockPos OPEN = new BlockPos(30, Y1, 0);
    private static final BlockPos CAVE = new BlockPos(34, Y1, 0);
    private static final BlockPos SHALLOW = new BlockPos(38, Y1, 0);
    private static final BlockPos HOUSE = new BlockPos(42, Y1, 0);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        List<String> failures = new ArrayList<>();
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            List<String> commands = new ArrayList<>(List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "fill -1 " + Y + " -1 50 " + (Y + 14) + " 30 minecraft:air",
                "fill 0 " + Y + " -1 46 " + Y + " 1 minecraft:smooth_stone",
                // a cave: 4 blocks of stone well above; too shallow: 3; a house: a thick plank roof
                "fill 34 " + (Y + 6) + " 0 34 " + (Y + 9) + " 0 minecraft:stone",
                "fill 38 " + (Y + 6) + " 0 38 " + (Y + 8) + " 0 minecraft:deepslate",
                "fill 42 " + (Y + 4) + " 0 42 " + (Y + 9) + " 0 minecraft:oak_planks",
                "fillbiome 0 " + Y + " 40 4 " + (Y + 4) + " 44 minecraft:lush_caves",
                "summon minecraft:bee 2 " + (Y + 2) + " 42 {NoAI:1b,Tags:[\"lush\"]}"));
            // two glass boxes on grass, each with a sculk sensor: one for a Sculk bee, one for a plain bee and a poppy
            for (int x0 : new int[] {0, 24})
                commands.addAll(List.of(
                    "fill " + (x0 - 1) + " " + Y + " 19 " + (x0 + 9) + " " + (Y + 6) + " 29 minecraft:glass hollow",
                    "fill " + x0 + " " + Y + " 20 " + (x0 + 8) + " " + Y + " 28 minecraft:grass_block"));
            commands.add("setblock 26 " + Y1 + " 24 minecraft:poppy");
            commands.forEach(server::runCommand);
            context.waitTicks(5);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();

                Bee fed = bee(level, new Vec3(20, Y + 3, 0), BeeVariant.COMMON, true);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ECHO_SHARD));
                InteractionResult result = UseEntityCallback.EVENT.invoker().interact(player, level,
                    InteractionHand.MAIN_HAND, fed, null);
                check(failures, result == InteractionResult.SUCCESS && Bees.variant(fed) == BeeVariant.SCULK,
                    "an echo shard makes a Sculk bee: " + result + " " + Bees.variant(fed));
                check(failures, fed.isSilent() && fed.dampensVibrations(), "a Sculk bee is silent and sets off no sensor");
                Bee plain = bee(level, new Vec3(22, Y + 3, 0), BeeVariant.COMMON, true);
                check(failures, !plain.isSilent() && !plain.dampensVibrations(), "a plain bee buzzes");
                check(failures, BeeFlowers.attracts(fed, Blocks.SCULK_SENSOR.defaultBlockState())
                    && BeeFlowers.attracts(fed, Blocks.CALIBRATED_SCULK_SENSOR.defaultBlockState())
                    && !BeeFlowers.attracts(fed, Blocks.POPPY.defaultBlockState()), "Sculk bees gather at sculk sensors only");
                check(failures, !BeeFlowers.attracts(plain, Blocks.SCULK_SENSOR.defaultBlockState()),
                    "plain bees don't gather at sculk sensors");
                Bee baby = fed.getBreedOffspring(level, bee(level, new Vec3(24, Y + 3, 0), BeeVariant.SCULK, true));
                check(failures, baby != null && Bees.variant(baby) == BeeVariant.SCULK, "two Sculk bees have a Sculk baby");
                fed.discard();
                plain.discard();
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

                check(failures, born(level, "lush") == BeeVariant.LUSH, "a bee born in lush caves is lush: " + born(level, "lush"));

                check(failures, !Caves.isCave(level, OPEN), "under the open sky isn't a cave");
                check(failures, Caves.isCave(level, CAVE), "under 4 blocks of stone is a cave");
                check(failures, !Caves.isCave(level, SHALLOW), "under 3 blocks of deepslate isn't a cave yet");
                check(failures, !Caves.isCave(level, HOUSE), "under a plank roof isn't a cave");
                List<BeeVariant> open = trip(level, OPEN, new BlockPos(OPEN.getX() + 200, Y1, 0));
                check(failures, open.getFirst() == BeeVariant.COMMON && open.contains(BeeVariant.SCULK),
                    "any bee flies in the open, plain ones first: " + open);
                check(failures, trip(level, OPEN, CAVE).equals(List.of(BeeVariant.SCULK)),
                    "only Sculk bees fly into a cave: " + trip(level, OPEN, CAVE));
                check(failures, trip(level, CAVE, OPEN).equals(List.of(BeeVariant.SCULK)),
                    "only Sculk bees fly out of a cave: " + trip(level, CAVE, OPEN));
                check(failures, trip(level, OPEN, HOUSE).getFirst() == BeeVariant.COMMON, "plain bees fly to a house");
                List<BeeVariant> nether = FlightTimes.plan(s, Level.OVERWORLD, Vec3.atCenterOf(CAVE), Level.NETHER,
                    Vec3.ZERO).bees();
                check(failures, nether.equals(BeeVariant.Kind.NETHER.variants()),
                    "Nether bees fly between a cave and the Nether: " + nether);

                // the Hive Link: a player in the cave needs a Sculk bee from a hive in the open
                player.teleportTo(level, CAVE.getX() + 0.5, CAVE.getY(), CAVE.getZ() + 0.5, Set.of(), 0, 0, true);
                HiveEta.Estimate plainOnly = HiveEta.estimate(hive(BeeVariant.COMMON), player);
                check(failures, plainOnly.problem() == HiveEta.Problem.NO_BEE && plainOnly.needed() == BeeVariant.SCULK,
                    "plain bees can't bring a package into a cave: " + plainOnly);
                HiveEta.Estimate sculk = HiveEta.estimate(hive(BeeVariant.SCULK), player);
                check(failures, sculk.problem() == HiveEta.Problem.NONE, "a Sculk bee can: " + sculk);
                player.teleportTo(level, 0.5, Y + 10, -10.5, Set.of(), 0, 0, true);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();

                // live: each box's bee goes to gather nectar
                bee(level, new Vec3(2.5, Y + 3, 22.5), BeeVariant.SCULK, true).addTag("sculk");
                bee(level, new Vec3(26.5, Y + 3, 22.5), BeeVariant.COMMON, true).addTag("plain");
            });
            context.waitTicks(10);
            // fresh sensors, heard nothing yet; then the bees may fly
            server.runCommand("setblock " + SCULK_SENSOR.getX() + " " + Y1 + " " + SCULK_SENSOR.getZ() + " minecraft:sculk_sensor");
            server.runCommand("setblock " + PLAIN_SENSOR.getX() + " " + Y1 + " " + PLAIN_SENSOR.getZ() + " minecraft:sculk_sensor");
            context.waitTicks(5);
            server.runOnServer(s -> {
                for (String tag : List.of("sculk", "plain"))
                    tagged(s.overworld(), tag).setNoAi(false);
            });
            AtomicReference<String> state = new AtomicReference<>("");
            boolean done = false;
            boolean heard = false;
            // pollinating takes 400 ticks or more, and a bee may lose its flower and start over: up to 3 minutes
            for (int i = 0; i < 180 && !(done && heard); i++) {
                context.waitTicks(20);
                String now = server.computeOnServer(s -> {
                    ServerLevel level = s.overworld();
                    Bee sculk = tagged(level, "sculk");
                    return (sculk == null ? "gone" : Bees.variant(sculk) + " nectar " + sculk.hasNectar() + " flower "
                        + sculk.getSavedFlowerPos()) + "; sculk box sensor heard " + heard(level, SCULK_SENSOR)
                        + "; plain box sensor heard " + heard(level, PLAIN_SENSOR);
                });
                state.set(now);
                done = now.startsWith("SCULK nectar true");
                heard = now.endsWith("plain box sensor heard true");
                if (now.contains("sculk box sensor heard true"))
                    break;
            }
            String result = state.get();
            check(failures, result.startsWith("SCULK nectar true flower " + SCULK_SENSOR),
                "the Sculk bee gathers nectar at the sculk sensor: " + result);
            check(failures, result.contains("sculk box sensor heard false"), "the Sculk bee's sensor never heard it: " + result);
            check(failures, heard, "the plain bee's sensor heard it fly: " + result);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Sculk bee test failed: " + failures);
        LOGGER.info("Sculk bee test passed");
    }

    private static List<BeeVariant> trip(ServerLevel level, BlockPos from, BlockPos to) {
        return FlightTimes.plan(level.getServer(), level.dimension(), Vec3.atCenterOf(from), level.dimension(),
            Vec3.atCenterOf(to)).bees();
    }

    /** A hive in the open with plenty of honey and three bees of {@code variant} at home. */
    private static HiveDirectory.Entry hive(BeeVariant variant) {
        List<Integer> bees = new ArrayList<>();
        for (BeeVariant each : BeeVariant.values())
            bees.add(each == variant ? 3 : 0);
        return new HiveDirectory.Entry(GlobalPos.of(Level.OVERWORLD, OPEN), "test", true, Optional.empty(),
            List.copyOf(bees), 10_000, 10_000, Vec3.atCenterOf(OPEN).add(0, 1, 0), 0, List.of(), false, false);
    }

    private static boolean heard(ServerLevel level, BlockPos sensor) {
        return level.getBlockEntity(sensor) instanceof SculkSensorBlockEntity entity
            && entity.getLastVibrationFrequency() > 0;
    }

    private static Bee bee(ServerLevel level, Vec3 pos, BeeVariant variant, boolean still) {
        Bee bee = EntityTypes.BEE.create(level, EntitySpawnReason.COMMAND);
        bee.snapTo(pos.x, pos.y, pos.z, 0, 0);
        bee.setNoAi(still);
        level.addFreshEntity(bee);
        Bees.setVariant(bee, variant);
        return bee;
    }

    private static BeeVariant born(ServerLevel level, String tag) {
        Bee bee = tagged(level, tag);
        return bee == null ? null : Bees.variant(bee);
    }

    private static Bee tagged(ServerLevel level, String tag) {
        return level.getEntitiesOfClass(Bee.class, new AABB(-10, Y - 5, -10, 60, Y + 20, 50),
            bee -> bee.entityTags().contains(tag)).stream().findFirst().orElse(null);
    }

    private static void check(List<String> failures, boolean ok, String what) {
        if (!ok)
            failures.add(what);
    }
}
