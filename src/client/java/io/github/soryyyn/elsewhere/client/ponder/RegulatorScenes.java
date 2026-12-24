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
    private static final int SET = 4, WEAK = 2;

    private RegulatorScenes() {
    }

    /**
     * vacuum_regulator: a Vacuum Regulator at (3, 1, 3) that faces west, with a line on either side. The one at its back, (4, 1, 3) and
     * (5, 1, 3), leads to a tank at (6, 1, 3), the one at its front, (2, 1, 3) and (1, 1, 3), to the side of an Intake at (0, 1, 3) that
     * faces north. Its flaps show the VU.
     */
    static void setting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("vacuum_regulator", "Setting the strength of a vacuum");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.9f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos regulator = util.grid().at(3, 1, 3), tank = util.grid().at(6, 1, 3), intake = util.grid().at(0, 1, 3);
        BlockPos[] cold = {regulator.west(), regulator.west(2), regulator.east(), regulator.east(2)};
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
        PressureScenes.frost(scene, util, true, 60, cold);
        scene.overlay().showText(100)
            .text("At first it lets _everything_ through: 10 VU go in, _10 VU_ come out")
            .pointAt(wheel).attachKeyFrame();
        for (int vu = 1; vu <= 10; vu++) {
            pulls(scene, regulator, intake, vu, false);
            scene.idle(5);
        }
        scene.idle(10);
        PressureScenes.frost(scene, util, false, 0, cold);
        scene.idle(50);

        scene.overlay().showFilterSlotInput(wheel, Direction.UP, 90);
        scene.overlay().showControls(wheel, Pointing.DOWN, 60).rightClick();
        scene.idle(7);
        scene.overlay().showText(90)
            .text("_Right-click_ the wheel or a gauge to set it, from _0 to 10 VU_")
            .pointAt(wheel).attachKeyFrame();
        scene.idle(45);
        scene.world().modifyBlockEntity(regulator, VacuumRegulatorBlockEntity.class, be -> be.set(SET));
        for (int vu = 9; vu >= SET; vu--) {
            pulls(scene, regulator, intake, vu, vu > SET);
            scene.idle(8);
        }
        scene.idle(10);
        scene.overlay().showText(90)
            .text("Turned down, it lets air into its front, with a hiss. That vacuum is !lost!")
            .colored(PonderPalette.RED).pointAt(wheel).attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(110)
            .text("It only makes vacuum _weaker_. When the tank gets weaker than that, so does its front")
            .pointAt(tankTop).attachKeyFrame();
        for (int vu = 9; vu >= WEAK; vu--) {
            scene.idle(8);
            PressureScenes.needle(scene, tank, vu);
            if (vu < SET)
                pulls(scene, regulator, intake, vu, false);
        }
        scene.idle(60);

        scene.overlay().showOutlineWithText(util.select().position(tank), 100)
            .text("Keep your *Vacuum Tanks* _behind it_, so it never lets air into them")
            .colored(PonderPalette.GREEN).pointAt(tankTop).attachKeyFrame();
        scene.idle(110);
        scene.markAsFinished();
    }

    /** What comes out at its front now, on its gauges and at the Intake, and whether it lets air in. */
    private static void pulls(CreateSceneBuilder scene, BlockPos regulator, BlockPos intake, int vu, boolean hisses) {
        PressureScenes.tell(scene, regulator, nbt -> {
            nbt.putFloat("Out", vu);
            nbt.putFloat("Lost", hisses ? 1 : 0);
        });
        IntakeScenes.fill(scene, vu, intake);
    }
}
