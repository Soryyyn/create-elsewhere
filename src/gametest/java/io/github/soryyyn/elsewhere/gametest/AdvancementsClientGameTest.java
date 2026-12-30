package io.github.soryyyn.elsewhere.gametest;

import com.mojang.logging.LogUtils;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.gametest.VoidportClientGameTest.Site;
import io.github.soryyyn.elsewhere.pressure.Held;
import io.github.soryyyn.elsewhere.pressure.machine.DestabilizerBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;

/**
 * Each advancement comes with doing what it is for, through the game's own workings, and not before: holding Hull Casing, a
 * Destabilizer pulling a pearl apart, and a package that comes out of a Voidport.
 */
public class AdvancementsClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final List<String> NAMES = List.of("root", "unstable", "handle_with_care");
    /** Out in the End between the main island and the outer ones, where nothing hangs and the dragon never comes. */
    private static final BlockPos BASE = new BlockPos(600, 60, 600), DESTABILIZER = BASE.offset(3, 0, 3);

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            TestServerContext server = singleplayer.getServer();
            for (String command : List.of("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "difficulty normal", "gamemode creative @a"))
                server.runCommand(command);
            server.runOnServer(this::texts);
            root(context, server);
            unstable(context, server);
            handleWithCare(context, server);
            screen(context, server);
        }
        if (!failures.isEmpty())
            throw new AssertionError("Advancements test failed: " + failures);
        LOGGER.info("Advancements test passed");
    }

    /** All three are in the mod's own tab, with their texts. */
    private void texts(MinecraftServer server) {
        // Arrange
        List<AdvancementHolder> ours = server.getAdvancements().getAllAdvancements().stream()
            .filter(holder -> holder.id().getNamespace().equals(CreateElsewhere.ID)).sorted(Comparator.comparing(holder -> holder.id().getPath()))
            .toList();

        // Act & Assert
        check(ours.size() == NAMES.size() && ours.stream().allMatch(holder -> NAMES.contains(holder.id().getPath())), "the tab has "
            + ours.stream().map(holder -> holder.id().getPath()).toList());
        for (AdvancementHolder holder : ours) {
            DisplayInfo display = holder.value().display().orElseThrow();
            for (var text : List.of(display.title(), display.description()))
                if (!(text.getContents() instanceof TranslatableContents words) || !Language.getInstance().has(words.getKey()))
                    check(false, holder.id() + " has no text for " + text);
            check(server.getAdvancements().tree().get(holder.id()).root().holder().id().equals(id("root")), holder.id().getPath() + " is in the mod's tab");
        }
    }

    private void root(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            for (BlockPos pos : BlockPos.betweenClosed(BASE.offset(-6, -1, -6), BASE.offset(6, -1, 6)))
                end.setBlockAndUpdate(pos, Blocks.END_STONE.defaultBlockState());
            player(s).teleportTo(end, BASE.getX() + 0.5, BASE.getY(), BASE.getZ() + 0.5, Set.of(), 0, 0, true);
        });
        context.waitTicks(40);
        boolean before = has(server, "root");

        // Act
        server.runOnServer(s -> player(s).getInventory().add(new ItemStack(PressureBlocks.HULL_CASING)));
        context.waitTicks(5);

        // Assert
        check(!before && has(server, "root"), "the tab opens with the first Hull Casing");
    }

    private void unstable(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        server.runOnServer(s -> {
            ServerLevel end = s.getLevel(Level.END);
            end.setBlockAndUpdate(DESTABILIZER.below(2), block("create:basin").defaultBlockState());
            ((BasinBlockEntity) end.getBlockEntity(DESTABILIZER.below(2))).itemCapability.setItem(0, new ItemStack(Items.COBBLESTONE));
            end.setBlockAndUpdate(DESTABILIZER, PressureMachines.DESTABILIZER.defaultBlockState());
            destabilizer(s).fill(Held.STRONGEST, 10, false);
        });
        context.waitTicks(40);
        boolean working = server.computeOnServer(s -> destabilizer(s).working());
        boolean before = has(server, "unstable");

        // Act
        finish(context, server);
        boolean stones = has(server, "unstable");
        server.runOnServer(s -> ((BasinBlockEntity) s.getLevel(Level.END).getBlockEntity(DESTABILIZER.below(2))).itemCapability.setItem(1, new ItemStack(Items.ENDER_PEARL)));
        context.waitTicks(40);
        finish(context, server);

        // Assert
        check(working, "a Destabilizer 4 blocks away pulls a cobblestone apart");
        check(!before && !stones, "Unstable does not come from stones");
        check(has(server, "unstable"), "it comes when a pearl is done");
    }

    /** A package goes from one belt to another through two Voidports, both within 16 blocks. */
    private void handleWithCare(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        Site here = new Site(Level.END, BASE.offset(0, 1, 8), Direction.Axis.X), there = new Site(Level.END, BASE.offset(0, 1, 11), Direction.Axis.X);
        server.runOnServer(s -> {
            VoidportClientGameTest.build(s, here, "Here", 0, 10);
            VoidportClientGameTest.build(s, there, "There", 0, 10);
        });
        context.waitTicks(40);
        server.runOnServer(s -> VoidportClientGameTest.send(s, here, "There", new ItemStack(Items.DIAMOND)));
        context.waitTicks(100);
        boolean waits = server.computeOnServer(s -> here.on(s).waits()), before = has(server, "handle_with_care");

        // Act
        server.runOnServer(s -> there.on(s).matter().setItem(0, new ItemStack(ElsewhereItems.STABILIZED_MATTER)));
        context.waitTicks(250);

        // Assert
        check(waits && !before, "Handle with Care is not there while the package waits");
        check(has(server, "handle_with_care"), "it comes when the package is out at the other end");
    }

    /** The rest of a stroke, with the vacuum it needs. */
    private static void finish(ClientGameTestContext context, TestServerContext server) {
        for (int topped = 0; topped < 2; topped++) {
            server.runOnServer(s -> destabilizer(s).fill(Held.STRONGEST, 10, false));
            context.waitTicks(35);
        }
    }

    /** The tab with all of them done. */
    private void screen(ClientGameTestContext context, TestServerContext server) {
        // Arrange
        boolean all = server.computeOnServer(s -> NAMES.stream().allMatch(name -> player(s).getAdvancements().getOrStartProgress(holder(s, name)).isDone()));
        check(all, "all of them are done");

        // Act
        context.runOnClient(mc -> mc.gui.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements())));
        context.runOnClient(mc -> mc.player.connection.getAdvancements().setSelectedTab(mc.player.connection.getAdvancements().get(id("root")), true));
        context.waitTicks(5);
        context.runOnClient(mc -> mc.gui.toastManager().clear());
        context.waitTicks(2);

        // Assert
        context.takeScreenshot(TestScreenshotOptions.of("advancements_tab").disableCounterPrefix());
        for (int way : List.of(1, -1)) {
            context.runOnClient(mc -> mc.gui.screen().mouseScrolled(0, 0, way * 100, 0));
            context.waitTicks(2);
            context.takeScreenshot(TestScreenshotOptions.of(way > 0 ? "advancements_tab_start" : "advancements_tab_end").disableCounterPrefix());
        }
        context.runOnClient(mc -> mc.gui.setScreen(null));
    }

    private static DestabilizerBlockEntity destabilizer(MinecraftServer server) {
        return (DestabilizerBlockEntity) server.getLevel(Level.END).getBlockEntity(DESTABILIZER);
    }

    private static boolean has(TestServerContext server, String name) {
        return server.computeOnServer(s -> player(s).getAdvancements().getOrStartProgress(holder(s, name)).isDone());
    }

    private static AdvancementHolder holder(MinecraftServer server, String name) {
        return server.getAdvancements().get(id(name));
    }

    private static Identifier id(String path) {
        return CreateElsewhere.asResource(path);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private void check(boolean ok, String what) {
        LOGGER.info("{}: {}", ok ? "ok" : "FAILED", what);
        if (!ok)
            failures.add(what);
    }
}
