package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.content.fluids.tank.FluidTankBlockEntity;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity;
import io.github.soryyyn.elsewhere.abyssal.AbyssalPulleyBlockEntity.Status;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gloam.GloamTank;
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
     * abyssal_pulley: the edge of an End island, its top at y 5, with a ledge at (3, 3, 1). Over the edge a Pulley at
     * (3, 6, 1), its shaft side west: cogwheels at (2, 6, 1) and (2, 6, 2) and a motor at (1, 6, 2). On its pipe side a
     * pipe at (4, 6, 1), a pump at (4, 6, 2) and a Fluid Tank from (4, 6, 3) up; the pump's cogwheel at (5, 6, 2) and its
     * motor at (5, 6, 3). The motors stand still. The block at (3, 0, 1) is never shown: it ends the hose there, as the
     * bottom of the world does, because how deep Ponder's own world goes depends on the dimension the player is in.
     */
    static void drawing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("abyssal_pulley", "Drawing Gloam from the void");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.65f);
        scene.setSceneOffsetY(-2.6f);
        scene.removeShadow();
        BlockPos pulley = util.grid().at(3, 6, 1), ledge = util.grid().at(3, 3, 1), hose = util.grid().at(3, 2, 1),
            pump = util.grid().at(4, 6, 2), tank = util.grid().at(4, 6, 3);
        Selection pulleyAt = util.select().position(pulley), pumpAt = util.select().position(pump),
            cog = util.select().position(2, 6, 1),
            drive = util.select().fromTo(1, 6, 2, 2, 6, 2),
            pumpDrive = util.select().fromTo(5, 6, 2, 5, 6, 3);

        scene.world().showSection(util.select().fromTo(0, 3, 1, 6, 5, 6), Direction.UP);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(0, 6, 5, 6, 8, 6), Direction.DOWN);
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
        turn(scene, pulleyAt, cog, drive, SLOW);
        scene.idle(55);

        scene.overlay().showOutlineWithText(util.select().position(ledge), 80)
            .text("!A block in the way! stops the hose, and nothing comes up")
            .colored(PonderPalette.RED).pointAt(util.vector().blockSurface(ledge, Direction.WEST)).placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);
        scene.world().destroyBlock(ledge);
        scene.idle(15);
        scene.overlay().showText(80)
            .text("It needs _open air_ all the way down to the _bottom of the world_")
            .pointAt(util.vector().centerOf(hose)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.world().modifyBlockEntityNBT(pulleyAt, AbyssalPulleyBlockEntity.class,
            nbt -> nbt.putInt("Status", Status.DRAWING.ordinal()));
        scene.world().modifyBlockEntity(pulley, AbyssalPulleyBlockEntity.class,
            be -> be.tank().draw(500 * GloamTank.MB));
        scene.idle(15);
        scene.overlay().showText(90)
            .text("There it draws Gloam into its own tank, and the void _never runs dry_")
            .pointAt(util.vector().centerOf(pulley.below())).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().fromTo(4, 6, 1, 4, 8, 3), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(pumpDrive, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(90)
            .text("Pull it out with a *pump*, on the side _opposite the shaft_")
            .pointAt(util.vector().topOf(pulley.east())).placeNearTarget().attachKeyFrame();
        scene.idle(10);
        scene.world().setKineticSpeed(pumpAt, SLOW);
        scene.world().setKineticSpeed(pumpDrive, -SLOW);
        scene.world().propagatePipeChange(pump);
        fill(scene, tank, 8, 10, 500);
        scene.idle(10);

        turn(scene, pulleyAt, cog, drive, FAST);
        scene.overlay().showText(80)
            .text("The _faster_ it turns, the more it draws")
            .pointAt(util.vector().blockSurface(pulley, Direction.WEST)).placeNearTarget().attachKeyFrame();
        fill(scene, tank, 9, 10, 2000);
        scene.markAsFinished();
    }

    /** Positive lowers the hose. The cogwheel over the void turns with the Pulley, the one that drives it the other way. */
    private static void turn(CreateSceneBuilder scene, Selection pulley, Selection cog, Selection drive, int speed) {
        scene.world().setKineticSpeed(pulley.copy().add(cog), speed);
        scene.world().setKineticSpeed(drive, -speed);
    }

    private static void fill(CreateSceneBuilder scene, BlockPos tank, int steps, int ticks, int millibuckets) {
        for (int i = 0; i < steps; i++) {
            scene.world().modifyBlockEntity(tank, FluidTankBlockEntity.class, be -> be.getTankInventory()
                .insert(new FluidStack(ElsewhereFluids.GLOAM, millibuckets * GloamTank.MB)));
            scene.idle(ticks);
        }
    }
}
