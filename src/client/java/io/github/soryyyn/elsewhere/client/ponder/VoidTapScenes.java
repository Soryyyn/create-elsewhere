package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Ponder scene of the Void Tap: a line over the edge of an End island. */
final class VoidTapScenes {
    private static final int SPEED = 64;

    private VoidTapScenes() {
    }

    /**
     * void_tap: the thin north edge of an End island, its top at y 14. A line hangs over the edge from (3, 15, 1) to (3, 9, 1), a
     * Void Tap under it at (3, 8, 1). On the island a pump at (3, 15, 2) that faces south fills the tank at (3, 15, 4) through a line, and
     * an Atmospheric Engine at (2, 15, 4) runs on that, its shaft at (1, 15, 4). A cogwheel at (4, 15, 2) turns the pump; as in Create's
     * scenes the power comes out of the ground, from a large cogwheel sunk into the island at (5, 14, 2).
     */
    static void drawing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("void_tap", "Drawing from the void");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.62f);
        scene.setSceneOffsetY(-9);
        scene.removeShadow();
        BlockPos tap = util.grid().at(3, 8, 1), top = util.grid().at(3, 15, 1), pump = util.grid().at(3, 15, 2), tank = util.grid().at(3, 15, 4);
        Selection line = util.select().fromTo(3, 9, 1, 3, 15, 1), drive = util.select().position(4, 15, 2).add(util.select().position(5, 14, 2)),
            engine = util.select().fromTo(1, 15, 4, 2, 15, 4);
        BlockPos[] cold = new BlockPos[9];
        for (int i = 0; i < 7; i++)
            cold[i] = top.below(i);
        cold[7] = pump;
        cold[8] = pump.south();
        Vec3 tapSide = util.vector().blockSurface(tap, Direction.WEST);

        scene.world().showSection(util.select().fromTo(0, 12, 1, 6, 14, 5).substract(line).substract(drive), Direction.UP);
        scene.idle(10);
        scene.world().showSection(line, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(tap), Direction.UP);
        scene.idle(15);
        PressureScenes.tell(scene, tap, nbt -> nbt.putFloat("Pulls", 1));
        scene.overlay().showText(90)
            .text("A *Void Tap* goes on the _lower end_ of a *Vacuum Line*, over the edge of the End")
            .pointAt(tapSide).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(90)
            .text("With _nothing but void_ under it, it draws the _strongest vacuum_: _10_")
            .pointAt(tapSide).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().fromTo(pump.south(), tank), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(pump), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(15);
        scene.world().setKineticSpeed(util.select().position(pump), SPEED);
        scene.world().setKineticSpeed(util.select().position(4, 15, 2), -SPEED);
        scene.world().setKineticSpeed(util.select().position(5, 14, 2), SPEED / 2f);
        PressureScenes.frost(scene, util, 10, 110, cold);
        scene.overlay().showText(100)
            .text("A *Vacuum Pump* brings that up to your machines")
            .colored(PonderPalette.INPUT).pointAt(util.vector().blockSurface(pump, Direction.WEST)).placeNearTarget().attachKeyFrame();
        for (int full = 1; full <= 10; full++) {
            scene.idle(10);
            PressureScenes.needle(scene, tank, full);
        }
        scene.idle(10);

        scene.world().showSection(engine, Direction.EAST);
        scene.idle(15);
        scene.world().setKineticSpeed(engine, SPEED);
        scene.overlay().showText(100)
            .text("It _never runs empty_, and is enough for _10_ *Atmospheric Engines*")
            .colored(PonderPalette.OUTPUT).pointAt(util.vector().topOf(2, 15, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        BlockPos under = tap.below(2);
        scene.world().setBlock(under, Blocks.END_STONE.defaultBlockState(), false);
        scene.world().showSection(util.select().position(under), Direction.EAST);
        scene.idle(15);
        PressureScenes.tell(scene, tap, nbt -> nbt.putFloat("Pulls", 0));
        scene.overlay().showOutline(PonderPalette.RED, under, util.select().position(under), 90);
        scene.overlay().showText(90)
            .text("With _a block_ anywhere under it, it draws !nothing!")
            .colored(PonderPalette.RED).pointAt(tapSide).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }
}
