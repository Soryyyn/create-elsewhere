package io.github.soryyyn.sticky.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import io.github.soryyyn.sticky.duster.PollenDusterBlockEntity;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Ponder scene of the Pollen Duster. */
final class DusterScenes {
    /** Crops the duster grows, in turn (the scene's field is 5x5 at y 1). */
    private static final int[][] CROPS = {{1, 3}, {3, 1}, {0, 0}, {4, 2}, {2, 4}, {1, 1}, {3, 3}, {0, 4}, {4, 0},
        {2, 0}, {0, 2}, {4, 4}};

    private DusterScenes() {
    }

    /**
     * pollen_duster: farmland with young crops (5x5, y 0..1); the duster at (2, 3, 2) facing down, a shaft above it and
     * a creative motor on top.
     */
    static void dusting(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("pollen_duster", "Growing crops with a Pollen Duster");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(10);
        BlockPos duster = util.grid().at(2, 3, 2);
        Selection machine = util.select().fromTo(2, 3, 2, 2, 5, 2);
        // the schematic was saved turning: still until the scene starts it
        scene.world().setKineticSpeed(machine, 0);
        scene.world().showSection(machine, Direction.DOWN);
        scene.idle(20);

        scene.overlay().showText(80)
            .text("Hang a Pollen Duster above a field, facing down: look down as you place it")
            .pointAt(util.vector().blockSurface(duster, Direction.WEST))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);
        scene.overlay().showControls(util.vector().blockSurface(duster, Direction.NORTH), Pointing.DOWN, 40).rightClick()
            .withItem(new ItemStack(StickyItems.POLLEN));
        scene.idle(10);
        scene.world().modifyBlockEntity(duster, PollenDusterBlockEntity.class,
            be -> be.pollen.setItem(0, new ItemStack(StickyItems.POLLEN, 16)));
        scene.overlay().showText(80)
            .text("Put pollen in by hand, with a funnel or with a hopper. One pollen lasts 4 times")
            .pointAt(util.vector().blockSurface(duster, Direction.NORTH))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);

        scene.world().setKineticSpeed(machine, 32);
        scene.world().modifyBlockEntity(duster, PollenDusterBlockEntity.class, be -> be.showDusting(true));
        scene.overlay().showText(90)
            .text("Driven by a shaft at its back, it blows pollen over the 5x5x5 blocks in front of it")
            .pointAt(util.vector().topOf(2, 1, 2))
            .placeNearTarget()
            .attachKeyFrame();
        grow(scene, util, 0, 4, 22);
        scene.idle(10);
        scene.overlay().showText(90)
            .text("Each time, it grows one crop there that can still grow, like bone meal")
            .pointAt(util.vector().topOf(1, 1, 3))
            .placeNearTarget();
        grow(scene, util, 4, 8, 22);
        scene.idle(10);

        scene.world().setKineticSpeed(machine, 128);
        scene.overlay().showText(90)
            .text("Faster shafts dust more often: every 6 s at 16 RPM, down to every 0.5 s from 192 RPM")
            .pointAt(util.vector().blockSurface(util.grid().at(2, 4, 2), Direction.WEST))
            .placeNearTarget()
            .attachKeyFrame();
        grow(scene, util, 8, CROPS.length, 8);
        scene.idle(60);
        scene.markAsFinished();
    }

    /** Grows crops {@code from} to {@code to} of {@link #CROPS}, one every {@code every} ticks, with a sparkle. */
    private static void grow(CreateSceneBuilder scene, SceneBuildingUtil util, int from, int to, int every) {
        for (int i = from; i < to; i++) {
            BlockPos crop = util.grid().at(CROPS[i][0], 1, CROPS[i][1]);
            scene.world().modifyBlock(crop, state -> state.hasProperty(BlockStateProperties.AGE_7)
                ? state.setValue(BlockStateProperties.AGE_7, Math.min(7, state.getValue(BlockStateProperties.AGE_7) + 3))
                : state, false);
            Vec3 at = util.vector().of(crop.getX() + 0.5, crop.getY() + 0.4, crop.getZ() + 0.5);
            scene.effects().emitParticles(at, scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.WAX_ON,
                Vec3.ZERO), 2, 3);
            scene.idle(every);
        }
    }
}
