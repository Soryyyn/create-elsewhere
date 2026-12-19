package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.end.EndLand;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.slf4j.Logger;

/**
 * The mod's advancement tab shows up in the End and leads from its biomes to the machines: a biome's advancement comes with standing
 * in it, the others with having the thing they are about.
 */
public class AdvancementsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Every item the mod has an advancement for, under the item's own name. */
    private static final List<String> ITEMS = List.of("upwell", "gloamthorn", "abyssal_pulley", "gloam_block", "sampling_syringe",
        "cloning_chamber", "coagulated_gloam", "gloam_gullet", "gloam_tether", "gloam_siphon", "cairnlight", "unmaker");

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true)
            .adjustSettings(creator -> creator.setGenerateStructures(true)).create()) {
            TestServerContext server = singleplayer.getServer();
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("gamemode spectator @a");
            server.runOnServer(this::texts);
            shows(context, server);
            biomes(context, server);
            fallenWell(context, server);
            items(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Advancements test failed: " + failures);
        LOGGER.info("Advancements test passed");
    }

    /** All of them hang on the one root and have their texts. */
    private void texts(MinecraftServer server) {
        // Arrange
        List<AdvancementHolder> ours = ours(server);

        // Act & Assert
        check(ours.size() == ITEMS.size() + EndLand.values().length + 3, ours.size() + " advancements");
        for (AdvancementHolder holder : ours) {
            DisplayInfo display = holder.value().display().orElseThrow();
            for (var text : List.of(display.title(), display.description()))
                if (!(text.getContents() instanceof TranslatableContents words) || !Language.getInstance().has(words.getKey()))
                    check(false, holder.id() + " has no text for " + text);
            check(server.getAdvancements().tree().get(holder.id()).root().holder().id().equals(id("root")),
                holder.id().getPath() + " is in the mod's tab");
        }
    }

    private void shows(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        boolean before = has(server, "root");

        // Act
        server.runOnServer(s -> player(s).teleportTo(s.getLevel(Level.END), 100, 90, 0, Set.of(), 0, 0, true));
        secondsUntil(context, server, "root");

        // Assert
        check(!before && has(server, "root"), "the tab comes with the End");
    }

    private void biomes(ClientGameTestContext context, TestServerContext server) {
        for (EndLand land : EndLand.values()) {
            // Arrange
            String name = land.biome.identifier().getPath();
            BlockPos at = server.computeOnServer(s -> inside(s.getLevel(Level.END), land));
            boolean before = has(server, name);

            // Act
            server.runOnServer(s -> player(s).teleportTo(s.getLevel(Level.END), at.getX() + 0.5, at.getY(), at.getZ() + 0.5,
                Set.of(), 0, 0, true));
            int seconds = secondsUntil(context, server, name);

            // Assert
            check(!before && has(server, name), name + " comes with being there, after " + seconds + " seconds");
        }

    }

    /** Somewhere in the biome with more of it all round: at its edge the game blurs which biome it is. */
    private static BlockPos inside(ServerLevel end, EndLand land) {
        BlockPos found = end.findClosestBiome3d(biome -> biome.is(land.biome), new BlockPos(0, 64, 0), 6400, 32, 64).getFirst();
        return BlockPos.betweenClosedStream(-8, 0, -8, 8, 0, 8).map(step -> found.offset(step.getX() * 16 + 8, 0, step.getZ() * 16 + 8))
            .filter(at -> BlockPos.betweenClosedStream(-1, 0, -1, 1, 0, 1).map(step -> at.offset(step.getX() * 16, 0, step.getZ() * 16))
                .allMatch(near -> end.getUncachedNoiseBiome(near.getX() >> 2, near.getY() >> 2, near.getZ() >> 2).is(land.biome)))
            .findFirst().orElse(found);
    }

    private void fallenWell(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        BlockPos well = server.computeOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            Holder<Structure> structure = s.registryAccess().lookupOrThrow(Registries.STRUCTURE)
                .getOrThrow(ResourceKey.create(Registries.STRUCTURE, id("fallen_well")));
            BlockPos found = end.getChunkSource().getGenerator().findNearestMapStructure(end, HolderSet.direct(structure),
                new BlockPos(0, 64, 0), 100, false).getFirst();
            return end.getChunk(found).getStartForStructure(structure.value()).getBoundingBox().getCenter();
        });
        boolean before = has(server, "fallen_well");

        // Act
        server.runOnServer(s -> player(s).teleportTo(s.getLevel(Level.END), well.getX() + 0.5, well.getY(), well.getZ() + 0.5,
            Set.of(), 0, 0, true));
        secondsUntil(context, server, "fallen_well");

        // Assert
        check(!before && has(server, "fallen_well"), "fallen_well comes with being in one, at " + well);
    }

    private void items(ClientGameTestContext context, TestServerContext server) {
        for (String name : ITEMS)
            gives(context, server, name, name);
        gives(context, server, "bucket_of_gloam", "gloam");
        server.runOnServer(s -> check(ours(s).stream().allMatch(holder -> player(s).getAdvancements().getOrStartProgress(holder).isDone()),
            "that is all of them"));

        context.runOnClient(mc -> mc.gui.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements())));
        context.runOnClient(mc -> mc.player.connection.getAdvancements().setSelectedTab(
            mc.player.connection.getAdvancements().get(id("root")), true));
        context.waitTicks(5);
        context.runOnClient(mc -> mc.gui.toastManager().clear());
        context.waitTicks(1);
        context.takeScreenshot("advancements");
        context.runOnClient(mc -> mc.gui.setScreen(null));
    }

    private void gives(ClientGameTestContext context, TestServerContext server, String item, String advancement) {
        // Arrange
        boolean before = has(server, advancement);

        // Act
        server.runOnServer(s -> player(s).getInventory().setItem(0, new ItemStack(BuiltInRegistries.ITEM.getValue(id(item)))));
        context.waitTicks(3);

        // Assert
        check(!before && has(server, advancement), advancement + " comes with having " + item);
    }

    /** The game looks where a player is once a second, and only when the chunk is there. */
    private static int secondsUntil(ClientGameTestContext context, TestServerContext server, String name) {
        int seconds = 0;
        while (!has(server, name) && seconds < 15) {
            context.waitTicks(20);
            seconds++;
        }
        return seconds;
    }

    private static boolean has(TestServerContext server, String name) {
        return server.computeOnServer(s -> player(s).getAdvancements().getOrStartProgress(s.getAdvancements().get(id(name))).isDone());
    }

    private static List<AdvancementHolder> ours(MinecraftServer server) {
        return server.getAdvancements().getAllAdvancements().stream()
            .filter(holder -> holder.id().getNamespace().equals(CreateElsewhere.ID))
            .sorted(Comparator.comparing(holder -> holder.id().getPath())).toList();
    }

    private static Identifier id(String path) {
        return CreateElsewhere.asResource(path);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
