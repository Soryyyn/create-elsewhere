package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity.Status;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The Ponder scene of the Abyssal Pulley. */
final class AbyssalPulleyScenes {
    /** The hose moves 1/8 block a tick at this speed. */
    private static final int SLOW = 64;
    private static final int FAST = 256;

    private AbyssalPulleyScenes() {
    }

    /**
     * abyssal_pulley: the edge of an End island, its top at y 25, with a ledge at (3, 23, 1). Over the edge a Pulley at
     * (3, 26, 1), its shaft side west, with a cogwheel at (2, 26, 1). On its pipe side a glass pipe at (4, 26, 1), a pump
     * at (5, 26, 1) and a Fluid Tank from (6, 26, 1) up. One shaft behind them, from (0, 26, 2) to (5, 26, 2), drives
     * both: its cogwheels are at (2, 26, 2) and (5, 26, 2). As in Create's scenes the power comes out of the ground at the
     * edge: a large cogwheel sunk in at (0, 25, 3) turns the cogwheel at (0, 26, 2). The block at (3, 0, 1) is never shown:
     * it ends the hose there, as the bottom of the world does, because how deep Ponder's own world goes depends on the
     * dimension the player is in. That is far enough down for the hose to leave the screen in a big window too.
     */
    static void drawing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("abyssal_pulley", "Drawing Gloam from the void");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.62f);
        scene.setSceneOffsetY(-22.6f);
        scene.removeShadow();
        BlockPos pulley = util.grid().at(3, 26, 1), ledge = util.grid().at(3, 23, 1), hose = util.grid().at(3, 22, 1),
            pump = util.grid().at(5, 26, 1);
        Selection pulleyAt = util.select().position(pulley), cog = util.select().position(2, 26, 1),
            drive = util.select().fromTo(0, 26, 2, 2, 26, 2), pumpDrive = util.select().fromTo(3, 26, 2, 5, 26, 2);

        scene.world().showSection(util.select().fromTo(0, 23, 1, 6, 25, 6), Direction.UP);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(0, 26, 5, 6, 28, 6), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(pulleyAt, Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(100)
            .text("The Abyssal Pulley draws Gloam out of the void. It works _only in the End_, at the edge of an island")
            .pointAt(util.vector().topOf(pulley)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(cog.copy().add(drive), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70)
            .text("_Turn it_, and its hose sinks into the dark")
            .pointAt(util.vector().blockSurface(pulley, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(25);
        turn(scene, util, SLOW);
        scene.idle(55);

        scene.overlay().showOutlineWithText(util.select().position(ledge), 80)
            .text("!A block in the way! stops the hose, and nothing comes up")
            .colored(PonderPalette.RED).pointAt(util.vector().blockSurface(ledge, Direction.WEST)).placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);
        scene.world().destroyBlock(ledge);
        scene.idle(15);
        scene.overlay().showText(110)
            .text("It needs _open air_ all the way down to the _bottom of the world_")
            .pointAt(util.vector().centerOf(hose)).placeNearTarget().attachKeyFrame();
        scene.idle(125);

        scene.world().modifyBlockEntityNBT(pulleyAt, AbyssalPulleyBlockEntity.class,
            nbt -> nbt.putInt("Status", Status.DRAWING.ordinal()));
        draw(scene, pulley);
        scene.idle(15);
        scene.overlay().showText(90)
            .text("There it draws Gloam into its own tank, and the void _never runs dry_")
            .pointAt(util.vector().centerOf(pulley.below())).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().fromTo(4, 26, 1, 6, 27, 1), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(pumpDrive, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(90)
            .text("Pull it out with a *pump*, on the side _opposite the shaft_")
            .pointAt(util.vector().topOf(pulley.east())).placeNearTarget().attachKeyFrame();
        scene.idle(10);
        scene.world().propagatePipeChange(pump);
        pump(scene, pulley, 90);

        turn(scene, util, FAST);
        scene.world().propagatePipeChange(pump);
        scene.overlay().showText(80)
            .text("The _faster_ it turns, the more it draws")
            .pointAt(util.vector().blockSurface(pulley, Direction.WEST)).placeNearTarget().attachKeyFrame();
        pump(scene, pulley, 90);
        scene.markAsFinished();
    }

    /** Positive lowers the hose. The shaft behind turns the other way than the Pulley and the pump. */
    private static void turn(CreateSceneBuilder scene, SceneBuildingUtil util, int speed) {
        scene.world().setKineticSpeed(util.select().fromTo(2, 26, 1, 5, 26, 1), speed);
        scene.world().setKineticSpeed(util.select().fromTo(0, 26, 2, 5, 26, 2), -speed);
        scene.world().setKineticSpeed(util.select().position(0, 25, 3), speed / 2f);
    }

    private static void draw(CreateSceneBuilder scene, BlockPos pulley) {
        scene.world().modifyBlockEntity(pulley, AbyssalPulleyBlockEntity.class,
            be -> be.tank().draw(be.tank().getMaxAmountPerStack()));
    }

    /** The pump really empties the Pulley's tank, but only a server fills it: full again each tick, so it never runs dry. */
    private static void pump(CreateSceneBuilder scene, BlockPos pulley, int ticks) {
        for (int i = 0; i < ticks; i++) {
            draw(scene, pulley);
            scene.idle(1);
        }
    }
}
