package io.github.soryyyn.elsewhere.gametest;

import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import com.zurrtum.create.client.foundation.utility.ServerSpeedProvider;
import com.zurrtum.create.client.ponder.api.registration.SceneRegistryAccess;
import com.zurrtum.create.client.ponder.api.registration.StoryBoardEntry;
import com.zurrtum.create.client.ponder.foundation.PonderIndex;
import com.zurrtum.create.client.ponder.foundation.PonderScene;
import com.zurrtum.create.client.ponder.foundation.registration.PonderLocalization;
import com.zurrtum.create.client.ponder.foundation.ui.PonderUI;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.PaletteWords;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.slf4j.Logger;

/**
 * The mod's Ponder scenes: compiles and plays every one to its end, checks that each text the scenes show is in the
 * lang file as written in code (writes the expected entries to ponder_lang.json in the run folder when not), then
 * opens each scene and takes a screenshot every few seconds (ponder_<scene>_<seconds>s). Ponder text and goggle
 * tooltips colour Unstable Matter like the fluid.
 */
public class PonderClientGameTest implements FabricClientGameTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_SCENE_TICKS = 6000;
    private static final int SHOT_EVERY = 100;
    /** Extra screenshots (ponder_<scene>_<tick>t) of moments between the regular ones. */
    private static final Map<String, List<Integer>> EXTRA_SHOTS = Map.of();
    /** Items whose Ponder screen shows our scenes, and how many of ours each has. */
    private static final Map<ItemLike, Integer> SCREENS = new LinkedHashMap<>();

    static {
        SCREENS.put(ElsewhereItems.CLONING_CHAMBER, 3);
        SCREENS.put(ElsewhereItems.SAMPLING_SYRINGE, 1);
        SCREENS.put(PressureBlocks.VOID_LUNG, 2);
        SCREENS.put(PressureBlocks.VACUUM_TANK, 2);
        SCREENS.put(PressureBlocks.ATMOSPHERIC_ENGINE, 1);
        SCREENS.put(PressureBlocks.FOOT_VALVE, 1);
        SCREENS.put(PressureBlocks.VACUUM_REGULATOR, 1);
        SCREENS.put(PressureMachines.INTAKE, 1);
        SCREENS.put(PressureMachines.CONDENSER, 1);
        SCREENS.put(PressureMachines.CRYSTALLIZATION_CHAMBER, 1);
        SCREENS.put(PressureMachines.DECOMPRESSOR, 1);
        SCREENS.put(PressureMachines.VOID_DOME, 1);
        SCREENS.put(PressureMachines.VOIDPORT, 1);
        SCREENS.put(PressureBlocks.VACUUM_CANISTER, 1);
        SCREENS.put(PressureBlocks.CANISTER_PUMP, 1);
        SCREENS.put(PressureBlocks.CANISTER_RACK, 1);
    }

    private final List<String> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (TestFilter.skip(getClass()))
            return;
        try (TestSingleplayerContext singleplayer = context.worldBuilder().setUseConsistentSettings(true).create()) {
            // Create moves things on the client by the server's speed, which it knows only after a while
            context.waitFor(mc -> ServerSpeedProvider.get() > 0.9f);
            context.runOnClient(mc -> playAll());
            paletteWords();
            context.runOnClient(mc -> {
                if (!mc.gui.hud.isHidden())
                    mc.gui.hud.toggle();
            });
            for (Map.Entry<ItemLike, Integer> screen : SCREENS.entrySet()) {
                Identifier component = BuiltInRegistries.ITEM.getKey(screen.getKey().asItem());
                context.runOnClient(mc -> mc.gui.setScreen(PonderUI.of(component)));
                context.waitTicks(10);
                for (int scene = 0; scene < screen.getValue(); scene++) {
                    if (scene > 0) {
                        context.runOnClient(mc -> scroll((PonderUI) mc.gui.screen()));
                        context.waitTicks(20);
                    }
                    int total = context.computeOnClient(mc -> ((PonderUI) mc.gui.screen()).getActiveScene().getTotalTime());
                    String name = context.computeOnClient(mc ->
                        ((PonderUI) mc.gui.screen()).getActiveScene().getId().getPath());
                    TreeMap<Integer, String> shots = new TreeMap<>();
                    for (int time = SHOT_EVERY; time < total; time += SHOT_EVERY)
                        shots.put(time, (time / 20) + "s");
                    for (int time : EXTRA_SHOTS.getOrDefault(name, List.of()))
                        if (time < total)
                            shots.putIfAbsent(time, time + "t");
                    for (Map.Entry<Integer, String> shot : shots.entrySet()) {
                        int at = shot.getKey();
                        context.runOnClient(mc -> ((PonderUI) mc.gui.screen()).seekToTime(at));
                        context.waitTicks(3);
                        context.takeScreenshot("ponder_" + name + "_" + shot.getValue());
                    }
                }
            }
            context.runOnClient(mc -> mc.gui.setScreen(null));
        }
        if (!failures.isEmpty())
            throw new AssertionError("Ponder test failed: " + failures);
        LOGGER.info("Ponder test passed");
    }

    /** Unstable Matter's name coloured like the fluid, the rest of the line as it was. */
    private void paletteWords() {
        String marked = marked(PaletteWords.tint(FormattedText.of(
            "Fill it with Unstable Matter, or unstable matter, or UNSTABLE MATTER; not unstable mattering or Unstable Matters")));
        String expected = "Fill it with [Unstable Matter#6A48C4], or [unstable matter#6A48C4], or [UNSTABLE MATTER#6A48C4]; not unstable mattering or Unstable Matters";
        if (!marked.equals(expected))
            failures.add("palette words: " + marked);
        marked = marked(PaletteWords.tint(Component.literal("2000 mB Unstable Matter").withStyle(ChatFormatting.GRAY)));
        if (!marked.equals("[2000 mB #AAAAAA][Unstable Matter#6A48C4]"))
            failures.add("palette words keep the line's own colour: " + marked);
        marked = marked(PaletteWords.marked("An Unstable Matter: _1 mB of Unstable Matter_, a *belt*, !closes!"));
        if (!marked.equals("An [Unstable Matter#6A48C4]: [1 mB of #F3AF7B][Unstable Matter#6A48C4], a [belt#8BDCF7], [closes#FF7A7A]"))
            failures.add("marked words: " + marked);
    }

    /** {@code text} with each coloured part in brackets, its colour after a #. */
    private static String marked(FormattedText text) {
        StringBuilder out = new StringBuilder();
        text.visit((style, part) -> {
            out.append(style.getColor() == null ? part
                : "[" + part + String.format("#%06X", style.getColor().getValue()) + "]");
            return Optional.empty();
        }, Style.EMPTY);
        return out.toString();
    }

    /** Compiles and plays every one of our scenes to its end, and checks their texts against the lang file. */
    private void playAll() {
        SceneRegistryAccess access = PonderIndex.getSceneAccess();
        Map<Identifier, List<StoryBoardEntry>> byComponent = new LinkedHashMap<>();
        for (Map.Entry<Identifier, StoryBoardEntry> entry : access.getRegisteredEntries())
            if (entry.getValue().getNamespace().equals(CreateElsewhere.ID))
                byComponent.computeIfAbsent(entry.getKey(), k -> new ArrayList<>()).add(entry.getValue());
        if (byComponent.size() != SCREENS.size())
            failures.add("scenes for " + byComponent.keySet() + ", expected " + SCREENS.size() + " items");
        Map<String, String> expected = new TreeMap<>();
        PonderLocalization localization = (PonderLocalization) PonderIndex.getLangAccess();
        for (Map.Entry<Identifier, List<StoryBoardEntry>> component : byComponent.entrySet()) {
            List<PonderScene> scenes;
            try {
                scenes = access.compile(component.getValue());
            } catch (Throwable t) {
                failures.add("compiling " + component.getKey() + ": " + t);
                LOGGER.error("Ponder test: compiling the scenes of {} failed", component.getKey(), t);
                continue;
            }
            for (PonderScene scene : scenes) {
                try {
                    scene.begin();
                    int ticks = 0;
                    while (!scene.isFinished() && ticks++ < MAX_SCENE_TICKS) {
                        scene.forEach(e -> e.whileSkipping(scene));
                        scene.tick(net.minecraft.client.Minecraft.getInstance(), false);
                    }
                    if (!scene.isFinished())
                        failures.add("scene " + scene.getId() + " never finished");
                    LOGGER.info("Ponder test: scene {} played, {} ticks", scene.getId(), scene.getTotalTime());
                } catch (Throwable t) {
                    failures.add("scene " + scene.getId() + ": " + t);
                    LOGGER.error("Ponder test: scene {} failed", scene.getId(), t);
                }
                Map<String, String> texts = localization.specific.get(scene.getId());
                if (texts == null || texts.isEmpty()) {
                    failures.add("scene " + scene.getId() + " registered no texts");
                    continue;
                }
                texts.forEach((key, text) -> expected.put(
                    scene.getId().getNamespace() + ".ponder." + scene.getId().getPath() + "." + key, text));
            }
        }
        Language language = Language.getInstance();
        List<String> wrong = expected.entrySet().stream()
            .filter(e -> !e.getValue().equals(language.getOrDefault(e.getKey(), null)))
            .map(Map.Entry::getKey).toList();
        if (!wrong.isEmpty()) {
            Path out = Path.of("ponder_lang.json").toAbsolutePath();
            try {
                Files.writeString(out, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create()
                    .toJson(expected));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            failures.add(wrong.size() + " ponder texts missing or out of date in the lang file (all expected: " + out
                + "): " + wrong);
        }
    }

    /** The next scene of the open Ponder screen. */
    private static void scroll(PonderUI ui) {
        try {
            Method scroll = PonderUI.class.getDeclaredMethod("scroll", boolean.class);
            scroll.setAccessible(true);
            scroll.invoke(ui, true);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
