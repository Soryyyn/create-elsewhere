package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.content.processing.basin.BasinBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.zurrtum.create.infrastructure.fluids.FluidStack;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.machine.DecompressorBlockEntity;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.unstablematter.UnstableMatterTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The Ponder scene of the Decompressor. As in {@link PressureScenes}, what the server would do is done by hand here. */
final class DecompressorScenes {
    private static final int SPEED = 64, PEARLS = 10;
    /** Ticks a pearl takes, and those of them that the hood is down and pulls. */
    private static final int STROKE = 100, PULLS = STROKE - DecompressorBlockEntity.FALLS - DecompressorBlockEntity.RISES;
    /** What a pearl becomes, in mB. */
    private static final int YIELD = 100;

    private DecompressorScenes() {
    }

    /**
     * decompressor: a Basin at (1, 1, 2) and a Decompressor two blocks above it at (1, 3, 2). A line at (2, 3, 2) joins it to a
     * pump at (3, 3, 2) that faces west and draws from a tank three blocks high from (4, 1, 2) up. As in Create's scenes the
     * pump's power comes out of the ground behind the plate: a large cogwheel sunk in at (3, 0, 5) turns the cogwheels at
     * (3, 1, 4), (3, 1, 3), (3, 2, 3) and (3, 3, 3).
     */
    static void pulling(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("decompressor", "Pulling pearls apart");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.9f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos basin = util.grid().at(1, 1, 2), decompressor = basin.above(2), line = util.grid().at(2, 3, 2), pump = util.grid().at(3, 3, 2);
        Selection tank = util.select().fromTo(4, 1, 2, 4, 3, 2);
        Vec3 side = util.vector().blockSurface(decompressor, Direction.WEST), basinSide = util.vector().blockSurface(basin, Direction.WEST);

        scene.world().showSection(util.select().position(basin), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(decompressor), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(90)
            .text("A *Decompressor* pulls *ender pearls* apart, into Unstable Matter")
            .pointAt(side).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.overlay().showOutlineWithText(util.select().position(basin.above()), 70)
            .text("It hangs over a *Basin*, with _one block of room_ for its hood")
            .colored(PonderPalette.GREEN).pointAt(util.vector().blockSurface(basin.above(), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(80);

        for (int y = 1; y <= 3; y++)
            PressureScenes.needle(scene, util.grid().at(4, y, 2), 10);
        scene.world().showSection(tank, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(line, pump), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(3, 0, 5), Direction.UP);
        scene.world().showSection(util.select().fromTo(3, 1, 3, 3, 3, 4), Direction.DOWN);
        scene.idle(15);
        turn(scene, util, SPEED);
        PressureScenes.frost(scene, util, true, 100, line, pump);
        scene.overlay().showText(110)
            .text("It needs no rotation, but a full _10 VU_: pumped in, from the _bottom of the void_")
            .colored(PonderPalette.INPUT).pointAt(util.vector().topOf(pump)).placeNearTarget().attachKeyFrame();
        for (int vu = 1; vu <= 9; vu++) {
            scene.idle(12);
            fill(scene, decompressor, vu);
        }
        scene.idle(12);
        fill(scene, decompressor, 10);
        scene.world().modifyBlockEntityNBT(util.select().position(decompressor), DecompressorBlockEntity.class, nbt -> nbt.putBoolean("Pulls", true));
        PressureScenes.frost(scene, util, false, 0, line, pump);
        scene.idle(10);
        scene.overlay().showText(80)
            .text("Its hood _frosts over_ as it fills. Iced over, it is ready")
            .pointAt(util.vector().blockSurface(decompressor.below(), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        ItemStack pearls = new ItemStack(Items.ENDER_PEARL, PEARLS);
        scene.overlay().showControls(util.vector().topOf(basin), Pointing.RIGHT, 40).withItem(pearls);
        scene.idle(7);
        hold(scene, basin, PEARLS, 0);
        scene.overlay().showText(60)
            .text("Drop pearls into the Basin...")
            .colored(PonderPalette.INPUT).pointAt(basinSide).placeNearTarget().attachKeyFrame();
        scene.idle(65);
        PressureScenes.frost(scene, util, true, 3 * STROKE, line, pump);
        scene.overlay().showText(80)
            .text("...and the hood _slams down_. Each pearl becomes _100 mB_ of Unstable Matter")
            .pointAt(basinSide).placeNearTarget();
        stroke(scene, util, decompressor, basin, 1);
        scene.overlay().showText(90)
            .text("It takes _5 seconds_ and uses up a _tenth of a lung_ each time, so keep the pump turning")
            .pointAt(util.vector().topOf(pump)).placeNearTarget().attachKeyFrame();
        stroke(scene, util, decompressor, basin, 2);
        // the rest at once, unseen under the hood: a Basin with less in it looks empty from here
        stroke(scene, util, decompressor, basin, PEARLS);
        PressureScenes.frost(scene, util, false, 0, line, pump);
        turn(scene, util, 0);

        scene.overlay().showControls(util.vector().topOf(basin), Pointing.RIGHT, 50).rightClick().withItem(new ItemStack(Items.BUCKET));
        scene.overlay().showText(90)
            .text("Take it out with *pipes* or a *bucket*. The *Cloning Chamber* grows its copies from it")
            .colored(PonderPalette.OUTPUT).pointAt(basinSide).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }

    private static void turn(CreateSceneBuilder scene, SceneBuildingUtil util, float speed) {
        scene.world().setKineticSpeed(util.select().position(3, 3, 2).add(util.select().position(3, 2, 3)).add(util.select().position(3, 1, 4)), speed);
        scene.world().setKineticSpeed(util.select().position(3, 3, 3).add(util.select().position(3, 1, 3)), -speed);
        scene.world().setKineticSpeed(util.select().position(3, 0, 5), -speed / 2);
    }

    private static void fill(CreateSceneBuilder scene, BlockPos decompressor, int vu) {
        scene.world().modifyBlockEntity(decompressor, DecompressorBlockEntity.class, be -> {
            be.held().clear();
            be.held().add(Held.BOTTOM, vu * DecompressorBlockEntity.SIZE);
        });
    }

    /** The hood comes down on the Basin, pulls, and goes up again. Then {@code done} pearls have come apart. */
    private static void stroke(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos decompressor, BlockPos basin, int done) {
        move(scene, util, decompressor, true, DecompressorBlockEntity.FALLS);
        scene.idle(DecompressorBlockEntity.FALLS + PULLS);
        hold(scene, basin, PEARLS - done, done * YIELD);
        move(scene, util, decompressor, false, DecompressorBlockEntity.RISES);
        scene.idle(DecompressorBlockEntity.RISES);
    }

    private static void move(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos decompressor, boolean down, int ticks) {
        scene.world().modifyBlockEntityNBT(util.select().position(decompressor), DecompressorBlockEntity.class, nbt -> {
            nbt.putBoolean("Lowered", down);
            nbt.putInt("Moving", ticks);
            nbt.putInt("Progress", 0);
            nbt.putInt("Pulling", PULLS);
        });
    }

    private static void hold(CreateSceneBuilder scene, BlockPos basin, int pearls, int mb) {
        scene.world().modifyBlockEntity(basin, BasinBlockEntity.class, be -> {
            be.itemCapability.setItem(0, pearls == 0 ? ItemStack.EMPTY : new ItemStack(Items.ENDER_PEARL, pearls));
            if (mb == 0)
                return;
            TankSegment out = be.getTanks().getSecond().getPrimaryHandler();
            out.setFluid(new FluidStack(ElsewhereFluids.UNSTABLE_MATTER, mb * UnstableMatterTank.MB));
            out.markDirty();
        });
    }
}
