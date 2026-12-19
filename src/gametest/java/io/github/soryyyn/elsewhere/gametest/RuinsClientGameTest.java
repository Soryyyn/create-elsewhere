package io.github.soryyyn.elsewhere.gametest;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.registry.RuinsBlocks;
import io.github.soryyyn.elsewhere.ruins.FlickerturfBlock;
import io.github.soryyyn.elsewhere.ruins.RuinsGround;
import io.github.soryyyn.elsewhere.ruins.TheRuins;
import io.github.soryyyn.elsewhere.ruins.UpwellBlockEntity;
import io.github.soryyyn.elsewhere.ruins.world.RuinPiece;
import io.github.soryyyn.elsewhere.ruins.world.RuinStructure;
import java.util.ArrayList;
import java.util.List;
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
 * The Ruins generate in the End: the biome, its ground, growth, sky, islets and small ruins, and each of the big ruins
 * where {@code /locate} says. A gateway into them leads to the ground.
 */
public class RuinsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** How far round a place the test counts blocks. */
    private static final int ROUND = 32;

    private record Ruin(String name, Block sign, int signs, int chests, FlickerturfBlock.Line line, double far, double high) {
    }

    private static final List<Ruin> BIG = List.of(new Ruin("fallen_well", RuinsBlocks.UPWELL, 1, 1, FlickerturfBlock.Line.CYAN, 34, 14),
        new Ruin("star_gate", RuinsBlocks.VOIDGLASS, 60, 1, FlickerturfBlock.Line.RED, 34, 12),
        new Ruin("hanging_aqueduct", ElsewhereFluids.GLOAM.defaultFluidState().createLegacyBlock().getBlock(), 30, 0,
            FlickerturfBlock.Line.VIOLET, 30, 11),
        new Ruin("giant_cog", RuinsBlocks.FALLSTONE_TILES, 20, 0, FlickerturfBlock.Line.LIME, 32, 8));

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
            if (found != null)
                for (Ruin ruin : BIG)
                    bigRuin(context, server, found, ruin);
            if (found != null)
                gateway(server, found);
            mainIsland(context, server);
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
        int[] counts = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            return new int[]{count(end, middle, RuinsBlocks.FLICKERTURF), count(end, middle, RuinsBlocks.FLICKERGRASS),
                count(end, middle, RuinsBlocks.RISEVINE)};
        });
        check(counts[0] > 500, "the ground is Flickerturf: " + counts[0]);
        check(counts[1] > 100, "Flickergrass grows on it: " + counts[1]);
        check(counts[2] > 5, "Risevines grow on it: " + counts[2]);
        context.takeScreenshot("ruins_biome");
        look(context, server, middle.atY(84), 180, 10);
        context.takeScreenshot("ruins_biome_back");
        look(context, server, middle.atY(90), 45, -50);
        context.takeScreenshot("ruins_sky");
        float sky = skyStrength(context);
        check(sky > 0.95, "the Ruins have their own sky: " + sky);
        int[] others = server.computeOnServer(s -> new int[]{isletColumns(s.getLevel(Level.END), middle),
            count(s.getLevel(Level.END), middle, RuinsBlocks.FALLSTONE_PILLAR) + count(s.getLevel(Level.END), middle, RuinsBlocks.FALLSTONE_BRICKS)});
        check(others[0] > 0, "islets hang over the ground: " + others[0] + " columns of them");
        check(others[1] > 10, "small ruins stand on it: " + others[1] + " bricks and pillars");
        BlockPos ground = server.computeOnServer(s -> s.getLevel(Level.END).getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, middle));
        look(context, server, ground.above(), 30, 0);
        context.takeScreenshot("ruins_ground");
        return middle;
    }

    /** The nearest of its kind, as it generated. */
    private void bigRuin(ClientGameTestContext context, TestServerContext server, BlockPos near, Ruin ruin) {
        // Arrange
        BlockPos at = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            Holder<Structure> structure = s.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE, CreateElsewhere.asResource(ruin.name)));
            Pair<BlockPos, Holder<Structure>> found = end.getChunkSource().getGenerator().findNearestMapStructure(end,
                HolderSet.direct(structure), near, 100, false);
            return found == null ? null : found.getFirst();
        });
        check(at != null, "there is a " + ruin.name + " in the End");
        if (at == null)
            return;
        LOGGER.info("{} at {}, {} blocks away", ruin.name, at, (int) Math.sqrt(at.atY(64).distSqr(near.atY(64))));

        // Act
        look(context, server, at.atY(100), 0, 90);
        BlockPos middle = at.offset(8, 0, 8);
        int ground = server.computeOnServer(s -> s.getLevel(Level.END)
            .getHeight(Heightmap.Types.MOTION_BLOCKING, middle.getX() + 15, middle.getZ() + 15));

        // Assert
        int signs = server.computeOnServer(s -> count(s.getLevel(Level.END), middle, ruin.sign));
        int leading = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            return (int) find(end, middle, RuinsBlocks.FLICKERTURF).stream()
                .filter(pos -> end.getBlockState(pos).getValue(FlickerturfBlock.LINE) == ruin.line).count();
        });
        check(leading > 40, "lines in the ground lead to a " + ruin.name + ": " + leading + " blocks, " + ruin.line.getSerializedName());
        check(signs >= ruin.signs, "a " + ruin.name + " at " + at + " has " + signs + " " + ruin.sign);
        for (int side = 0; side < 2; side++) {
            float turn = 35 + side * 180;
            double x = middle.getX() + Mth.sin(turn * Mth.DEG_TO_RAD) * ruin.far;
            double z = middle.getZ() - Mth.cos(turn * Mth.DEG_TO_RAD) * ruin.far;
            look(context, server, BlockPos.containing(x, Math.max(ground, 50) + ruin.high, z), turn, -5);
            context.takeScreenshot("ruins_" + ruin.name + "_" + side);
        }
        server.runOnServer(s -> saved(s, middle, ruin));
        List<BlockPos> chests = server.computeOnServer(s -> find(s.getLevel(Level.END), middle, Blocks.CHEST));
        check(chests.size() == ruin.chests, "a " + ruin.name + " has " + ruin.chests + " chests: " + chests);
        for (BlockPos chest : chests)
            chest(context, server, chest, ruin);
        for (BlockPos upwell : server.computeOnServer(s -> find(s.getLevel(Level.END), middle, RuinsBlocks.UPWELL))) {
            int high = server.computeOnServer(s -> s.getLevel(Level.END).getBlockEntity(upwell) instanceof UpwellBlockEntity
                entity ? entity.height() : -1);
            check(high == ElsewhereConfig.UPWELL_BLOCKS, "nothing is in the way of the well's current: " + high);
            look(context, server, upwell.above(2), 0, -75);
            context.takeScreenshot("ruins_well_shaft");
        }
    }

    private void chest(ClientGameTestContext context, TestServerContext server, BlockPos chest, Ruin ruin) {
        // Act
        int[] loot = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            if (!(end.getBlockEntity(chest) instanceof ChestBlockEntity entity) || entity.getLootTable() != RuinPiece.LOOT)
                return new int[]{0, 0};
            Direction front = end.getBlockState(chest).getValue(ChestBlock.FACING);
            LootTable table = s.reloadableRegistries().getLootTable(RuinPiece.LOOT);
            return new int[]{table.getRandomItems(new LootParams.Builder(end).withParameter(LootContextParams.ORIGIN,
                Vec3.atCenterOf(chest)).create(LootContextParamSets.CHEST)).size(), front.ordinal()};
        });

        // Assert
        check(loot[0] >= 4, "the chest of a " + ruin.name + " has loot: " + loot[0] + " stacks");
        Direction front = Direction.values()[loot[1]];
        look(context, server, chest.relative(front, 5), front.getOpposite().toYRot(), 5);
        context.takeScreenshot("ruins_" + ruin.name + "_chest");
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

    private void mainIsland(ClientGameTestContext context, TestServerContext server) {
        // Act
        look(context, server, new BlockPos(0, 90, 0), 0, 0);

        // Assert
        float sky = skyStrength(context);
        check(sky == 0, "the main island keeps the End's sky: " + sky);
    }

    private static float skyStrength(ClientGameTestContext context) {
        return context.computeOnClient(mc -> mc.gameRenderer.mainCamera().attributeProbe().getValue(TheRuins.SKY, 1F));
    }

    /** Of every third column, those with turf high over the ground. */
    private static int isletColumns(ServerLevel level, BlockPos middle) {
        int columns = 0;
        for (int x = middle.getX() - 96; x <= middle.getX() + 96; x += 3)
            for (int z = middle.getZ() - 96; z <= middle.getZ() + 96; z += 3) {
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z)).below();
                if (level.getBlockState(top).is(RuinsBlocks.FLICKERTURF) && top.getY() > RuinsGround.height(level, x, z) + 8)
                    columns++;
            }
        return columns;
    }

    /** A ruin on a chunk that was saved half made is the same when it loads. */
    private void saved(MinecraftServer server, BlockPos middle, Ruin ruin) {
        // Arrange
        ServerLevel end = server.getLevel(Level.END);
        StructureStart start = end.structureManager().startsForStructure(SectionPos.blockToSectionCoord(middle.getX()),
            SectionPos.blockToSectionCoord(middle.getZ()), structure -> structure instanceof RuinStructure).getFirst();
        StructurePieceSerializationContext context = StructurePieceSerializationContext.fromLevel(end);

        // Act
        StructureStart loaded = StructureStart.loadStaticStart(context, start.createTag(context, start.getChunkPos()), end.getSeed());

        // Assert
        check(loaded != null && loaded.getBoundingBox().equals(start.getBoundingBox())
            && ((RuinPiece) loaded.getPieces().getFirst()).isSame((RuinPiece) start.getPieces().getFirst()),
            "a " + ruin.name + " is the same after loading");
    }

    private static List<BlockPos> find(ServerLevel level, BlockPos middle, Block block) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-ROUND, 0, -ROUND).atY(20), middle.offset(ROUND, 0, ROUND).atY(140)))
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

    private static int count(ServerLevel level, BlockPos middle, Block block) {
        return find(level, middle, block).size();
    }

    private void check(boolean ok, String what) {
        if (!ok)
            failures.add(what);
        LOGGER.info("{} {}", ok ? "ok:" : "FAILED:", what);
    }
}
