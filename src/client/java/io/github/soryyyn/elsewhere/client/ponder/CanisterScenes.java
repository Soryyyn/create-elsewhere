package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity.Phase;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterPumpBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.canister.CanisterRackBlock;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterBlock;
import io.github.soryyyn.elsewhere.depths.pressure.canister.VacuumCanisterItem;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The Ponder scene that the Vacuum Canister, the Canister Pump and the Canister Rack share. As in {@link PressureScenes}, what the server
 * would do is done by hand here.
 */
final class CanisterScenes {
    private static final int SPEED = 64, ARM = 48;
    /** What a canister carries. */
    private static final int FULL = VacuumCanisterItem.SIZE * PressureHolder.PER_SIZE;
    /** Ticks an arm takes to a block, and to look for the next one. */
    private static final int REACHES = 24, LOOKS = 20;

    private CanisterScenes() {
    }

    /**
     * vacuum_canister: a Canister Pump at (2, 1, 2) that faces north, at its back a line at (2, 1, 3), a pump at (2, 1, 4) that faces north and
     * a tank at (2, 1, 5). Canister Racks at (6, 1, 2), (7, 1, 2) and on top of those, with an engine at (7, 3, 2) that faces up and a
     * cogwheel on it at (7, 4, 2). Between them a Mechanical Arm at (4, 1, 2) that takes from the rack at (6, 1, 2) and gives to the
     * Canister Pump. As in Create's scenes the power comes out of the ground behind the plate: a large cogwheel sunk in at (2, 0, 7) turns the
     * pump through (3, 1, 7) to (3, 1, 4), and one that lies at (5, 1, 7) the arm through (4, 1, 6) to (4, 1, 3).
     */
    static void carrying(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("vacuum_canister", "Carrying vacuum in canisters");
        scene.configureBasePlate(0, -1, 9);
        scene.scaleSceneView(0.72f);
        scene.removeShadow();
        BlockPos pump = util.grid().at(2, 1, 2), line = pump.south(), feeds = line.south(), tank = feeds.south(), arm = util.grid().at(4, 1, 2),
            rack = util.grid().at(6, 1, 2), engine = util.grid().at(7, 3, 2);
        List<BlockPos> others = List.of(rack.east(), rack.above(), rack.offset(1, 1, 0));
        Vec3 pumpSide = util.vector().blockSurface(pump, Direction.WEST), rackSide = util.vector().blockSurface(rack, Direction.WEST);

        scene.world().showSection(util.select().fromTo(0, 0, 0, 8, 0, 6), Direction.UP);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(pump, pump.above()), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(90)
            .text("A *Canister Pump* fills *Vacuum Canisters*, so you can take _vacuum_ with you")
            .pointAt(pumpSide).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        PressureScenes.needle(scene, tank, 10);
        scene.world().showSection(util.select().fromTo(line, tank), Direction.DOWN);
        scene.idle(5);
        Selection cog = util.select().position(3, 1, 4), shafts = util.select().fromTo(3, 1, 4, 3, 1, 7), large = util.select().position(2, 0, 7);
        scene.world().showSection(large, Direction.UP);
        scene.world().showSection(shafts, Direction.DOWN);
        scene.idle(10);
        scene.world().setKineticSpeed(shafts, SPEED);
        scene.world().setKineticSpeed(util.select().position(feeds), -SPEED);
        scene.world().setKineticSpeed(large, -SPEED / 2f);
        scene.overlay().showText(90)
            .text("It needs a *Vacuum Pump* in the line at its _back_, or in one on _top_")
            .colored(PonderPalette.INPUT).pointAt(util.vector().topOf(feeds)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showControls(util.vector().blockSurface(pump, Direction.NORTH), Pointing.RIGHT, 40).rightClick().withItem(canister(0));
        scene.idle(7);
        stands(scene, pump, 0, false);
        scene.idle(10);
        scene.overlay().showText(110)
            .text("Put a canister in, and the hood comes down on it. The _leather shrinks_ as it fills")
            .pointAt(util.vector().blockSurface(pump.above(), Direction.WEST)).placeNearTarget().attachKeyFrame();
        fill(scene, util, pump, line, feeds);
        scene.idle(20);
        scene.overlay().showText(90)
            .text("Once it is _full_, it lets go. A canister carries as much as _4 lungs_")
            .colored(PonderPalette.OUTPUT).pointAt(pumpSide).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.overlay().showControls(util.vector().blockSurface(pump, Direction.NORTH), Pointing.RIGHT, 30).rightClick();
        scene.idle(7);
        PressureScenes.tell(scene, pump, nbt -> nbt.remove("Canister"));
        scene.idle(30);
        scene.overlay().showControls(util.vector().topOf(tank), Pointing.DOWN, 50).rightClick().withItem(canister(FULL));
        scene.idle(7);
        scene.overlay().showText(90)
            .text("Right-click a *Vacuum Tank* or a machine with it to _empty_ it there by hand")
            .pointAt(util.vector().blockSurface(tank, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().showSection(util.select().position(rack), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showControls(util.vector().blockSurface(rack, Direction.NORTH), Pointing.RIGHT, 40).rightClick().withItem(canister(FULL));
        scene.idle(7);
        racked(scene, rack, VacuumCanisterBlock.FULL);
        scene.overlay().showText(90)
            .text("A *Canister Rack* holds a canister and _empties_ it into your machines, bit by bit")
            .pointAt(rackSide).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        for (BlockPos other : others) {
            racked(scene, other, VacuumCanisterBlock.FULL);
            scene.world().showSection(util.select().position(other), Direction.DOWN);
            scene.idle(5);
        }
        scene.idle(10);
        scene.overlay().showOutlineWithText(util.select().fromTo(rack, rack.offset(1, 1, 0)), 100)
            .text("Racks that touch _work together_. One *Vacuum Line*, on top or below, is enough for all")
            .colored(PonderPalette.GREEN).pointAt(util.vector().blockSurface(rack.above(), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        Selection turned = util.select().fromTo(engine, engine.above());
        scene.world().showSection(turned, Direction.DOWN);
        scene.idle(10);
        scene.world().setKineticSpeed(turned, SPEED);
        scene.overlay().showText(100)
            .text("The canisters run empty _one after another_")
            .pointAt(rackSide).placeNearTarget().attachKeyFrame();
        for (int left = VacuumCanisterBlock.FULL - 1; left >= 0; left--) {
            scene.idle(12);
            racked(scene, rack, left);
        }
        scene.idle(30);

        Selection arms = util.select().fromTo(4, 1, 2, 4, 1, 6), driven = util.select().position(5, 1, 7);
        scene.world().showSection(driven, Direction.DOWN);
        scene.world().showSection(arms, Direction.DOWN);
        scene.idle(10);
        for (int z = 2; z <= 6; z++)
            scene.world().setKineticSpeed(util.select().position(4, 1, z), z % 2 == 0 ? -ARM : ARM);
        scene.world().setKineticSpeed(driven, ARM / 2f);
        scene.idle(10);
        scene.overlay().showText(130)
            .text("*Mechanical Arms* take _empty_ canisters from a rack and _full_ ones from the pump, never the other way round")
            .colored(PonderPalette.OUTPUT).independent(20).attachKeyFrame();
        scene.world().instructArm(arm, Phase.MOVE_TO_INPUT, ItemStack.EMPTY, 0);
        scene.idle(REACHES);
        racked(scene, rack, -1);
        racked(scene, others.get(1), VacuumCanisterBlock.FULL - 1);
        scene.world().instructArm(arm, Phase.SEARCH_OUTPUTS, canister(0), -1);
        scene.idle(LOOKS);
        scene.world().instructArm(arm, Phase.MOVE_TO_OUTPUT, canister(0), 0);
        scene.idle(REACHES);
        stands(scene, pump, 0, false);
        scene.world().instructArm(arm, Phase.SEARCH_INPUTS, ItemStack.EMPTY, -1);
        scene.idle(10);
        fill(scene, util, pump, line, feeds);
        scene.idle(40);
        scene.markAsFinished();
    }

    /** The hood goes down, the canister there fills up, and the hood lets go. */
    private static void fill(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pump, BlockPos... cold) {
        stands(scene, pump, 0, true);
        scene.idle(CanisterPumpBlockEntity.FALLS);
        PressureScenes.frost(scene, util, true, FULL * 3, cold);
        for (int holds = 1; holds <= FULL; holds++) {
            scene.idle(3);
            stands(scene, pump, holds, true);
        }
        PressureScenes.frost(scene, util, false, 0, cold);
        scene.idle(5);
        stands(scene, pump, FULL, false);
    }

    /** The canister in the Canister Pump, and whether the hood is down on it. */
    private static void stands(CreateSceneBuilder scene, BlockPos pump, int holds, boolean grips) {
        PressureScenes.tell(scene, pump, nbt -> {
            PressureScenes.put(scene, nbt, "Canister", canister(holds));
            nbt.putBoolean("Fed", true);
            nbt.putBoolean("Grips", grips);
        });
    }

    /** What the gauge of the canister in a rack shows, or none in it. */
    private static void racked(CreateSceneBuilder scene, BlockPos rack, int fill) {
        scene.world().modifyBlock(rack, state -> state.setValue(CanisterRackBlock.CANISTER, fill >= 0).setValue(CanisterRackBlock.FILL, Math.max(0, fill)), false);
    }

    /** One that holds so much from the bottom of the void. */
    private static ItemStack canister(int holds) {
        ItemStack canister = new ItemStack(PressureBlocks.VACUUM_CANISTER);
        if (holds == 0)
            return canister;
        Held held = new Held();
        held.add(Held.BOTTOM, holds);
        DataComponentMap.Builder components = DataComponentMap.builder();
        held.write(components);
        canister.applyComponents(components.build());
        return canister;
    }
}
