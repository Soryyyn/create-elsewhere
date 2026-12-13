package io.github.soryyyn.sticky.client.slimeline;

import com.zurrtum.create.client.api.goggles.IHaveGoggleInformation;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.GeneratingKineticTooltipBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.TooltipBehaviour;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.StickyConfig;
import io.github.soryyyn.sticky.slimeline.OozeEngineBlockEntity;
import io.github.soryyyn.sticky.slimeline.SlimeAccumulatorBlockEntity;
import io.github.soryyyn.sticky.slimeline.SlimelinePylonBlockEntity;
import io.github.soryyyn.sticky.slimeline.SqueezerBlockEntity;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Goggles on a Slime Accumulator, a Squeezer, an Ooze Engine and a Slimeline Pylon. */
public final class SlimelineGoggles {
    private SlimelineGoggles() {
    }

    private static LangBuilder lang() {
        return new LangBuilder(CreateSticky.ID);
    }

    static String su(double su) {
        return String.format(Locale.ROOT, "%,d", Math.round(su));
    }

    /** Ticks as m:ss. */
    static String time(double ticks) {
        long seconds = Math.round(ticks / 20);
        if (seconds >= 60 * 100)
            return seconds / 3600 + "h";
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /** What it holds, what goes in and out, and how long until it is empty or full. */
    static void accumulatorLines(SlimeAccumulatorBlockEntity accumulator, List<Component> tooltip, int indent) {
        lang().translate("goggles.slime_accumulator.charge", Math.round(accumulator.fill() * 100))
            .style(ChatFormatting.GREEN).forGoggles(tooltip, indent);
        double in = accumulator.lastInput();
        double out = accumulator.lastOutput();
        if (in > 0)
            lang().translate("goggles.slime_accumulator.in", su(in)).style(ChatFormatting.GRAY)
                .forGoggles(tooltip, indent);
        if (out > 0)
            lang().translate("goggles.slime_accumulator.out", su(out)).style(ChatFormatting.GRAY)
                .forGoggles(tooltip, indent);
        if (accumulator.recharging()) {
            lang().translate("goggles.slime_accumulator.recharging",
                    Math.round(StickyConfig.ACCUMULATOR_RESTART_FRACTION * 100))
                .style(ChatFormatting.RED).forGoggles(tooltip, indent);
        } else if (accumulator.full()) {
            lang().translate("goggles.slime_accumulator.full").style(ChatFormatting.GOLD).forGoggles(tooltip, indent);
        } else if (out > in) {
            lang().translate("goggles.slime_accumulator.empty_in", time(accumulator.charge() / (out - in)))
                .style(ChatFormatting.GOLD).forGoggles(tooltip, indent);
        } else if (in > out) {
            lang().translate("goggles.slime_accumulator.full_in",
                    time((accumulator.capacity() - accumulator.charge()) / (in - out)))
                .style(ChatFormatting.GOLD).forGoggles(tooltip, indent);
        }
    }

    public static class Accumulator extends TooltipBehaviour<SlimeAccumulatorBlockEntity> implements IHaveGoggleInformation {
        public Accumulator(SlimeAccumulatorBlockEntity accumulator) {
            super(accumulator);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            SlimeAccumulatorBlockEntity accumulator = blockEntity.controllerAccumulator();
            if (accumulator == null)
                return false;
            lang().translate("goggles.slime_accumulator").forGoggles(tooltip);
            lang().translate("goggles.slime_accumulator.size", accumulator.getWidth(), accumulator.getWidth(),
                accumulator.getHeight(), su(accumulator.maxOutput())).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            accumulatorLines(accumulator, tooltip, 1);
            return true;
        }
    }

    public static class Squeezer extends KineticTooltipBehaviour<SqueezerBlockEntity> {
        public Squeezer(SqueezerBlockEntity squeezer) {
            super(squeezer);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            SqueezerBlockEntity squeezer = blockEntity;
            lang().translate("goggles.squeezer").forGoggles(tooltip);
            @Nullable SlimeAccumulatorBlockEntity accumulator = squeezer.accumulator();
            if (accumulator == null && !squeezer.onPylon()) {
                lang().translate("goggles.slimeline.not_attached").style(ChatFormatting.RED).forGoggles(tooltip, 1);
            } else if (!squeezer.pressing()) {
                if (accumulator != null)
                    lang().translate("goggles.squeezer.resting", Math.round(SqueezerBlockEntity.RESUME_BELOW * 100))
                        .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
                else
                    lang().translate("goggles.squeezer.waiting").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
            } else if (squeezer.getSpeed() == 0) {
                lang().translate("goggles.squeezer.no_speed").style(ChatFormatting.DARK_GRAY).forGoggles(tooltip, 1);
            } else if (squeezer.filling()) {
                lang().translate("goggles.squeezer.filling").style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
            } else {
                lang().translate("goggles.squeezer.pressing",
                        su(StickyConfig.SQUEEZER_IMPACT * Math.abs(squeezer.getSpeed())))
                    .style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
            }
            int ooze = squeezer.tank().millibuckets();
            if (ooze > 0)
                lang().translate("goggles.squeezer.tank", ooze, squeezer.tank().capacityMillibuckets())
                    .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            if (accumulator != null)
                accumulatorLines(accumulator, tooltip, 1);
            super.addToGoggleTooltip(tooltip, isPlayerSneaking);
            return true;
        }
    }

    public static class Engine extends GeneratingKineticTooltipBehaviour<OozeEngineBlockEntity> {
        public Engine(OozeEngineBlockEntity engine) {
            super(engine);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            OozeEngineBlockEntity engine = blockEntity;
            lang().translate("goggles.ooze_engine").forGoggles(tooltip);
            @Nullable SlimeAccumulatorBlockEntity accumulator = engine.accumulator();
            if (accumulator == null && !engine.onPylon()) {
                lang().translate("goggles.slimeline.not_attached").style(ChatFormatting.RED).forGoggles(tooltip, 1);
            } else {
                lang().translate("goggles.ooze_engine.gives", su(engine.givenSu()), Math.max(1, engine.sharedBy()))
                    .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
                if (accumulator != null)
                    accumulatorLines(accumulator, tooltip, 1);
            }
            super.addToGoggleTooltip(tooltip, isPlayerSneaking);
            return true;
        }
    }

    public static class Pylon extends TooltipBehaviour<SlimelinePylonBlockEntity> implements IHaveGoggleInformation {
        public Pylon(SlimelinePylonBlockEntity pylon) {
            super(pylon);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            SlimelinePylonBlockEntity pylon = blockEntity;
            SlimelinePylonBlockEntity.Report report = pylon.report();
            lang().translate("goggles.slimeline_pylon").forGoggles(tooltip);
            lang().translate("goggles.slimeline_pylon.hoses", pylon.hoses().size(), StickyConfig.SLIMELINE_MAX_HOSES)
                .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            if (report.length() > 0)
                lang().translate("goggles.slimeline_pylon.line", su(report.length()), report.pylons())
                    .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            lang().translate("goggles.slimeline_pylon.members", report.squeezers(), report.engines(),
                report.accumulators()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
            if (report.toFill() > 0)
                lang().translate(report.ooze() ? "goggles.slimeline_pylon.filling" : "goggles.slimeline_pylon.no_ooze",
                    report.toFill()).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
            if (report.in() > 0)
                lang().translate("goggles.slimeline_pylon.in", su(report.in())).style(ChatFormatting.GREEN)
                    .forGoggles(tooltip, 1);
            if (report.out() > 0)
                lang().translate("goggles.slimeline_pylon.out", su(report.out())).style(ChatFormatting.GREEN)
                    .forGoggles(tooltip, 1);
            if (report.lost() > 0)
                lang().translate("goggles.slimeline_pylon.lost", su(report.lost())).style(ChatFormatting.GRAY)
                    .forGoggles(tooltip, 1);
            return true;
        }
    }
}
