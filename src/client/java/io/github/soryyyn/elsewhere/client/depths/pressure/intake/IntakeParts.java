package io.github.soryyyn.elsewhere.client.depths.pressure.intake;

import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.flywheel.lib.transform.Affine;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.depths.pressure.MovingParts;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** The two flaps of an Intake. They are taller where there is no wall behind their hinge. */
final class IntakeParts implements MovingParts<IntakeBlockEntity> {
    private static final PartialModel UPPER = model("upper"), LOWER = model("lower"), TALL_UPPER = model("upper_tall"), TALL_LOWER = model("lower_tall");
    /** How far the hinges are from the back and from the sides, as tools/pressure_models.py has it. */
    private static final float HINGE = 14F / 16, WALL = 2F / 16;

    private static PartialModel model(String flap) {
        return PartialModel.of(CreateElsewhere.asResource("block/intake/flap_" + flap));
    }

    @Override
    public void place(IntakeBlockEntity intake, float partialTick, Stage stage) {
        BlockState block = intake.getBlockState();
        Direction facing = block.getValue(IntakeBlock.FACING);
        float time = AnimationTickHolder.getRenderTime(intake.getLevel());
        float angle = Mth.DEG_TO_RAD * (intake.getBehaviour(AnimationBehaviour.TYPE) instanceof IntakeFlaps flaps ? flaps.angle(partialTick, time) : 0);
        boolean above = block.getValue(IntakeBlock.JOINS.get(Direction.SOUTH)), below = block.getValue(IntakeBlock.JOINS.get(Direction.NORTH));
        open(stage.part(above ? TALL_UPPER : UPPER, facing), facing, above ? 1 : 1 - WALL, -angle);
        open(stage.part(below ? TALL_LOWER : LOWER, facing), facing, below ? 0 : WALL, angle);
    }

    /** Modelled with the mouth up, turned as the blockstate turns the walls. */
    private static void open(Affine<?> flap, Direction facing, float hinge, float angle) {
        MovingParts.face(flap, facing).translate(0, HINGE, hinge).rotateX(angle).translate(0, -HINGE, -hinge);
    }
}
