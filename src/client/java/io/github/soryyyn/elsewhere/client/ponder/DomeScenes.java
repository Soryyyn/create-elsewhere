package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.element.ElementLink;
import com.zurrtum.create.client.ponder.api.element.ParrotElement;
import com.zurrtum.create.client.ponder.api.element.ParrotPose;
import com.zurrtum.create.client.ponder.api.element.WorldSectionElement;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** The Ponder scene of the Void Dome. */
final class DomeScenes {
    private static final int SLOW = 16, SINKS = 3;

    private DomeScenes() {
    }

    /**
     * void_dome: a raft of planks that hangs from a rope at (4, 1, 4), on it a Void Dome at (2, 2, 2) that a cogwheel at (2, 1, 2)
     * turns from below. Two more at (2, 1, 3) and (2, 1, 4) bring the power from a large cogwheel off the raft at (3, 1, 5).
     */
    static void bubble(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("void_dome", "Keeping the void out");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.68f);
        scene.removeShadow();
        BlockPos dome = util.grid().at(2, 2, 2), under = dome.below();
        Selection turned = util.select().fromTo(under, dome), drive = util.select().fromTo(2, 1, 3, 2, 1, 4).add(util.select().position(3, 1, 5));
        Vec3 side = util.vector().blockSurface(dome, Direction.WEST);

        ElementLink<WorldSectionElement> raft = scene.world().showIndependentSection(
            util.select().layer(0).add(util.select().fromTo(4, 1, 4, 4, 12, 4)), Direction.UP);
        scene.idle(10);
        scene.world().showSectionAndMerge(turned, Direction.DOWN, raft);
        scene.idle(20);
        scene.overlay().showText(90)
            .text("Deep down, the void !kills!. A *Void Dome* keeps it out")
            .pointAt(side).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        ElementLink<WorldSectionElement> power = scene.world().showIndependentSection(drive, Direction.NORTH);
        scene.idle(15);
        turn(scene, util, SLOW);
        scene.overlay().showText(80)
            .text("Turned from below, it blows up a _bubble_ round itself")
            .colored(PonderPalette.INPUT).pointAt(side).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        ElementLink<ParrotElement> parrot = scene.special().createBirb(util.vector().of(3.5, 1, 0.9), ParrotPose.DancePose::new);
        scene.overlay().showText(80)
            .text("In there you are _safe_, and what you drop is _not lost_")
            .colored(PonderPalette.GREEN).pointAt(util.vector().of(3.5, 1.6, 0.9)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        turn(scene, util, 2 * SLOW);
        scene.overlay().showText(110)
            .text("At _16 RPM_ it reaches _3 blocks_ each way. Every 16 RPM more add _one block_")
            .pointAt(side).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        turn(scene, util, 0);
        scene.special().changeBirbPose(parrot, ParrotPose.FlappyPose::new);
        scene.overlay().showText(70)
            .text("When it stops, the bubble !shrinks!. It does so _slowly_, so you can get out")
            .colored(PonderPalette.RED).pointAt(side).placeNearTarget().attachKeyFrame();
        scene.idle(60);
        turn(scene, util, SLOW);
        scene.idle(20);
        scene.special().changeBirbPose(parrot, ParrotPose.DancePose::new);
        scene.idle(20);

        scene.world().hideIndependentSection(power, Direction.SOUTH);
        scene.idle(15);
        scene.overlay().showText(110)
            .text("On a *contraption* it needs no power. It keeps the _bubble it left with_, all the way down")
            .pointAt(side).placeNearTarget().attachKeyFrame();
        scene.idle(20);
        scene.world().moveSection(raft, util.vector().of(0, -SINKS, 0), 80);
        scene.special().moveParrot(parrot, util.vector().of(0, -SINKS, 0), 80);
        scene.idle(100);
        scene.markAsFinished();
    }

    private static void turn(CreateSceneBuilder scene, SceneBuildingUtil util, float speed) {
        scene.world().setKineticSpeed(util.select().fromTo(2, 1, 2, 2, 2, 2).add(util.select().position(2, 1, 4)), speed);
        scene.world().setKineticSpeed(util.select().position(2, 1, 3), -speed);
        scene.world().setKineticSpeed(util.select().position(3, 1, 5), -speed / 2);
    }
}
