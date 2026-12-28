package io.github.soryyyn.elsewhere.client.depths.pressure.intake;

import com.zurrtum.create.client.catnip.animation.AnimationTickHolder;
import com.zurrtum.create.client.flywheel.lib.model.baked.PartialModel;
import com.zurrtum.create.client.flywheel.lib.transform.Affine;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.animation.AnimationBehaviour;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.depths.pressure.MovingParts;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.intake.Weight;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** The two flaps of an Intake, frosted like its walls. They are taller where there is no wall behind their hinge. */
final class IntakeParts implements MovingParts<IntakeBlockEntity> {
    private static final PartialModel[] UPPER = models("upper"), LOWER = models("lower"), TALL_UPPER = models("upper_tall"), TALL_LOWER = models("lower_tall");
    /** How far the hinges are from the back and from the sides, as tools/pressure_models.py has it. */
    private static final float HINGE = 14F / 16, WALL = 2F / 16;

    private static PartialModel[] models(String flap) {
        PartialModel[] models = new PartialModel[Weight.values().length + 1];
        for (int frost = 0; frost < models.length; frost++)
            models[frost] = PartialModel.of(CreateElsewhere.asResource("block/intake/flap_" + flap + (frost > 0 ? "_frost_" + frost : "")));
        return models;
    }

    @Override
    public void place(IntakeBlockEntity intake, float partialTick, Stage stage) {
        BlockState block = intake.getBlockState();
        Direction facing = block.getValue(IntakeBlock.FACING);
        float time = AnimationTickHolder.getRenderTime(intake.getLevel());
        float angle = Mth.DEG_TO_RAD * (intake.getBehaviour(AnimationBehaviour.TYPE) instanceof IntakeFlaps flaps ? flaps.angle(partialTick, time) : 0);
        int frost = block.getValue(IntakeBlock.FROST);
        boolean above = block.getValue(IntakeBlock.JOINS.get(Direction.SOUTH)), below = block.getValue(IntakeBlock.JOINS.get(Direction.NORTH));
        open(stage.part((above ? TALL_UPPER : UPPER)[frost], facing), facing, above ? 1 : 1 - WALL, -angle);
        open(stage.part((below ? TALL_LOWER : LOWER)[frost], facing), facing, below ? 0 : WALL, angle);
    }

    /** Modelled with the mouth up, turned as the blockstate turns the walls. */
    private static void open(Affine<?> flap, Direction facing, float hinge, float angle) {
        MovingParts.face(flap, facing).translate(0, HINGE, hinge).rotateX(angle).translate(0, -HINGE, -hinge);
    }
}
