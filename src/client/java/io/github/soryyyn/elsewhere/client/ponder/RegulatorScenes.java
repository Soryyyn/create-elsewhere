package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** The Ponder scene of the Vacuum Regulator. As in {@link PressureScenes}, what the server would do is done by hand here. */
final class RegulatorScenes {
    private static final int SET = 4;

    private RegulatorScenes() {
    }

    /**
     * vacuum_regulator: a Vacuum Regulator at (3, 1, 3) that faces west, with a line on either side. The one at its back, (4, 1, 3) and
     * (5, 1, 3), leads to a tank at (6, 1, 3), the one at its front, (2, 1, 3) and (1, 1, 3), to the side of an Intake at (0, 1, 3) that
     * faces north. Its flaps show the strength.
     */
    static void setting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("vacuum_regulator", "Setting the strength of a vacuum");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.9f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos regulator = util.grid().at(3, 1, 3), tank = util.grid().at(6, 1, 3), intake = util.grid().at(0, 1, 3);
        BlockPos[] ahead = {regulator.west(), regulator.west(2)}, behind = {regulator.east(), regulator.east(2)};
        Selection regulatorAt = util.select().position(regulator), front = util.select().fromTo(regulator.west(), regulator.west(2)),
            back = util.select().fromTo(regulator.east(), regulator.east(2));
        Vec3 wheel = util.vector().topOf(regulator), tankTop = util.vector().topOf(tank);

        scene.world().showSection(regulatorAt, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(front.add(back), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(90)
            .text("A *Vacuum Regulator* sets _how strong_ the vacuum in a line is")
            .pointAt(wheel).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.overlay().showOutlineWithText(util.select().fromTo(regulator.west(), regulator.west(2)), 80)
            .text("It does so for all that is _at its front_, the side with the steel plate")
            .colored(PonderPalette.OUTPUT).pointAt(util.vector().blockSurface(regulator.west(), Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        PressureScenes.needle(scene, tank, 10);
        scene.world().showSection(util.select().position(tank), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(intake), Direction.DOWN);
        scene.idle(15);
        PressureScenes.frost(scene, util, 10, 110, ahead);
        PressureScenes.frost(scene, util, 10, 110, behind);
        scene.overlay().showText(100)
            .text("At first it changes _nothing_: strength 10 goes in, strength _10_ comes out")
            .pointAt(wheel).attachKeyFrame();
        comesOut(scene, regulator, intake, 10, false);
        scene.idle(110);

        scene.overlay().showFilterSlotInput(wheel, Direction.UP, 90);
        scene.overlay().showControls(wheel, Pointing.DOWN, 60).rightClick();
        scene.idle(7);
        scene.overlay().showText(90)
            .text("_Right-click_ the wheel or a gauge to set it, from _0 to 10_")
            .pointAt(wheel).attachKeyFrame();
        scene.idle(45);
        scene.world().modifyBlockEntity(regulator, VacuumRegulatorBlockEntity.class, be -> be.set(SET));
        comesOut(scene, regulator, intake, SET, true);
        PressureScenes.frost(scene, util, SET, 0, ahead);
        scene.idle(20);
        comesOut(scene, regulator, intake, SET, false);
        scene.idle(38);
        scene.overlay().showText(90)
            .text("Now it comes out _weaker_, but _just as much_ of it. Nothing is lost")
            .colored(PonderPalette.OUTPUT).pointAt(wheel).attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(110)
            .text("It never makes vacuum _stronger_. What is weaker than that goes through _as it is_")
            .pointAt(wheel).attachKeyFrame();
        scene.idle(120);

        scene.overlay().showOutlineWithText(util.select().position(tank), 100)
            .text("So one *Vacuum Tank* with strong vacuum also runs what needs a _weaker_ one")
            .colored(PonderPalette.GREEN).pointAt(tankTop).attachKeyFrame();
        scene.idle(110);
        scene.markAsFinished();
    }

    /** How strong what comes out at its front is now, on its gauges and at the Intake, and whether it hisses. */
    private static void comesOut(CreateSceneBuilder scene, BlockPos regulator, BlockPos intake, int strength, boolean hisses) {
        PressureScenes.tell(scene, regulator, nbt -> {
            nbt.putInt("Out", strength);
            nbt.putBoolean("Hisses", hisses);
        });
        IntakeScenes.fill(scene, strength, intake);
    }
}
