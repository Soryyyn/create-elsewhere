package io.github.soryyyn.elsewhere.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.fluids.transfer.FluidDrainingBehaviour;
import io.github.soryyyn.elsewhere.end.GloamPoolFeature;
import io.github.soryyyn.elsewhere.end.UmbraGrove;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.ElsewhereBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import org.slf4j.Logger;

/**
 * The Umbra Grove: the biome is registered and on the End's outer islands, its features place on a test platform of
 * End stone under Umbra Grass (a Gloam pool, ruin pieces, an Umbra tree), and a Hose Pulley pumps a Gloam pool
 * forever while it drains a small lava pool. Then the test finds the nearest grove in the End, checks its
 * ground is Umbra Grass with trees on it, and takes the screenshot umbra_grove in its middle, fog and all.
 */
public class UmbraGroveClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** The platform's top, Umbra Grass on End stone, from -30 to 30 on x and z. */
    private static final int Y = 150;
    private static final BlockPos POOL = new BlockPos(-15, Y + 1, -15);
    private static final BlockPos PUMPED_POOL = new BlockPos(15, Y + 1, -15);
    /** Lava, not water: water would make new sources where it is pumped. */
    private static final BlockPos LAVA = new BlockPos(0, Y - 1, 15);
    private static final BlockPos TREE = new BlockPos(-25, Y + 1, 13);
    /** How far round the grove found in the End the test looks. */
    private static final int SCAN = 64;
    private static final Predicate<BlockState> VESTIGE = state -> state.is(ElsewhereBlocks.VESTIGE_BLOCK)
        || state.is(ElsewhereBlocks.VESTIGE_PILLAR) || state.is(ElsewhereBlocks.VESTIGE_SLAB)
        || state.is(ElsewhereBlocks.VESTIGE_BRICKS) || state.is(ElsewhereBlocks.CRACKED_VESTIGE_BRICKS)
        || state.is(ElsewhereBlocks.VESTIGE_BRICK_SLAB) || state.is(ElsewhereBlocks.VESTIGE_BRICK_STAIRS)
        || state.is(ElsewhereBlocks.CARVED_VESTIGE);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        List<String> failures = new ArrayList<>();
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false",
                "weather clear", "time set 6000", "gamemode creative @a"))
                server.runCommand(command);
            // in slabs of 4, under the fill command's limit: End stone up to Y, air above
            for (int y = Y - 8; y <= Y + 25; y += 4)
                server.runCommand("fill -30 " + y + " -30 30 " + (y + 3) + " 30 "
                    + (y < Y ? "minecraft:end_stone" : "minecraft:air"));
            server.runCommand("fill -30 " + Y + " -30 30 " + Y + " 30 create_elsewhere:umbra_grass");
            // the lava pool: 7 by 7, one deep, sunk into the platform
            server.runCommand("fill " + (LAVA.getX() - 3) + " " + (Y - 1) + " " + (LAVA.getZ() - 3) + " "
                + (LAVA.getX() + 3) + " " + Y + " " + (LAVA.getZ() + 3) + " minecraft:air");
            server.runCommand("fill " + (LAVA.getX() - 3) + " " + (Y - 1) + " " + (LAVA.getZ() - 3) + " "
                + (LAVA.getX() + 3) + " " + (Y - 1) + " " + (LAVA.getZ() + 3) + " minecraft:lava");
            context.waitTicks(5);
            server.runOnServer(s -> {
                registered(failures, s);
                pool(failures, s);
                place(failures, s, "gloam_pool", PUMPED_POOL);
                ruins(failures, s);
                tree(failures, s);
                for (BlockPos root : List.of(PUMPED_POOL.below(2), LAVA))
                    s.overworld().setBlockAndUpdate(root.atY(Y + 3), AllBlocks.HOSE_PULLEY.defaultBlockState());
            });
            hosePulley(failures, context, server);
            endScreenshot(failures, context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Umbra Grove test failed: " + failures);
        LOGGER.info("Umbra Grove test passed");
    }

    /** The biome is in the registry, and the End's biome source can make it. */
    private static void registered(List<String> failures, MinecraftServer server) {
        check(failures, server.registryAccess().lookupOrThrow(Registries.BIOME).get(UmbraGrove.BIOME).isPresent(),
            "the Umbra Grove is in the biome registry");
        Set<Holder<Biome>> possible = server.getLevel(Level.END).getChunkSource().getGenerator().getBiomeSource()
            .possibleBiomes();
        check(failures, possible.stream().anyMatch(biome -> biome.is(UmbraGrove.BIOME)),
            "the End's biome source can make the Umbra Grove: " + possible.size() + " biomes");
    }

    /** {@code /place feature create_elsewhere:<feature>} at {@code pos}; whether it placed. */
    private static boolean place(List<String> failures, MinecraftServer server, String feature, BlockPos pos) {
        String command = "place feature create_elsewhere:" + feature + " " + pos.getX() + " " + pos.getY() + " "
            + pos.getZ();
        try {
            int result = server.getCommands().getDispatcher().execute(command, server.createCommandSourceStack());
            check(failures, result > 0, "/" + command + " places it");
            return result > 0;
        } catch (CommandSyntaxException e) {
            check(failures, false, "/" + command + " places it: " + e.getMessage());
            return false;
        }
    }

    /** A Gloam pool sinks into the ground: Gloam a block below the grass, at least its smallest surface. */
    private static void pool(List<String> failures, MinecraftServer server) {
        ServerLevel level = server.overworld();
        place(failures, server, "gloam_pool", POOL);
        int surface = count(level, POOL.offset(-12, -2, -12), POOL.offset(12, -2, 12), ElsewhereFluids.GLOAM);
        int all = count(level, POOL.offset(-12, -5, -12), POOL.offset(12, 0, 12), ElsewhereFluids.GLOAM);
        check(failures, surface >= GloamPoolFeature.MIN_SURFACE && all > surface,
            "the pool is Gloam, " + surface + " on top, " + all + " in all");
        check(failures, count(level, POOL.offset(-12, -1, -12), POOL.offset(12, 3, 12), ElsewhereFluids.GLOAM) == 0,
            "the pool's surface is below the ground around it");
    }

    private static int count(ServerLevel level, BlockPos from, BlockPos to, net.minecraft.world.level.material.Fluid fluid) {
        return (int) BlockPos.betweenClosedStream(from, to)
            .filter(pos -> level.getFluidState(pos).isSourceOfType(fluid)).count();
    }

    /** Ruin pieces in a row: each one puts some Vestige on the platform. */
    private static void ruins(List<String> failures, MinecraftServer server) {
        ServerLevel level = server.overworld();
        int before = 0;
        for (int i = 0; i < 12; i++) {
            BlockPos at = new BlockPos(-25 + 10 * (i % 6), Y + 1, i < 6 ? 0 : 26);
            if (!place(failures, server, "vestige_ruin", at))
                continue;
            int now = (int) BlockPos.betweenClosedStream(new BlockPos(-30, Y - 2, -30), new BlockPos(30, Y + 8, 30))
                .filter(pos -> VESTIGE.test(level.getBlockState(pos))).count();
            check(failures, now > before, "ruin piece " + i + " adds Vestige: " + (now - before) + " blocks");
            before = now;
        }
    }

    private static void tree(List<String> failures, MinecraftServer server) {
        ServerLevel level = server.overworld();
        place(failures, server, "umbra_tree", TREE);
        long logs = BlockPos.betweenClosedStream(TREE.offset(-3, 0, -3), TREE.offset(3, 20, 3))
            .filter(pos -> level.getBlockState(pos).is(ElsewhereBlocks.UMBRA_LOG)).count();
        check(failures, logs >= 8, "an Umbra tree grows on the Umbra Grass: " + logs + " logs");
    }

    /**
     * Through Create's own draining behaviour of a Hose Pulley: the Gloam pool counts as infinite and keeps every block
     * while it is pumped; a lava pool of 49 blocks is far under Create's threshold and goes down.
     */
    private static void hosePulley(List<String> failures, ClientGameTestContext context, TestServerContext server) {
        BlockPos gloamRoot = PUMPED_POOL.below(2);
        int[] before = server.computeOnServer(s -> new int[] {
            count(s.overworld(), gloamRoot.offset(-12, -3, -12), gloamRoot.offset(12, 0, 12), ElsewhereFluids.GLOAM),
            count(s.overworld(), LAVA.offset(-3, 0, -3), LAVA.offset(3, 0, 3), Fluids.LAVA)});
        // pulling sets the root, the next tick checks it, the next pull starts the search, ticks run it
        for (int i = 0; i < 6; i++) {
            server.runOnServer(s -> {
                for (BlockPos root : List.of(gloamRoot, LAVA))
                    drainer(s, root).pullNext(root, true);
            });
            context.waitTicks(10);
        }
        boolean[] infinite = server.computeOnServer(s -> new boolean[] {drainer(s, gloamRoot).isInfinite(),
            drainer(s, LAVA).isInfinite()});
        check(failures, infinite[0], "a Hose Pulley finds the Gloam pool infinite (" + before[0] + " blocks)");
        check(failures, !infinite[1], "it doesn't find 49 lava blocks infinite");
        // 400 ticks: past Create's revalidation (every 160 ticks), which must keep the Gloam infinite too
        for (int i = 0; i < 40; i++) {
            server.runOnServer(s -> {
                for (BlockPos root : List.of(gloamRoot, LAVA))
                    drainer(s, root).pullNext(root, false);
            });
            context.waitTicks(10);
        }
        int[] after = server.computeOnServer(s -> new int[] {
            count(s.overworld(), gloamRoot.offset(-12, -3, -12), gloamRoot.offset(12, 0, 12), ElsewhereFluids.GLOAM),
            count(s.overworld(), LAVA.offset(-3, 0, -3), LAVA.offset(3, 0, 3), Fluids.LAVA)});
        check(failures, after[0] == before[0] && server.computeOnServer(s -> drainer(s, gloamRoot).isInfinite()),
            "pumping keeps the Gloam pool full and infinite: " + before[0] + " -> " + after[0]);
        check(failures, after[1] < before[1], "pumping lowers the lava pool: " + before[1] + " -> " + after[1]);
    }

    private static FluidDrainingBehaviour drainer(MinecraftServer server, BlockPos root) {
        return BlockEntityBehaviour.get(server.overworld(), root.atY(Y + 3), FluidDrainingBehaviour.TYPE);
    }

    /**
     * The nearest Umbra Grove in the End: its ground is Umbra Grass, and from above a Gloam pool if one is near (else
     * the grove's middle) it looks like the screenshot umbra_grove.
     */
    private static void endScreenshot(List<String> failures, ClientGameTestContext context, TestServerContext server) {
        BlockPos found = server.computeOnServer(s -> {
            Pair<BlockPos, Holder<Biome>> grove = s.getLevel(Level.END).findClosestBiome3d(
                biome -> biome.is(UmbraGrove.BIOME), new BlockPos(0, 64, 0), 6400, 32, 64);
            return grove == null ? null : grove.getFirst();
        });
        check(failures, found != null, "/locate finds an Umbra Grove in the End: " + found);
        if (found == null)
            return;
        BlockPos middle = server.computeOnServer(s -> middleOf(s.getLevel(Level.END), found));
        server.runCommand("gamemode spectator @a");
        server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().teleportTo(s.getLevel(Level.END),
            middle.getX() + 0.5, 120, middle.getZ() + 0.5, Set.of(), 0, 30, true));
        context.waitTicks(60);
        // round its middle: the grove's ground, its trees, ruins and pools, and where to look from (south of the most
        // open pool, else the middle of what is grove)
        BlockPos target = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (int cx = (middle.getX() - SCAN) >> 4; cx <= (middle.getX() + SCAN) >> 4; cx++)
                for (int cz = (middle.getZ() - SCAN) >> 4; cz <= (middle.getZ() + SCAN) >> 4; cz++)
                    end.getChunk(cx, cz);
            int columns = 0;
            int ground = 0;
            int grass = 0;
            int trees = 0;
            int ruins = 0;
            int gloam = 0;
            List<BlockPos> pools = new ArrayList<>();
            long sumX = 0;
            long sumZ = 0;
            for (int x = middle.getX() - SCAN; x <= middle.getX() + SCAN; x++) {
                for (int z = middle.getZ() - SCAN; z <= middle.getZ() + SCAN; z++) {
                    BlockPos top = new BlockPos(x, end.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                    if (top.getY() <= end.getMinY() || !end.getBiome(top).is(UmbraGrove.BIOME))
                        continue;
                    columns++;
                    sumX += x;
                    sumZ += z;
                    BlockState state = end.getBlockState(top);
                    if (end.getFluidState(top).isSourceOfType(ElsewhereFluids.GLOAM)) {
                        gloam++;
                        pools.add(top);
                    }
                    else if (state.is(ElsewhereBlocks.UMBRA_LOG) || state.is(ElsewhereBlocks.UMBRA_LEAVES))
                        trees++;
                    else if (state.is(Blocks.END_STONE) || state.is(ElsewhereBlocks.UMBRA_GRASS)) {
                        ground++;
                        if (state.is(ElsewhereBlocks.UMBRA_GRASS))
                            grass++;
                    } else if (VESTIGE.test(state))
                        ruins++;
                }
            }
            LOGGER.info("grove round {}: {} columns, {} ground ({} Umbra Grass), {} under Umbra trees, {} Vestige, {} Gloam",
                middle, columns, ground, grass, trees, ruins, gloam);
            check(failures, ground > 0 && grass * 10 > ground * 9,
                "the grove's ground is Umbra Grass: " + grass + " of " + ground);
            check(failures, trees > 0, "Umbra trees grow in the grove: " + trees + " columns under them");
            // the Gloam seen from above with the most of it round it: a pool no tree hides
            BlockPos pool = pools.stream().max(java.util.Comparator.comparingLong(
                at -> pools.stream().filter(other -> other.distSqr(at) <= 16).count())).orElse(null);
            if (pool != null)
                return pool.south(10);
            if (columns == 0)
                return middle.atY(60);
            int x = (int) (sumX / columns);
            int z = (int) (sumZ / columns);
            return new BlockPos(x, end.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        });
        context.runOnClient(mc -> {
            if (!mc.gui.hud.isHidden())
                mc.gui.hud.toggle();
        });
        server.runOnServer(s -> {
            ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
            player.teleportTo(s.getLevel(Level.END), target.getX() + 0.5, Math.max(target.getY(), 40) + 14.0,
                target.getZ() + 0.5, Set.of(), 180, 50, true);
        });
        context.waitTicks(200);
        context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
        context.takeScreenshot("umbra_grove");
        context.runOnClient(mc -> {
            if (mc.gui.hud.isHidden())
                mc.gui.hud.toggle();
        });
    }

    /**
     * The point of the grove round {@code found} furthest inside it: from the biomes alone (no chunks), every 16 blocks
     * within 320, the one with the most grove within 48 blocks.
     */
    private static BlockPos middleOf(ServerLevel end, BlockPos found) {
        int cells = 20;
        boolean[][] grove = new boolean[2 * cells + 1][2 * cells + 1];
        for (int i = -cells; i <= cells; i++)
            for (int j = -cells; j <= cells; j++)
                grove[i + cells][j + cells] = end.getUncachedNoiseBiome((found.getX() + 16 * i) >> 2, 64 >> 2,
                    (found.getZ() + 16 * j) >> 2).is(UmbraGrove.BIOME);
        BlockPos best = found;
        int bestCount = -1;
        for (int i = -cells; i <= cells; i++) {
            for (int j = -cells; j <= cells; j++) {
                if (!grove[i + cells][j + cells])
                    continue;
                int count = 0;
                for (int a = Math.max(-cells, i - 3); a <= Math.min(cells, i + 3); a++)
                    for (int b = Math.max(-cells, j - 3); b <= Math.min(cells, j + 3); b++)
                        if (grove[a + cells][b + cells])
                            count++;
                if (count > bestCount) {
                    bestCount = count;
                    best = found.offset(16 * i, 0, 16 * j);
                }
            }
        }
        LOGGER.info("the grove's middle near {}: {} ({} of 49 round it grove)", found, best, bestCount);
        return best;
    }

    private static void check(List<String> failures, boolean ok, String what) {
        if (ok)
            LOGGER.info("ok: {}", what);
        else {
            LOGGER.error("FAILED: {}", what);
            failures.add(what);
        }
    }
}
