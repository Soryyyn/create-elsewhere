package io.github.soryyyn.elsewhere.client.lost;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.catnip.lang.LangBuilder;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.lost.LostMachineRenderer.Canvas;
import io.github.soryyyn.elsewhere.lost.GravityInverterBlockEntity;
import io.github.soryyyn.elsewhere.lost.HeartBlockEntity;
import io.github.soryyyn.elsewhere.lost.PhaserBlockEntity;
import io.github.soryyyn.elsewhere.lost.ResonatorBlockEntity;
import io.github.soryyyn.elsewhere.lost.SingularityBlockEntity;
import io.github.soryyyn.elsewhere.lost.VoidDomeBlockEntity;
import io.github.soryyyn.elsewhere.registry.LostMachines;
import java.util.Locale;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jspecify.annotations.Nullable;

/** How the parts of each lost machine move, and what goggles say about it. */
public final class LostMachineParts {
    private static final PartialModel STAR = model("void_dome/star"), OUTER = model("void_dome/outer"), INNER = model("void_dome/inner"), WEIGHT = model("gravity_inverter/weight"),
        OUTER_RING = model("phaser/outer_ring"), INNER_RING = model("phaser/inner_ring"), CORE = model("phaser/core"),
        LEFT = model("resonator/left"), RIGHT = model("resonator/right"), CRYSTAL = model("resonator/crystal"), WAVE = model("resonator/wave"),
        HOLE = model("singularity/hole"), DISC = model("singularity/disc"), FLESH = model("heart/flesh");
    /** How far the rings of a Void Dome lie under the middle of the block, and float over it once it is open. */
    private static final float LYING = 3.5f / 16;
    private static final int WAVES = 3, HUMMING = 32, BLUE = 0x8BDCF7, MINT = 0x4FE0A0, APRICOT = 0xF8B070, PINK = 0xF773DB;

