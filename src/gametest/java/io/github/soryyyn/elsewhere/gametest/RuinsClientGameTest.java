package io.github.soryyyn.elsewhere.gametest;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import io.github.soryyyn.elsewhere.ruins.RuinsGround;
import io.github.soryyyn.elsewhere.ruins.TheRuins;
import io.github.soryyyn.elsewhere.ruins.UpwellBlockEntity;
import io.github.soryyyn.elsewhere.ruins.world.FallenWellPiece;
import io.github.soryyyn.elsewhere.ruins.world.FallenWellStructure;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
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
 * The Ruins generate in the End: islands of End stone with chorus plants under the End's own sky, with some Fallstone,
 * small ruins overgrown with Flickerturf, and fallen wells where {@code /locate} says. A gateway into them leads to the
 * ground.
 */
public class RuinsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** How far round a fallen well, and round the middle of the biome, the test counts blocks. */
    private static final int ROUND = 32, WIDE = 80;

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
            BlockPos found = biome(context, server);
            if (found != null) {
                fallenWell(context, server, found);
                gateway(server, found);
            }
        } finally {
            context.runOnClient(mc -> {
                mc.options.renderDistance().set(distance);
                if (mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
        }
        if (!failures.isEmpty())
            throw new AssertionError("Ruins test failed: " + failures);
        LOGGER.info("Ruins test passed");
    }

    private @Nullable BlockPos biome(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos found = server.computeOnServer(s -> {
            Pair<BlockPos, Holder<Biome>> ruins = s.getLevel(Level.END).findClosestBiome3d(
                biome -> biome.is(TheRuins.BIOME), new BlockPos(0, 64, 0), 6400, 32, 64);
            return ruins == null ? null : ruins.getFirst();
        });
        check(found != null, "/locate finds the Ruins in the End: " + found);
        if (found == null)
            return null;
        BlockPos middle = server.computeOnServer(s -> middleOf(s.getLevel(Level.END), found));

        // Act
        look(context, server, middle.atY(84), 0, 20);

        // Assert
        check(server.computeOnServer(s -> biome(s, TheRuins.BIOME).getAttributes().keySet()
            .equals(biome(s, Biomes.END_HIGHLANDS).getAttributes().keySet())),
            "like the End highlands, they have no sky, light, fog or sound of their own");
        Map<Block, Integer> ground = server.computeOnServer(s -> ground(s.getLevel(Level.END), middle));
        int columns = ground.values().stream().mapToInt(Integer::intValue).sum();
        int endStone = share(ground, Blocks.END_STONE, columns), fallstone = share(ground, RuinsBlocks.FALLSTONE, columns),
            turf = share(ground, RuinsBlocks.FLICKERTURF, columns);
        check(columns > 1000 && endStone >= 70, endStone + "% of the ground is End stone, of " + columns + " columns");
        check(fallstone >= 1 && fallstone <= 20, fallstone + "% of it is Fallstone");
        check(turf <= 10, turf + "% of it is Flickerturf");
        int[] counts = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            return new int[]{find(end, middle, WIDE, Blocks.CHORUS_PLANT).size(), smallRuins(end, middle).size(),
                find(end, middle, WIDE, RuinsBlocks.FLICKERTURF).size(), find(end, middle, WIDE, RuinsBlocks.FLICKERGRASS).size()};
        });
        check(counts[0] > 20, "chorus plants grow on it: " + counts[0]);
        check(counts[1] > 10, "small ruins stand on it: " + counts[1] + " bricks and pillars");
        check(counts[2] > 20 && counts[3] > 5, "round ruins grow Flickerturf and Flickergrass: " + counts[2] + ", " + counts[3]);
        context.takeScreenshot("ruins_biome");
        look(context, server, middle.atY(84), 180, 10);
        context.takeScreenshot("ruins_biome_back");
        BlockPos small = server.computeOnServer(s -> smallRuins(s.getLevel(Level.END), middle).stream()
            .min(Comparator.comparingDouble(pos -> pos.distSqr(middle))).orElse(middle));
        for (int side = 0; side < 2; side++) {
            look(context, server, small.offset(side == 0 ? -12 : 12, 5, side == 0 ? -12 : 12), side == 0 ? -45 : 135, 12);
            context.takeScreenshot("ruins_small_" + side);
        }
        return middle;
    }

    private static Biome biome(MinecraftServer server, ResourceKey<Biome> key) {
        return server.registryAccess().lookupOrThrow(Registries.BIOME).getValueOrThrow(key);
    }

    /** How much of what is on top of the terrain in the biome, ruins aside. */
    private static Map<Block, Integer> ground(ServerLevel level, BlockPos middle) {
        Map<Block, Integer> ground = new HashMap<>();
        for (int x = middle.getX() - WIDE; x <= middle.getX() + WIDE; x += 2)
            for (int z = middle.getZ() - WIDE; z <= middle.getZ() + WIDE; z += 2) {
                BlockPos top = new BlockPos(x, RuinsGround.height(level, x, z), z);
                if (top.getY() >= RuinsGround.NONE_BELOW && level.getBiome(top).is(TheRuins.BIOME))
                    ground.merge(level.getBlockState(top).getBlock(), 1, Integer::sum);
            }
        return ground;
    }

    private static int share(Map<Block, Integer> ground, Block block, int columns) {
        return Math.round(100F * ground.getOrDefault(block, 0) / Math.max(1, columns));
    }

    private static List<BlockPos> smallRuins(ServerLevel level, BlockPos middle) {
        return Stream.of(RuinsBlocks.FALLSTONE_BRICKS, RuinsBlocks.FALLSTONE_PILLAR)
            .flatMap(block -> find(level, middle, WIDE, block).stream())
            .filter(pos -> level.structureManager().startsForStructure(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ()), structure -> structure instanceof FallenWellStructure).isEmpty()).toList();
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
        List<BlockPos> upwells = server.computeOnServer(s -> find(s.getLevel(Level.END), middle, ROUND, RuinsBlocks.UPWELL));
        check(upwells.size() == 1, "it has an Upwell: " + upwells);
        int turf = server.computeOnServer(s -> find(s.getLevel(Level.END), middle, ROUND, RuinsBlocks.FLICKERTURF).size());
        check(turf > 100, "Flickerturf grows round it: " + turf);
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

    /** The first gateway that leads into the Ruins, of some in their direction. */
    private void gateway(TestServerContext server, BlockPos found) {
        String exit = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            double towards = Math.atan2(found.getZ(), found.getX());
            for (double aside = 0; aside < 0.5; aside = aside > 0 ? -aside : 0.06 - aside) {
                // Arrange
                BlockPos from = BlockPos.containing(Math.cos(towards + aside) * 96, 75, Math.sin(towards + aside) * 96);
                end.setBlockAndUpdate(from, Blocks.END_GATEWAY.defaultBlockState());

                // Act
                Vec3 to = ((TheEndGatewayBlockEntity) end.getBlockEntity(from)).getPortalPosition(end, from);

                // Assert
                BlockPos at = BlockPos.containing(to);
                if (!end.getBiome(at).is(TheRuins.BIOME))
                    continue;
                int over = at.getY() - 1 - RuinsGround.height(end, at.getX(), at.getZ());
                return (Math.abs(over) <= 2 && end.getBlockState(at.below()).isSolidRender() ? "ok " : "")
                    + over + " blocks over the ground at " + at;
            }
            return "none found";
        });
        check(exit.startsWith("ok"), "a gateway into the Ruins leads to the ground: " + exit);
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
    private static BlockPos middleOf(ServerLevel level, BlockPos found) {
        BlockPos best = found;
        int most = -1;
        for (int x = -160; x <= 160; x += 32)
            for (int z = -160; z <= 160; z += 32) {
                int ruins = 0;
                for (int dx = -64; dx <= 64; dx += 32)
                    for (int dz = -64; dz <= 64; dz += 32) {
                        BlockPos at = found.offset(x + dx, 0, z + dz);
                        if (level.getUncachedNoiseBiome(at.getX() >> 2, 16, at.getZ() >> 2).is(TheRuins.BIOME)
                            && level.getChunkSource().getGenerator().getBaseHeight(at.getX(), at.getZ(),
                            Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState()) > 40)
                            ruins++;
                    }
                if (ruins > most) {
                    most = ruins;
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
