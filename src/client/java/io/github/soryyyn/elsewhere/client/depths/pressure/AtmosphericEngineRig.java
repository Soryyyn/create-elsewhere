package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlock;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlock.Look;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What moves in an Atmospheric Engine, for each of its looks: parts that turn with the shaft, and parts that slide
 * towards the holder and back once a turn. They are modelled with the shaft out of the north side, at the front end of
 * the stroke (tools/atmospheric_engine.py), and turned to the block's facing the way its blockstate turns it.
 */
final class AtmosphericEngineRig {
    private static final Part SHAFT = turning("shaft");
    private static final Map<Look, List<Part>> PARTS = new EnumMap<>(Map.of(
        Look.PISTON, List.of(SHAFT, sliding("piston/head", 2), new Part(model("piston/streaks"), false, 0, true)),
        Look.BELLOWS, List.of(SHAFT, sliding("bellows/front", 3), sliding("bellows/pleat_0", 2.4F), sliding("bellows/pleat_1", 1.8F),
            sliding("bellows/pleat_2", 1.2F), sliding("bellows/pleat_3", 0.6F)),
        Look.TURBINE, List.of(SHAFT, turning("turbine/rotor"))));

    private AtmosphericEngineRig() {
    }

    /** Loads the class, so the parts are known before the models load. */
    static void init() {
    }

    static List<Part> parts(BlockState engine) {
        return PARTS.get(engine.getValue(AtmosphericEngineBlock.LOOK));
    }

    /** The shaft's turn in the model, in radians. */
    static float angle(AtmosphericEngineBlockEntity engine) {
        Direction facing = engine.getBlockState().getValue(BlockStateProperties.FACING);
        float angle = KineticBlockEntityRenderer.getAngleForBe(engine, engine.getBlockPos(), facing.getAxis());
        // the model's z runs from the shaft back to the holder: on a positive facing that is against the world axis
        return facing.getAxisDirection() == AxisDirection.POSITIVE ? -angle : angle;
    }

    /** Turns the model, which faces north, the way the blockstate turns the body to face {@code facing}. */
    private static void face(PoseStack stack, Direction facing) {
        stack.translate(0.5F, 0.5F, 0.5F);
        switch (facing) {
            case EAST -> stack.rotate(Axis.YN, Mth.HALF_PI);
            case SOUTH -> stack.rotate(Axis.YP, Mth.PI);
            case WEST -> stack.rotate(Axis.YP, Mth.HALF_PI);
            case UP -> stack.rotate(Axis.XP, Mth.HALF_PI);
            case DOWN -> stack.rotate(Axis.XN, Mth.HALF_PI);
            default -> {
            }
        }
        stack.translate(-0.5F, -0.5F, -0.5F);
    }

    private static PartialModel model(String name) {
        return PartialModel.of(CreateElsewhere.asResource("block/atmospheric_engine/" + name));
    }

    private static Part turning(String name) {
        return new Part(model(name), true, 0, false);
    }

    private static Part sliding(String name, float pixels) {
        return new Part(model(name), false, pixels, false);
    }

    /**
     * @param turns   turns with the shaft
     * @param slides  pixels it slides towards the holder and back
     * @param running shows only while the engine runs
     */
    record Part(PartialModel model, boolean turns, float slides, boolean running) {
        void place(PoseStack stack, Direction facing, float angle) {
            face(stack, facing);
            if (turns)
                stack.rotateAround(Axis.ZP.rotation(angle), 0.5F, 0.5F, 0);
            else
                stack.translate(0, 0, slides / 16 * (1 - Mth.cos(angle)) / 2);
        }
    }
}
