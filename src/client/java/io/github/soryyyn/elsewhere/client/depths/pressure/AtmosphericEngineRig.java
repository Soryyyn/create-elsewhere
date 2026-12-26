package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.MovingTexture;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What moves in an Atmospheric Engine: the shaft, and the piston's head, which the air slams towards the holder once a
 * turn and which creeps back out. The parts are modelled standing on the holder with the shaft up
 * (tools/pressure_models.py), and turned to the block's facing the way its blockstate turns the body.
 */
final class AtmosphericEngineRig {
    static final PartialModel SHAFT = model("shaft");
    static final List<Part> PARTS = List.of(new Part(SHAFT, true, false, false), new Part(model("head"), false, true, false),
        new Part(model("streaks_running"), false, false, true));
    static final MovingTexture STREAKS = MovingTexture.block("atmospheric_engine_running");
    /** The parts of a turn at which the head hits the bottom, and at which it starts back out. */
    static final float HITS = 0.2F, RISES = 0.3F;
    /** Pixels the head goes in. */
    private static final float STROKE = 3;

    private AtmosphericEngineRig() {
    }

    /** Loads the class, so the parts are known before the models load. */
    static void init() {
    }

    /** The shaft's turn in the model, in radians. */
    static float angle(AtmosphericEngineBlockEntity engine) {
        Direction facing = engine.getBlockState().getValue(BlockStateProperties.FACING);
        float angle = KineticBlockEntityRenderer.getAngleForBe(engine, engine.getBlockPos(), facing.getAxis());
        return facing.getAxisDirection() == AxisDirection.POSITIVE ? angle : -angle;
    }

    /** How far the engine is through its stroke, from 0 to 1, whichever way it turns. */
    static float stroke(AtmosphericEngineBlockEntity engine) {
        Direction facing = engine.getBlockState().getValue(BlockStateProperties.FACING);
        float angle = KineticBlockEntityRenderer.getAngleForBe(engine, engine.getBlockPos(), facing.getAxis());
        return Mth.frac(angle * Math.signum(engine.getSpeed()) / Mth.TWO_PI);
    }

    /** How far in the head is, from 0 to 1. */
    static float pressed(AtmosphericEngineBlockEntity engine) {
        if (engine.getSpeed() == 0)
            return 0;
        float stroke = stroke(engine);
        if (stroke < HITS)
            return Mth.square(stroke / HITS);
        return stroke < RISES ? 1 : 1 - Mth.smoothstep((stroke - RISES) / (1 - RISES));
    }

    /** Turns the model, whose shaft points up, the way the blockstate turns the body to face {@code facing}. */
    static void face(PoseStack stack, Direction facing) {
        stack.translate(0.5F, 0.5F, 0.5F);
        switch (facing) {
            case EAST -> stack.rotate(Axis.YN, Mth.HALF_PI);
            case SOUTH -> stack.rotate(Axis.YN, Mth.PI);
            case WEST -> stack.rotate(Axis.YP, Mth.HALF_PI);
            default -> {
            }
        }
        if (facing == Direction.DOWN)
            stack.rotate(Axis.XN, Mth.PI);
        else if (facing != Direction.UP)
            stack.rotate(Axis.XN, Mth.HALF_PI);
        stack.translate(-0.5F, -0.5F, -0.5F);
    }

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/atmospheric_engine/" + name));
    }

    /**
     * @param turns   turns with the shaft
     * @param strokes goes in and out with the head
     * @param running shows only while the engine runs
     */
    record Part(PartialModel model, boolean turns, boolean strokes, boolean running) {
        void place(PoseStack stack, Direction facing, float angle, float pressed) {
            face(stack, facing);
            if (turns)
                stack.rotateAround(Axis.YP.rotation(angle), 0.5F, 0, 0.5F);
            if (strokes)
                stack.translate(0, -STROKE / 16 * pressed, 0);
        }
    }
}