    private LostMachineParts() {
    }

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/" + name));
    }

    public static void register() {
        machine(LostMachines.VOID_DOME_ENTITY, LostMachineParts::dome, dome -> dome.radius() == 0 ? null
            : lang().translate("goggles.void_dome.radius", String.format(Locale.ROOT, "%.1f", dome.radius())));
        machine(LostMachines.GRAVITY_INVERTER_ENTITY, LostMachineParts::inverter, LostMachineParts::weight);
        machine(LostMachines.PHASER_ENTITY, LostMachineParts::phaser, phaser -> null);
        machine(LostMachines.RESONATOR_ENTITY, LostMachineParts::resonator, resonator -> resonator.facedBlock().isAir() ? null
            : lang().translate("goggles.resonator.faced", resonator.facedBlock().getBlock().getName(), ResonatorBlockEntity.note(resonator.facedBlock().getBlock())));
        machine(LostMachines.SINGULARITY_ENTITY, LostMachineParts::singularity, singularity -> null);
        BlockEntityRendererRegistry.register(LostMachines.HEART_ENTITY, context -> new LostMachineRenderer<>(LostMachineParts::heart));
        BlockEntityRendererRegistry.register(LostMachines.PHASED_BLOCK_ENTITY, context -> new PhasedBlockRenderer());
        BlockEntityBehaviour.addClient(LostMachines.HEART_ENTITY, LostMachineGoggles.Heart::new);
    }

    private static <T extends KineticBlockEntity> void machine(BlockEntityType<T> type, LostMachineRenderer.Parts<T> parts,
        Function<T, @Nullable LangBuilder> goggles) {
        BlockEntityRendererRegistry.register(type, context -> new LostMachineRenderer<>(parts));
        BlockEntityBehaviour.addClient(type, machine -> new LostMachineGoggles<>(machine, goggles));
    }

    static LangBuilder lang() {
        return new LangBuilder(CreateElsewhere.ID);
    }

    private static LangBuilder weight(GravityInverterBlockEntity inverter) {
        int percent = (int) Math.round(Math.abs(inverter.weight()) * 100);
        String way = percent == 0 ? "weightless" : inverter.weight() < 0 ? "up" : "down";
        return percent == 100 && inverter.getSpeed() == 0 ? null : lang().translate("goggles.gravity_inverter." + way, percent);
    }

    private static float wave(float time, float period) {
        return Mth.sin(time * Mth.TWO_PI / period);
    }

    /** Two rings lie flat in the dish until the bubble opens. Then they rise with the star between them, and each leans over its own way. */
    private static void dome(VoidDomeBlockEntity dome, float time, float turned, Canvas canvas) {
        float open = Mth.smoothstep(dome.open(AnimationTickHolder.getPartialTicks()));
        float high = Mth.lerp(open, -LYING, LYING), size = Mth.lerp(open, 0.7f, 1) + open * wave(time, 50) * 0.06f;
        canvas.part(OUTER, part -> part.translate(0, high, 0).rotateCentered(turned * 0.5f, Axis.Y).rotateCentered(open * 0.42f, Axis.X));
        canvas.bright(INNER, part -> part.translate(0, high, 0).rotateCentered(-turned * 0.5f, Axis.Y).rotateCentered(open * 1.01f, Axis.Z));
        canvas.bright(STAR, part -> part.translate(0.5f, 0.5f + high, 0.5f).rotateY(time * 0.02f).rotateZ(0.61f).rotateX(Mth.PI / 4)
            .scale(size, size, size).translate(-0.5f, -0.5f, -0.5f));
        if (open > 0)
            canvas.glow(0.5f + high, 0.8f + wave(time, 50) * 0.08f, ARGB.color(0.4f * open, BLUE));
    }

    private static void inverter(GravityInverterBlockEntity inverter, float time, float turned, Canvas canvas) {
        float height = 0.66f - 0.24f * Mth.clamp((float) inverter.weight(), -1, 1.2f);
        float bob = inverter.getSpeed() == 0 ? 0 : wave(time, 45) * 0.04f;
        canvas.part(WEIGHT, part -> part.translate(0, height + bob, 0).rotateCentered(turned * 0.5f, Axis.Y));
    }

    private static void phaser(PhaserBlockEntity phaser, float time, float turned, Canvas canvas) {
        canvas.part(OUTER_RING, part -> part.translate(0, 0.125f, 0).rotateCentered(turned * 0.5f, Axis.X));
        canvas.part(INNER_RING, part -> part.translate(0, 0.125f, 0).rotateCentered(turned * 0.5f, Axis.X).rotateCentered(Mth.HALF_PI + turned, Axis.Y));
        if (phaser.getSpeed() != 0)
            canvas.glow(0.625f, 0.9f, ARGB.color(0.7f, MINT));
        canvas.bright(CORE, part -> part.translate(0, 0.125f, 0).rotateCentered(turned, Axis.Y));
    }

    private static void resonator(ResonatorBlockEntity resonator, float time, float turned, Canvas canvas) {
        float shake = resonator.getSpeed() == 0 ? 0 : wave(time, 2.3f) * (resonator.inTune() ? 0.07f : 0.015f);
        canvas.part(LEFT, part -> part.rotateAround(shake, Axis.Z, 0.5f, 0.45f, 0.5f));
        canvas.part(RIGHT, part -> part.rotateAround(-shake, Axis.Z, 0.5f, 0.45f, 0.5f));
        canvas.bright(CRYSTAL, part -> part.translate(0, wave(time, 60) * 0.03f, 0).rotateCentered(turned, Axis.Y));
        if (!resonator.inTune())
            return;
        canvas.glow(0.72f, 0.9f + wave(time, 12) * 0.1f, ARGB.color(0.7f, BLUE));
        for (int i = 0; i < Math.min(HUMMING, resonator.humming().size()); i++)
            canvas.shine(resonator.humming().get(i), ARGB.color(0.3f + 0.2f * wave(time + i * 5, 14), BLUE));
        for (int i = 0; i < WAVES; i++) {
            float far = (time / 24 + (float) i / WAVES) % 1, size = 0.8f + far * 3.2f;
            canvas.bright(WAVE, part -> part.translate(0.5f, 0.9f + far * 3, 0.5f).scale(size, 1, size).translate(-0.5f, -0.5f, -0.5f)
                .color(255, 255, 255, (int) (200 * (1 - far))));
        }
    }

    private static void singularity(SingularityBlockEntity singularity, float time, float turned, Canvas canvas) {
        boolean open = singularity.getSpeed() != 0;
        float size = open ? 1 + 0.5f * singularity.fullness() + wave(time, 30) * 0.03f : 0.4f;
        if (open)
            canvas.glow(0.6875f, size * 0.85f, ARGB.color(0.9f, APRICOT));
        canvas.bright(HOLE, part -> part.translate(0.5f, 0.6875f, 0.5f).rotateY(time * 0.01f).scale(size, size, size).translate(-0.5f, -0.5f, -0.5f));
        if (open)
            canvas.bright(DISC, part -> part.translate(0.5f, 0.6875f, 0.5f).rotateY(time * 0.006f).rotateX(0.28f).rotateY(-turned * 0.5f)
                .scale(size, 1, size).translate(-0.5f, -0.5f, -0.5f));
    }

    private static void heart(HeartBlockEntity heart, float time, float turned, Canvas canvas) {
        float beat = heart.getSpeed() == 0 ? 0 : beat(time / heart.beatTicks() % 1);
        float wide = 1 + beat * 0.16f, high = 1 + beat * 0.09f;
        if (heart.getSpeed() != 0)
            canvas.glow(0.5f, 1 + beat * 0.5f, ARGB.color(0.25f + beat * 0.5f, PINK));
        canvas.part(FLESH, part -> part.translate(0.5f, 0.5f, 0.5f).scale(wide, high, wide).translate(-0.5f, -0.5f, -0.5f));
    }

    /** Two thumps and a rest. */
    private static float beat(float at) {
        return Math.max(thump(at, 0.1f), 0.7f * thump(at, 0.32f));
    }

    private static float thump(float at, float when) {
        return Math.max(0, 1 - Math.abs(at - when) / 0.1f);
    }
}
