package io.github.soryyyn.sticky.client.belt;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.AllPartialModels;
import com.zurrtum.create.client.catnip.render.SpriteShiftEntry;
import com.zurrtum.create.client.catnip.render.SpriteShifter;
import com.zurrtum.create.client.content.kinetics.belt.BeltRenderer;
import com.zurrtum.create.client.flywheel.api.visualization.VisualizationManager;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.sticky.CreateSticky;
import io.github.soryyyn.sticky.belt.BeltCoat;
import io.github.soryyyn.sticky.belt.StickyBelt;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * How a Sticky Belt looks: Create's belt models and scrolling, with Create's belt textures recoloured to see-through
 * honey or slime as the game loads (assets/minecraft/atlases/blocks.json, tools/sticky_belt_palette.py). Items on a
 * vertical one lie flat on the face that carries them.
 */
public final class StickyBeltLook {
    private static final Map<BeltCoat, Map<PartialModel, PartialModel>> PARTIALS = new EnumMap<>(BeltCoat.class);
    private static final Map<BeltCoat, SpriteShiftEntry> BELT = new EnumMap<>(BeltCoat.class);
    private static final Map<BeltCoat, SpriteShiftEntry> BELT_DIAGONAL = new EnumMap<>(BeltCoat.class);

    static {
        for (BeltCoat coat : List.of(BeltCoat.HONEY, BeltCoat.SLIME)) {
            String suffix = "_" + coat.getSerializedName();
            BELT.put(coat, SpriteShifter.get(Identifier.fromNamespaceAndPath("create", "block/belt" + suffix),
                Identifier.fromNamespaceAndPath("create", "block/belt_scroll" + suffix)));
            BELT_DIAGONAL.put(coat, SpriteShifter.get(Identifier.fromNamespaceAndPath("create", "block/belt_diagonal" + suffix),
                Identifier.fromNamespaceAndPath("create", "block/belt_diagonal_scroll" + suffix)));
        }
    }

    private StickyBeltLook() {
    }

    /** Registers the coated models before the game loads models, and rebuilds a belt's look when its coat changes. */
    public static void init() {
        for (BeltCoat coat : List.of(BeltCoat.HONEY, BeltCoat.SLIME)) {
            coated(coat, AllPartialModels.BELT_START, "start");
            coated(coat, AllPartialModels.BELT_MIDDLE, "middle");
            coated(coat, AllPartialModels.BELT_END, "end");
            coated(coat, AllPartialModels.CASING_BELT_START, "casing_start");
            coated(coat, AllPartialModels.CASING_BELT_MIDDLE, "casing_middle");
            coated(coat, AllPartialModels.CASING_BELT_END, "casing_end");
            coated(coat, AllPartialModels.CASING_BELT_START_VERTICAL, "casing_start_vertical");
            coated(coat, AllPartialModels.CASING_BELT_MIDDLE_VERTICAL, "casing_middle_vertical");
            coated(coat, AllPartialModels.CASING_BELT_END_VERTICAL, "casing_end_vertical");
            coated(coat, AllPartialModels.CASING_BELT_MIDDLE_VERTICAL_PULLEY, "casing_middle_vertical_pulley");
            coated(coat, AllPartialModels.BELT_DIAGONAL_START, "diagonal_start");
            coated(coat, AllPartialModels.BELT_DIAGONAL_MIDDLE, "diagonal_middle");
            coated(coat, AllPartialModels.BELT_DIAGONAL_END, "diagonal_end");
            coated(coat, AllPartialModels.CASING_BELT_DIAGONAL_START, "casing_diagonal_start");
            coated(coat, AllPartialModels.CASING_BELT_DIAGONAL_MIDDLE, "casing_diagonal_middle");
            coated(coat, AllPartialModels.CASING_BELT_DIAGONAL_END, "casing_diagonal_end");
        }
        StickyBelt.setClientHook(belt -> {
            VisualizationManager manager = belt.getLevel() == null ? null : VisualizationManager.get(belt.getLevel());
            if (manager == null)
                return;
            manager.blockEntities().queueRemove(belt);
            manager.blockEntities().queueAdd(belt);
        });
    }

    private static void coated(BeltCoat coat, PartialModel plain, String name) {
        PARTIALS.computeIfAbsent(coat, c -> new IdentityHashMap<>())
            .put(plain, PartialModel.of(CreateSticky.asResource("block/" + coat.getSerializedName() + "_belt/" + name)));
    }

    /** The model for a belt part with this coat (the plain one without a coat). */
    public static PartialModel partial(PartialModel plain, BeltCoat coat) {
        Map<PartialModel, PartialModel> coated = PARTIALS.get(coat);
        return coated == null ? plain : coated.getOrDefault(plain, plain);
    }

    /** The scrolling texture for this coat, or null for an uncoated belt (Create picks it then). */
    @Nullable
    public static SpriteShiftEntry spriteShift(BeltCoat coat, boolean diagonal) {
        return (diagonal ? BELT_DIAGONAL : BELT).get(coat);
    }

    /**
     * One item on a vertical sticky belt, drawn from the belt's start (the pose is already there): moved along the
     * belt, turned so "up" is the face it rides, then laid down like Create lays items on a flat belt.
     */
    public static void renderVerticalItem(BeltRenderer.BeltItemState item, Direction forward, Direction face,
                                          PoseStack ms, SubmitNodeCollector queue) {
        ms.pushPose();
        ms.translate(0, forward.getStepY() * item.offset(), 0);
        if (face.getAxis() == Direction.Axis.X)
            ms.rotateDegrees(Axis.ZP, face == Direction.WEST ? 90 : -90);
        else
            ms.rotateDegrees(Axis.XP, face == Direction.NORTH ? -90 : 90);
        ms.translate(0, 7 / 16f, 0);

        boolean blockItem = item.state().usesBlockLight();
        int count = Mth.log2(item.count()) / 2;
        Random random = new Random(item.angle());
        for (int i = 0; i <= count; i++) {
            ms.pushPose();
            ms.rotateDegrees(Axis.YP, item.angle());
            if (!blockItem) {
                ms.translate(0, -0.09375f, 0);
                ms.rotateDegrees(Axis.XP, 90);
            }
            if (blockItem && !item.box())
                ms.translate(random.nextFloat() * 0.0625f * i, 0, random.nextFloat() * 0.0625f * i);
            if (item.box()) {
                ms.translate(0, 0.25f, 0);
                ms.scale(1.5f, 1.5f, 1.5f);
            } else {
                ms.scale(0.5f, 0.5f, 0.5f);
            }
            item.state().submit(ms, queue, item.light(), OverlayTexture.NO_OVERLAY, 0);
            ms.popPose();
            if (!blockItem)
                ms.rotateDegrees(Axis.YP, 10);
            ms.translate(0, blockItem ? 0.015625f : 0.0625f, 0);
        }
        ms.popPose();
    }
}
