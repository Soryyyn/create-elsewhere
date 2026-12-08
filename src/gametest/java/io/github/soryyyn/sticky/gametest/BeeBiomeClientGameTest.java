package io.github.soryyyn.sticky.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.sticky.bee.BeeFlowers;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.Bees;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Bee variants in the world: bees take the look of where they're born (desert: warm, cherry grove: cherry, plains:
 * common), babies take a parent's, Nether and End bees pollinate only their own flowers and grow nether wart, and a
 * plain bee that gathers nectar in a desert becomes a warm bee while a crimson bee stays crimson.
 */
public class BeeBiomeClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int Y = 200;
    private static final int Y1 = Y + 1;
    private static final BlockPos POPPY = new BlockPos(2, Y1, 4);
    private static final BlockPos FUNGUS = new BlockPos(6, Y1, 4);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        List<String> failures = new ArrayList<>();
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of(
                "gamerule advance_time false", "gamerule advance_weather false", "weather clear", "time set 6000",
                "fill -1 " + Y + " -1 9 " + (Y + 8) + " 9 minecraft:air",
                "fillbiome 0 " + Y + " 0 8 " + (Y + 8) + " 8 minecraft:desert",
                "fillbiome 20 " + Y + " 0 24 " + (Y + 4) + " 4 minecraft:cherry_grove",
                "fillbiome 40 " + Y + " 0 44 " + (Y + 4) + " 4 minecraft:plains",
                // a glass box in the desert, a poppy and a crimson fungus on grass
                "fill -1 " + Y + " -1 9 " + (Y + 6) + " 9 minecraft:glass hollow",
                "fill 0 " + Y + " 0 8 " + Y + " 8 minecraft:grass_block",
                "setblock " + POPPY.getX() + " " + Y1 + " " + POPPY.getZ() + " minecraft:poppy",
                "setblock " + FUNGUS.getX() + " " + Y1 + " " + FUNGUS.getZ() + " minecraft:crimson_fungus",
                "setblock 4 " + Y + " 8 minecraft:soul_sand",
                "setblock 4 " + Y1 + " 8 minecraft:nether_wart",
                "summon minecraft:bee 22 " + (Y + 2) + " 2 {NoAI:1b,Tags:[\"cherry\"]}",
                "summon minecraft:bee 42 " + (Y + 2) + " 2 {NoAI:1b,Tags:[\"plains\"]}",
                "summon minecraft:bee 4 " + (Y + 5) + " 1 {NoAI:1b,Tags:[\"desert\"]}"))
                server.runCommand(command);
            context.waitTicks(5);
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                check(failures, born(level, "desert") == BeeVariant.WARM, "a bee born in a desert is warm: " + born(level, "desert"));
                check(failures, born(level, "cherry") == BeeVariant.CHERRY, "a bee born in a cherry grove is cherry: " + born(level, "cherry"));
                check(failures, born(level, "plains") == BeeVariant.COMMON, "a bee born in plains is common: " + born(level, "plains"));

                Bee crimson = bee(level, new Vec3(30, Y + 2, 30), BeeVariant.CRIMSON, true);
                Bee partner = bee(level, new Vec3(31, Y + 2, 30), BeeVariant.CRIMSON, true);
                Bee baby = crimson.getBreedOffspring(level, partner);
                check(failures, baby != null && Bees.variant(baby) == BeeVariant.CRIMSON, "two crimson bees have a crimson baby");

                Bee warped = bee(level, new Vec3(32, Y + 2, 30), BeeVariant.WARPED, true);
                Bee end = bee(level, new Vec3(33, Y + 2, 30), BeeVariant.END, true);
                Bee warm = bee(level, new Vec3(34, Y + 2, 30), BeeVariant.WARM, true);
                check(failures, BeeFlowers.attracts(crimson, Blocks.CRIMSON_FUNGUS.defaultBlockState())
                    && BeeFlowers.attracts(crimson, Blocks.CRIMSON_ROOTS.defaultBlockState())
                    && !BeeFlowers.attracts(crimson, Blocks.POPPY.defaultBlockState())
                    && !BeeFlowers.attracts(crimson, Blocks.WARPED_FUNGUS.defaultBlockState()), "crimson bees like crimson fungus and roots only");
                check(failures, BeeFlowers.attracts(warped, Blocks.WARPED_FUNGUS.defaultBlockState())
                    && BeeFlowers.attracts(warped, Blocks.NETHER_SPROUTS.defaultBlockState())
                    && !BeeFlowers.attracts(warped, Blocks.CRIMSON_FUNGUS.defaultBlockState()), "warped bees like warped fungus, roots and sprouts");
                check(failures, BeeFlowers.attracts(end, Blocks.CHORUS_FLOWER.defaultBlockState())
                    && !BeeFlowers.attracts(end, Blocks.POPPY.defaultBlockState()), "End bees like chorus flowers only");
                check(failures, BeeFlowers.attracts(warm, Blocks.POPPY.defaultBlockState())
                    && !BeeFlowers.attracts(warm, Blocks.CRIMSON_FUNGUS.defaultBlockState()), "warm bees like the flowers plain bees like");
                for (Bee bee : List.of(crimson, partner, warped, end, warm))
                    bee.discard();

                BlockPos wart = new BlockPos(4, Y1, 8);
                BeeFlowers.grow(level, wart, level.getBlockState(wart));
                check(failures, level.getBlockState(wart).getValue(NetherWartBlock.AGE) == 1, "a Nether bee grows nether wart");

                // in the box: a plain bee and a crimson bee go gather nectar
                bee(level, new Vec3(3.5, Y + 3, 2.5), BeeVariant.COMMON, false).addTag("gatherer");
                bee(level, new Vec3(5.5, Y + 3, 6.5), BeeVariant.CRIMSON, false).addTag("nether");
            });
            AtomicReference<String> state = new AtomicReference<>("");
            boolean done = false;
            // pollinating takes 400 ticks or more, and a bee may lose its flower and start over: up to 3 minutes
            for (int i = 0; i < 180 && !done; i++) {
                context.waitTicks(20);
                done = server.computeOnServer(s -> {
                    Bee gatherer = tagged(s.overworld(), "gatherer");
                    Bee nether = tagged(s.overworld(), "nether");
                    state.set("plain bee: " + (gatherer == null ? "gone" : Bees.variant(gatherer) + " nectar " + gatherer.hasNectar()
                        + " flower " + gatherer.getSavedFlowerPos()) + "; crimson bee: " + (nether == null ? "gone"
                        : Bees.variant(nether) + " nectar " + nether.hasNectar() + " flower " + nether.getSavedFlowerPos()));
                    return gatherer != null && gatherer.hasNectar() && nether != null && nether.hasNectar();
                });
            }
            String result = state.get();
            check(failures, done, "both bees gather nectar: " + result);
            check(failures, result.startsWith("plain bee: WARM nectar true flower " + POPPY), "the plain bee gathers at the poppy and turns warm: " + result);
            check(failures, result.contains("crimson bee: CRIMSON nectar true flower " + FUNGUS), "the crimson bee gathers at the fungus and stays crimson: " + result);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Bee biome test failed: " + failures);
        LOGGER.info("Bee biome test passed");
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
        return level.getEntitiesOfClass(Bee.class, new AABB(-10, Y - 5, -10, 60, Y + 20, 40),
            bee -> bee.entityTags().contains(tag)).stream().findFirst().orElse(null);
    }

    private static void check(List<String> failures, boolean ok, String what) {
        if (!ok)
            failures.add(what);
    }
}
