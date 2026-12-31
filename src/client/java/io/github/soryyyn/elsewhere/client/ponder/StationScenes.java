package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.element.ElementLink;
import com.zurrtum.create.client.ponder.api.element.ParrotElement;
import com.zurrtum.create.client.ponder.api.element.ParrotPose;
import com.zurrtum.create.client.ponder.api.element.WorldSectionElement;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import io.github.soryyyn.elsewhere.client.pressure.station.PonderPassage;
import io.github.soryyyn.elsewhere.pressure.station.Step;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Ponder scene of the Unstable Station. As in {@link PressureScenes}, what the server would do is done by hand here. */
final class StationScenes {
    private static final int SPEED = 32;
    /** The blocks a train rolls into the station or out of it, and the ticks it takes for each. */
    private static final int ROLLS = 4, A_BLOCK = 5;
    private static final int STRONGEST = 15, LAMPS = 7;

    private StationScenes() {
    }

    /**
     * unstable_station: two plates, one of End stone from (12, 0, 0) to (18, 0, 4) with a track along z = 3 and an Unstable Station at (16, 1, 1), and one
     * from (0, 0, 6) to (10, 0, 10) with a track along z = 9 and an Unstable Station at (7, 1, 7). On that one a wagon from (4, 2, 8) to (8, 3, 10) with
     * its bogey at (6, 2, 9), lamps in the plate from (0, 0, 7) to (6, 0, 7) with redstone on them, a line at (8, 1, 7), a pump at (9, 1, 7) that faces
     * west and a tank at (10, 1, 7). A large cogwheel sunk next to the plate at (11, 0, 8) turns the pump through cogwheels at (11, 1, 7), (11, 2, 7) and
     * (9, 2, 7).
     */
    static void sending(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("unstable_station", "Sending trains through the void");
        scene.configureBasePlate(-1, -5, 20);
        scene.scaleSceneView(0.48f);
        scene.removeShadow();
        BlockPos sends = util.grid().at(7, 1, 7), gets = util.grid().at(16, 1, 1), bogey = util.grid().at(6, 2, 9);
        Selection lamps = util.select().fromTo(0, 0, 7, LAMPS - 1, 0, 7), wires = util.select().fromTo(0, 1, 7, LAMPS - 1, 1, 7);
        Vec3 sendsSide = util.vector().blockSurface(sends, Direction.WEST), getsSide = util.vector().blockSurface(gets, Direction.WEST);
        ItemStack matter = new ItemStack(ElsewhereItems.STABILIZED_MATTER), schedule = AllItems.SCHEDULE.getDefaultInstance();
        for (BlockPos lamp : lamps)
            scene.world().setBlock(lamp, lamp.getX() % 2 != 0 ? Blocks.CONCRETE.white().defaultBlockState() : Blocks.SNOW_BLOCK.defaultBlockState(), false);
        scene.world().toggleControls(bogey.offset(1, 1, 0));

        scene.world().showSection(util.select().fromTo(0, 0, 6, 10, 0, 10), Direction.UP);
        scene.idle(10);
        track(scene, util, 0, 10, 9);
        scene.world().showSection(util.select().position(sends), Direction.DOWN);
        Ride ride = rollIn(scene, util, bogey, sends);
        scene.overlay().showText(80)
            .text("An *Unstable Station* does everything a *Train Station* does")
            .pointAt(sendsSide).placeNearTarget().attachKeyFrame();
        scene.idle(60);
        ride.rollsOut(scene, sends);
        scene.idle(25);

        scene.world().showSection(util.select().fromTo(12, 0, 0, 18, 0, 4), Direction.UP);
        scene.idle(10);
        track(scene, util, 12, 18, 3);
        scene.world().showSection(util.select().position(gets), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(100)
            .text("It also sends trains to _another_ Unstable Station, even in _another dimension_")
            .pointAt(getsSide).placeNearTarget().attachKeyFrame();
        scene.idle(105);
        scene.overlay().showControls(util.vector().blockSurface(gets, Direction.NORTH), Pointing.RIGHT, 50).rightClick();
        scene.idle(7);
        scene.overlay().showOutline(PonderPalette.GREEN, gets, util.select().position(gets), 100);
        scene.overlay().showText(100)
            .text("New stations have the _same name_, so no train is _sent_. Right-click this one to give it _a name of its own_")
            .colored(PonderPalette.GREEN).pointAt(util.vector().of(16.5, 0, 0)).placeNearTarget().attachKeyFrame();
        scene.idle(105);

        feed(scene, util, sends);
        scene.idle(15);
        scene.overlay().showText(80)
            .text("Sending a train takes vacuum of strength _10_...")
            .colored(PonderPalette.INPUT).pointAt(util.vector().blockSurface(sends.east(), Direction.NORTH)).placeNearTarget().attachKeyFrame();
        PressureScenes.frost(scene, util, 10, 70, sends.east(), sends.east(2));
        scene.idle(90);
        load(scene, util, sends, matter);
        scene.overlay().showText(70)
            .text("...and one *Stabilized Matter* for each _wagon_")
            .colored(PonderPalette.INPUT).pointAt(sendsSide).placeNearTarget().attachKeyFrame();
        scene.idle(80);
        ride = rollIn(scene, util, bogey, sends);
        scene.idle(10);

        scene.overlay().showControls(util.vector().topOf(bogey.above()), Pointing.DOWN, 80).rightClick().withItem(schedule);
        scene.idle(7);
        scene.special().conductorBirb(ride.driver, true);
        scene.overlay().showText(110)
            .text("Give the driver a *Schedule* with _Teleport to Unstable Station_ and the _name_ of the other one")
            .colored(PonderPalette.GREEN).pointAt(util.vector().of(4, 3.5, 9.5)).placeNearTarget().attachKeyFrame();
        scene.idle(50);
        scene.overlay().showOutline(PonderPalette.GREEN, gets, util.select().position(gets), 60);
        scene.idle(70);

        ride.goes(scene, sends, gets);
        scene.overlay().showText(80)
            .text("The windows _light up_, and specks of Unstable Matter _cover the train_...")
            .pointAt(sendsSide).placeNearTarget().attachKeyFrame();
        scene.idle(PonderPassage.GOES);
        leaves(scene, sends);
        scene.idle(PonderPassage.COMES - PonderPassage.GOES);
        scene.world().animateTrainStation(gets, true);
        scene.overlay().showText(70)
            .text("...until it is gone, and _appears_ at the other station")
            .colored(PonderPalette.OUTPUT).pointAt(getsSide).placeNearTarget().attachKeyFrame();
        scene.idle(50);
        ride.rollsOut(scene, gets);
        scene.idle(30);

        AABB room = new AABB(util.grid().at(13, 1, 2)).expandTowards(4, 2, 2);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, room, room, 100);
        scene.overlay().showText(100)
            .text("The other station needs no vacuum and no matter, only enough _free track_ for the _whole train_")
            .colored(PonderPalette.GREEN).pointAt(util.vector().of(13, 1.5, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().restoreBlocks(lamps);
        scene.world().showSection(wires, Direction.DOWN);
        load(scene, util, sends, matter);
        ride = rollIn(scene, util, bogey, sends);
        scene.special().conductorBirb(ride.driver, true);
        scene.idle(20);
        ride.goes(scene, sends, gets);
        scene.effects().indicateRedstone(sends);
        scene.overlay().showText(100)
            .text("The *redstone signal* _rises_ until the train goes")
            .colored(PonderPalette.RED).pointAt(util.vector().of(3, 0, 6)).placeNearTarget().attachKeyFrame();
        countDown(scene, util);
        leaves(scene, sends);
        signal(scene, util, 0);
        scene.idle(PonderPassage.COMES - PonderPassage.GOES);
        scene.world().animateTrainStation(gets, true);
        scene.idle(20);
        ride.rollsOut(scene, gets);
        scene.idle(20);
        scene.markAsFinished();
    }

    private static void track(CreateSceneBuilder scene, SceneBuildingUtil util, int from, int to, int z) {
        for (int x = from; x <= to; x++) {
            scene.world().showSection(util.select().position(x, 1, z), Direction.DOWN);
            scene.idle(1);
        }
    }

    /** The tank, the pump and the line east of the station, and the cogwheels that turn the pump. */
    private static void feed(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos station) {
        BlockPos line = station.east(), pump = line.east(), tank = pump.east(), end = tank.east();
        PressureScenes.needle(scene, tank, 10);
        scene.world().showSection(util.select().fromTo(line, tank), Direction.DOWN);
        scene.idle(5);
        Selection large = util.select().position(end.offset(0, -1, 1)), shaft = util.select().fromTo(pump.above(), end.above());
        scene.world().showSection(large, Direction.UP);
        scene.world().showSection(util.select().position(end), Direction.DOWN);
        scene.idle(3);
        scene.world().showSection(shaft, Direction.DOWN);
        scene.world().setKineticSpeed(large, SPEED / 2f);
        scene.world().setKineticSpeed(util.select().position(end), -SPEED);
        scene.world().setKineticSpeed(shaft, SPEED);
        scene.world().setKineticSpeed(util.select().position(pump), -SPEED);
    }

    private static void load(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos station, ItemStack matter) {
        scene.overlay().showControls(util.vector().topOf(station), Pointing.DOWN, 40).rightClick().withItem(matter);
        scene.idle(7);
        has(scene, station, matter);
    }

    private static void has(CreateSceneBuilder scene, BlockPos station, ItemStack matter) {
        PressureScenes.tell(scene, station, nbt -> PressureScenes.put(scene, nbt, "Matter", matter));
    }

    /** The train has gone, and its matter with it. */
    private static void leaves(CreateSceneBuilder scene, BlockPos station) {
        has(scene, station, ItemStack.EMPTY);
        scene.world().animateTrainStation(station, false);
    }

    /** A wagon with a driver comes from the west and stops at the station. */
    private static Ride rollIn(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos bogey, BlockPos station) {
        Selection wagon = util.select().fromTo(bogey.offset(-2, 0, -1), bogey.offset(2, 1, 1));
        ElementLink<WorldSectionElement> section = scene.world().showIndependentSection(wagon, Direction.DOWN);
        scene.world().moveSection(section, util.vector().of(-ROLLS, 0, 0), 0);
        ElementLink<ParrotElement> driver = scene.special().createBirb(util.vector().centerOf(bogey.offset(-ROLLS, 1, 0)), ParrotPose.FacePointOfInterestPose::new);
        scene.special().movePointOfInterest(util.grid().at(60, 3, 6));
        Ride ride = new Ride(wagon, section, driver, bogey);
        scene.idle(15);
        ride.rolls(scene);
        scene.idle(ROLLS * A_BLOCK);
        scene.world().animateTrainStation(station, true);
        return ride;
    }

    /** The signal goes up as at a real station, and the lamps with it. Takes as long as the train takes to go. */
    private static void countDown(CreateSceneBuilder scene, SceneBuildingUtil util) {
        int shown = 0;
        for (int tick = 0; tick < PonderPassage.GOES; tick++) {
            int strength = 1 + (STRONGEST - 1) * tick / Step.LEAVES.ticks;
            if (strength != shown)
                signal(scene, util, strength);
            shown = strength;
            scene.idle(1);
        }
    }

    /** The redstone west of the station with that signal at the station. */
    private static void signal(CreateSceneBuilder scene, SceneBuildingUtil util, int strength) {
        for (int away = 0; away < LAMPS; away++) {
            BlockPos wire = util.grid().at(LAMPS - 1 - away, 1, 7);
            int power = Math.max(0, strength - away);
            scene.world().modifyBlock(wire, state -> state.setValue(BlockStateProperties.POWER, power), false);
            scene.world().modifyBlock(wire.below(), state -> state.setValue(BlockStateProperties.LIT, power > 0), false);
        }
    }

    private record Ride(Selection wagon, ElementLink<WorldSectionElement> section, ElementLink<ParrotElement> driver, BlockPos bogey) {
        void rolls(CreateSceneBuilder scene) {
            Vec3 way = new Vec3(ROLLS, 0, 0);
            scene.world().moveSection(section, way, ROLLS * A_BLOCK);
            scene.special().moveParrot(driver, way, ROLLS * A_BLOCK);
            scene.world().animateBogey(bogey, -ROLLS, ROLLS * A_BLOCK);
        }

        void goes(CreateSceneBuilder scene, BlockPos from, BlockPos to) {
            scene.addInstruction(new PonderPassage(wagon, section, driver, from, to));
        }

        void rollsOut(CreateSceneBuilder scene, BlockPos station) {
            scene.world().animateTrainStation(station, false);
            rolls(scene);
            scene.idle(5);
            scene.world().hideIndependentSection(section, null);
            scene.special().hideElement(driver, null);
        }
    }
}
