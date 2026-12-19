package io.github.soryyyn.elsewhere.gametest;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.end.EndGround;
import io.github.soryyyn.elsewhere.end.EndLand;
import io.github.soryyyn.elsewhere.end.UpwellBlockEntity;
import io.github.soryyyn.elsewhere.end.world.FallenWellPiece;
import io.github.soryyyn.elsewhere.end.world.FallenWellStructure;
import io.github.soryyyn.elsewhere.registry.EndBlocks;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.TheEndGatewayBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Three biomes generate in the outer End, in regions of their own, next to vanilla's. Each has its turf on the ground with grass,
 * bells, petals and trees, chorus plants, and its ruins, spires or steps, under the End's own sky. Fallen wells stand in the Ruins where
 * {@code /locate} says. Gateways into them lead to the ground.
 */
public class EndBiomesClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** How far round a fallen well, and round the middle of the biome, the test counts blocks. */
    private static final int ROUND = 32, WIDE = 80, VIEW = 13;

    private static final Map<EndLand, Set<Block>> OF_STONE = Map.of(
        EndLand.RUINS, Set.of(EndBlocks.FALLSTONE.bricks(), EndBlocks.FALLSTONE.crackedBricks(), EndBlocks.FALLSTONE.pillar()),
        EndLand.SPIRES, Set.of(EndBlocks.SPIRESTONE.stone()), EndLand.STEPS, Set.of(EndBlocks.STEPSTONE.pillar()));

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        int distance = context.computeOnClient(mc -> mc.options.renderDistance().get());
        context.runOnClient(mc -> {
            mc.options.renderDistance().set(14);
            if (!mc.gui.hud.isHidden())
                mc.gui.hud.toggle();
        });
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true)
            .adjustSettings(creator -> creator.setGenerateStructures(true)).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule spawn_mobs false", "gamemode spectator @a"))
                server.runCommand(command);
            server.runOnServer(this::shares);
            for (EndLand land : EndLand.values()) {
                BlockPos found = biome(context, server, land);
                if (found != null && land == EndLand.RUINS) {
                    fallenWell(context, server, found);
                    gateways(server, found);
                }
            }
        } finally {
            context.runOnClient(mc -> {
                mc.options.renderDistance().set(distance);
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("End biomes test failed: " + failures);
        LOGGER.info("End biomes test passed");
    }

    /** How much of the outer islands each biome has, over an area with many of them. */
    private void shares(MinecraftServer server) {
        // Arrange
        ServerLevel end = server.getLevel(Level.END);
        Map<EndLand, Integer> ours = new EnumMap<>(EndLand.class);
        int vanilla = 0;

        // Act
        for (int x = -12000; x <= 12000; x += 160)
            for (int z = -12000; z <= 12000; z += 160) {
                Holder<Biome> biome = end.getUncachedNoiseBiome(x >> 2, 16, z >> 2);
                EndLand land = EndLand.of(biome);
                if (land != null)
                    ours.merge(land, 1, Integer::sum);
                else if (biome.is(Biomes.END_HIGHLANDS) || biome.is(Biomes.END_MIDLANDS) || biome.is(Biomes.END_BARRENS))
                    vanilla++;
            }

        // Assert
        int all = vanilla + ours.values().stream().mapToInt(Integer::intValue).sum();
        for (EndLand land : EndLand.values()) {
            int share = Math.round(100F * ours.getOrDefault(land, 0) / all);
            check(share >= 8 && share <= 25, land + " are " + share + "% of the outer islands");
        }
        check(vanilla * 100 / all >= 40, "vanilla's biomes keep " + vanilla * 100 / all + "%");
    }

    private @Nullable BlockPos biome(ClientGameTestContext context, TestServerContext server, EndLand land) {
        // Arrange
        BlockPos found = server.computeOnServer(s -> {
            Pair<BlockPos, Holder<Biome>> nearest = s.getLevel(Level.END).findClosestBiome3d(
                biome -> biome.is(land.biome), new BlockPos(0, 64, 0), 6400, 32, 64);
            return nearest == null ? null : nearest.getFirst();
        });
        check(found != null, "/locate finds the " + land + " in the End: " + found);
        if (found == null)
            return null;
        BlockPos middle = server.computeOnServer(s -> middleOf(s.getLevel(Level.END), found, land));

        // Act
        look(context, server, middle.atY(84), 0, 20);

        // Assert
        check(server.computeOnServer(s -> biome(s, land.biome).getAttributes().keySet()
            .equals(biome(s, Biomes.END_HIGHLANDS).getAttributes().keySet())),
            "like the End highlands, the " + land + " have no sky, light, fog or sound of their own");
        Map<Block, Integer> ground = server.computeOnServer(s -> ground(s.getLevel(Level.END), middle, land));
        int columns = ground.values().stream().mapToInt(Integer::intValue).sum();
        int turf = Math.round(100F * ground.getOrDefault(land.blocks.turf(), 0) / Math.max(1, columns));
        check(columns > 1000 && turf >= 80, turf + "% of the ground is turf, of " + columns + " columns");
        Map<Block, Integer> blocks = server.computeOnServer(s -> blocks(s.getLevel(Level.END), middle));
        check(blocks.getOrDefault(Blocks.CHORUS_PLANT, 0) > 20, "chorus plants grow on it: " + blocks.get(Blocks.CHORUS_PLANT));
        int grass = blocks.getOrDefault(land.blocks.grass(), 0), under = blocks.getOrDefault(land.blocks.turf(), 1);
        check(grass > under / 5 && grass < under, "grass grows on it: " + grass + " on " + under + " blocks of turf");
        for (Block block : List.of(land.blocks.bell(), land.blocks.petals(), land.blocks.leaves(), land.blocks.bloom()))
            check(blocks.getOrDefault(block, 0) > 50, block + " grows there: " + blocks.get(block));
        int thorns = blocks.getOrDefault(EndBlocks.GLOAMTHORN, 0);
        check(land == EndLand.SPIRES ? thorns > 10 : thorns == 0, thorns + " Gloamthorns stand there");
        Map<BlockPos, Integer> standing = server.computeOnServer(s -> standing(s.getLevel(Level.END), middle, land));
        int built = standing.values().stream().mapToInt(Integer::intValue).sum();
        check(built > 200, "its ruins, spires or steps stand on it: " + built + " blocks over the ground");
        String name = land.name().toLowerCase(Locale.ROOT);
        for (int side = 0; side < 4; side += 2) {
            look(context, server, middle.atY(84), side * 90, 15);
            context.takeScreenshot("end_" + name + "_" + side);
        }
        BlockPos near = standing.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(middle);
        look(context, server, near.offset(-16, 4, -16), -45, -5);
        context.takeScreenshot("end_" + name + "_near");
        BlockPos tree = server.computeOnServer(s -> treeInView(s.getLevel(Level.END), middle, land));
        check(tree != null, "a tree stands in the open: " + tree);
        if (tree != null) {
            look(context, server, tree.offset(-VIEW, 0, -VIEW), -45, 5);
            context.takeScreenshot("end_" + name + "_tree");
        }
        return middle;
    }

    private static Biome biome(MinecraftServer server, ResourceKey<Biome> key) {
        return server.registryAccess().lookupOrThrow(Registries.BIOME).getValueOrThrow(key);
    }

    /** How much of what is on top of the terrain in the biome, without what stands on it. */
    private static Map<Block, Integer> ground(ServerLevel level, BlockPos middle, EndLand land) {
        Map<Block, Integer> ground = new HashMap<>();
        for (int x = middle.getX() - WIDE; x <= middle.getX() + WIDE; x += 2)
            for (int z = middle.getZ() - WIDE; z <= middle.getZ() + WIDE; z += 2) {
                BlockPos top = new BlockPos(x, EndGround.height(level, x, z), z);
                if (top.getY() >= EndGround.NONE_BELOW && level.getBiome(top).is(land.biome))
                    ground.merge(level.getBlockState(top).getBlock(), 1, Integer::sum);
            }
        return ground;
    }

    private static Map<Block, Integer> blocks(ServerLevel level, BlockPos middle) {
        Map<Block, Integer> blocks = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-WIDE, 0, -WIDE).atY(20), middle.offset(WIDE, 0, WIDE).atY(140)))
            blocks.merge(level.getBlockState(pos).getBlock(), 1, Integer::sum);
        return blocks;
    }

    /** Where its stone stands on the ground, and how many blocks of it. */
    private static Map<BlockPos, Integer> standing(ServerLevel level, BlockPos middle, EndLand land) {
        Map<BlockPos, Integer> standing = new HashMap<>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = middle.getX() - WIDE; x <= middle.getX() + WIDE; x += 2)
            for (int z = middle.getZ() - WIDE; z <= middle.getZ() + WIDE; z += 2) {
                int ground = EndGround.height(level, x, z), high = 0;
                for (int y = ground + 1; ground >= EndGround.NONE_BELOW && y < ground + 60; y++)
                    if (OF_STONE.get(land).contains(level.getBlockState(pos.set(x, y, z)).getBlock()))
                        high++;
                if (high > 0)
                    standing.put(new BlockPos(x, ground, z), high);
            }
        return standing;
    }

    /** The leaves of one with nothing between them and {@link #VIEW} blocks to the north west. */
    private static @Nullable BlockPos treeInView(ServerLevel level, BlockPos middle, EndLand land) {
        for (BlockPos pos : find(level, middle, WIDE, land.blocks.leaves())) {
            BlockPos from = pos.offset(-VIEW, 0, -VIEW);
            boolean clear = level.getBlockState(pos.above(8)).isAir() && EndGround.height(level, from.getX(), from.getZ()) > pos.getY() - 9;
            for (int step = 1; step <= VIEW; step++)
                for (int up = -2; up <= 2; up++)
                    clear &= step == 1 && up != 0 || level.getBlockState(pos.offset(-step, up, -step)).isAir();
            if (clear)
                return pos;
        }
        return null;
    }

    /** The nearest one, as it generated. */
    private void fallenWell(ClientGameTestContext context, TestServerContext server, BlockPos near) {
        // Arrange
        BlockPos at = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            Holder<Structure> structure = s.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE, CreateElsewhere.asResource("fallen_well")));
            Pair<BlockPos, Holder<Structure>> found = end.getChunkSource().getGenerator().findNearestMapStructure(end,
                HolderSet.direct(structure), near, 100, false);
            return found == null ? null : found.getFirst();
        });
        check(at != null, "there is a fallen well in the End");
        if (at == null)
            return;
        LOGGER.info("A fallen well at {}, {} blocks away", at, (int) Math.sqrt(at.atY(64).distSqr(near.atY(64))));

        // Act
        look(context, server, at.atY(100), 0, 90);
        BlockPos middle = at.offset(8, 0, 8);
        int ground = server.computeOnServer(s -> s.getLevel(Level.END)
            .getHeight(Heightmap.Types.MOTION_BLOCKING, middle.getX() + 15, middle.getZ() + 15));

        // Assert
        List<BlockPos> upwells = server.computeOnServer(s -> find(s.getLevel(Level.END), middle, ROUND, EndBlocks.UPWELL));
        check(upwells.size() == 1, "it has an Upwell: " + upwells);
        for (int side = 0; side < 2; side++) {
            float turn = 35 + side * 180;
            double x = middle.getX() + Mth.sin(turn * Mth.DEG_TO_RAD) * 38;
            double z = middle.getZ() - Mth.cos(turn * Mth.DEG_TO_RAD) * 38;
            look(context, server, BlockPos.containing(x, Math.max(ground, 50) + 14, z), turn, -5);
            context.takeScreenshot("ruins_fallen_well_" + side);
        }
        server.runOnServer(s -> saved(s, middle));
        List<BlockPos> chests = server.computeOnServer(s -> find(s.getLevel(Level.END), middle, ROUND, Blocks.CHEST));
        check(chests.size() == 1, "it has a chest: " + chests);
        for (BlockPos chest : chests)
            chest(context, server, chest);
        for (BlockPos upwell : upwells) {
            int high = server.computeOnServer(s -> s.getLevel(Level.END).getBlockEntity(upwell) instanceof UpwellBlockEntity
                entity ? entity.height() : -1);
            check(high == ElsewhereConfig.UPWELL_BLOCKS, "nothing is in the way of the well's current: " + high);
            look(context, server, upwell.above(2), 0, -75);
            context.takeScreenshot("ruins_well_shaft");
        }
    }

    private void chest(ClientGameTestContext context, TestServerContext server, BlockPos chest) {
        // Act
        int[] loot = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            if (!(end.getBlockEntity(chest) instanceof ChestBlockEntity entity) || entity.getLootTable() != FallenWellPiece.LOOT)
                return new int[]{0, 0};
            Direction front = end.getBlockState(chest).getValue(ChestBlock.FACING);
            LootTable table = s.reloadableRegistries().getLootTable(FallenWellPiece.LOOT);
            return new int[]{table.getRandomItems(new LootParams.Builder(end).withParameter(LootContextParams.ORIGIN,
                Vec3.atCenterOf(chest)).create(LootContextParamSets.CHEST)).size(), front.ordinal()};
        });

        // Assert
        check(loot[0] >= 4, "the chest has loot: " + loot[0] + " stacks");
        Direction front = Direction.values()[loot[1]];
        look(context, server, chest.relative(front, 5), front.getOpposite().toYRot(), 5);
        context.takeScreenshot("ruins_fallen_well_chest");
    }

    /** The first gateways with their exit in one of the biomes, from the direction of one on. */
    private void gateways(TestServerContext server, BlockPos found) {
        List<String> exits = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            List<String> into = new ArrayList<>();
            double towards = Math.atan2(found.getZ(), found.getX());
            for (int i = 0; i < 40 && into.size() < 5; i++) {
                // Arrange
                double turn = towards + (i + 1) / 2 * (i % 2 == 0 ? 0.07 : -0.07);
                BlockPos from = BlockPos.containing(Math.cos(turn) * 96, 75, Math.sin(turn) * 96);
                end.setBlockAndUpdate(from, Blocks.END_GATEWAY.defaultBlockState());

                // Act
                TheEndGatewayBlockEntity gateway = (TheEndGatewayBlockEntity) end.getBlockEntity(from);
                Vec3 to = gateway.getPortalPosition(end, from);

                // Assert
                BlockPos at = BlockPos.containing(to);
                EndLand land = gateway.saveWithoutMetadata(s.registryAccess()).read("exit_portal", BlockPos.CODEC)
                    .map(exit -> EndLand.of(end.getBiome(exit))).orElse(null);
                if (land == null)
                    continue;
                int over = at.getY() - 1 - EndGround.height(end, at.getX(), at.getZ());
                into.add((Math.abs(over) <= 2 && end.getBlockState(at.below()).isSolidRender() ? "ok " : "not ok ")
                    + over + " blocks over the ground of the " + land + " at " + at + ", on " + end.getBlockState(at.below()).getBlock());
            }
            return into;
        });
        check(exits.size() >= 3 && exits.stream().allMatch(exit -> exit.startsWith("ok")),
            "gateways into the biomes lead to the ground: " + exits);
    }

    /** A ruin on a chunk that was saved half made is the same when it loads. */
    private void saved(MinecraftServer server, BlockPos middle) {
        // Arrange
        ServerLevel end = server.getLevel(Level.END);
        StructureStart start = end.structureManager().startsForStructure(SectionPos.blockToSectionCoord(middle.getX()),
            SectionPos.blockToSectionCoord(middle.getZ()), structure -> structure instanceof FallenWellStructure).getFirst();
        StructurePieceSerializationContext context = StructurePieceSerializationContext.fromLevel(end);

        // Act
        StructureStart loaded = StructureStart.loadStaticStart(context, start.createTag(context, start.getChunkPos()), end.getSeed());

        // Assert
        check(loaded != null && loaded.getBoundingBox().equals(start.getBoundingBox())
            && ((FallenWellPiece) loaded.getPieces().getFirst()).isSame((FallenWellPiece) start.getPieces().getFirst()),
            "it is the same after loading");
    }

    private static List<BlockPos> find(ServerLevel level, BlockPos middle, int round, Block block) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-round, 0, -round).atY(20), middle.offset(round, 0, round).atY(140)))
            if (level.getBlockState(pos).is(block))
                found.add(pos.immutable());
        return found;
    }

    private static void look(ClientGameTestContext context, TestServerContext server, BlockPos from, float yaw, float pitch) {
        server.runOnServer(s -> player(s).teleportTo(s.getLevel(Level.END), from.getX() + 0.5, from.getY(),
            from.getZ() + 0.5, Set.of(), yaw, pitch, true));
        context.waitTicks(12);
        context.waitFor(mc -> mc.level != null && mc.levelRenderer.hasRenderedAllSections(), 1200);
        context.waitTicks(10);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    /** Somewhere in the middle of the biome with ground under it, near where it was found. */
    private static BlockPos middleOf(ServerLevel level, BlockPos found, EndLand land) {
        BlockPos best = found;
        int most = -1;
        for (int x = -320; x <= 320; x += 32)
            for (int z = -320; z <= 320; z += 32) {
                int inside = 0;
                for (int dx = -64; dx <= 64; dx += 32)
                    for (int dz = -64; dz <= 64; dz += 32) {
                        BlockPos at = found.offset(x + dx, 0, z + dz);
                        if (level.getUncachedNoiseBiome(at.getX() >> 2, 16, at.getZ() >> 2).is(land.biome)
                            && level.getChunkSource().getGenerator().getBaseHeight(at.getX(), at.getZ(),
                            Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState()) > 40)
                            inside++;
                    }
                if (inside > most) {
                    most = inside;
                    best = found.offset(x, 0, z);
                }
            }
        return best;
    }

    private void check(boolean ok, String what) {
        if (!ok)
            failures.add(what);
        LOGGER.info("{} {}", ok ? "ok:" : "FAILED:", what);
    }
}
