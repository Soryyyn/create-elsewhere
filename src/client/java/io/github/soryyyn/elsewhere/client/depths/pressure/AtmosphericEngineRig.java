package io.github.soryyyn.elsewhere.client.depths.pressure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zurrtum.create.client.content.kinetics.base.KineticBlockEntityRenderer;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.pressure.AtmosphericEngineBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Where the moving parts of an Atmospheric Engine stand as its shaft turns: a crank on the shaft, a rod from its pin up into
 * the piston, the piston sliding in the cylinder above. The parts are modelled with the shaft out of the north side at
 * the top of the stroke (tools/atmospheric_engine.py), and turned to the block's facing the way its blockstate turns it.
 */
final class AtmosphericEngineRig {
    static final PartialModel CRANK = PartialModel.of(CreateElsewhere.asResource("block/atmospheric_engine/crank"));
    static final PartialModel ROD = PartialModel.of(CreateElsewhere.asResource("block/atmospheric_engine/rod"));
    static final PartialModel PISTON = PartialModel.of(CreateElsewhere.asResource("block/atmospheric_engine/piston"));
    private static final float AXLE = 8 / 16F;
    private static final float THROW = 2 / 16F;
    private static final float ROD_LENGTH = 3.5F / 16F;
    private static final float PIN = AXLE + THROW;

    private AtmosphericEngineRig() {
    }

    /** Loads the class, so the parts are known before the models load. */
    static void init() {
    }

    /** The crank's turn in the model, in radians, keeping step with the shaft it drives. */
    static float angle(AtmosphericEngineBlockEntity engine) {
        Direction facing = engine.getBlockState().getValue(BlockStateProperties.FACING);
        float angle = KineticBlockEntityRenderer.getAngleForBe(engine, engine.getBlockPos(), facing.getAxis());
        // the model's z runs from the shaft back to the holder: on a positive facing that is against the world axis
        return facing.getAxisDirection() == AxisDirection.POSITIVE ? -angle : angle;
    }

    static void crank(PoseStack stack, Direction facing, float angle) {
        face(stack, facing);
        stack.rotateAround(Axis.ZP.rotation(angle), AXLE, AXLE, 0);
    }

    /** The rod hangs on the pin and leans so that its top stays under the piston. */
    static void rod(PoseStack stack, Direction facing, float angle) {
        float sin = Mth.sin(angle);
        face(stack, facing);
        stack.translate(-THROW * sin, THROW * Mth.cos(angle) - THROW, 0);
        stack.rotateAround(Axis.ZP.rotation((float) -Math.asin(THROW / ROD_LENGTH * sin)), AXLE, PIN, 0);
    }

    static void piston(PoseStack stack, Direction facing, float angle) {
        float sin = Mth.sin(angle);
        float rise = Mth.sqrt(ROD_LENGTH * ROD_LENGTH - THROW * THROW * sin * sin);
        face(stack, facing);
        stack.translate(0, THROW * Mth.cos(angle) + rise - THROW - ROD_LENGTH, 0);
    }

    /** Turns the model, which faces north, the way the blockstate turns the housing to face {@code facing}. */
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
}
