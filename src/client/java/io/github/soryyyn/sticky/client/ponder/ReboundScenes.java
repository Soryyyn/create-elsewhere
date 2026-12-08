package io.github.soryyyn.sticky.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

/** Ponder scene of the Slime Rebounder. */
final class ReboundScenes {
    private ReboundScenes() {
    }

    /**
     * slime_rebounder: a depot at (0, 1, 3); a rebounder at (3, 1, 3) facing west, aimed at the depot; a Weighted
     * Ejector at (6, 1, 3) facing west, aimed at the rebounder, with a creative motor at (6, 1, 4) facing north.
     */
    static void rebounding(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("slime_rebounder", "Bouncing items with a Slime Rebounder");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos depot = util.grid().at(0, 1, 3);
        BlockPos rebounder = util.grid().at(3, 1, 3);
        BlockPos ejector = util.grid().at(6, 1, 3);
        Selection ejectorAndMotor = util.select().fromTo(6, 1, 3, 6, 1, 4);

        scene.world().showSection(util.select().position(depot), Direction.DOWN);
        scene.idle(15);
        ItemStack item = new ItemStack(StickyItems.SLIME_REBOUNDER);
        scene.overlay().showControls(util.vector().topOf(depot), Pointing.DOWN, 50).rightClick().whileSneaking()
            .withItem(item);
        scene.idle(7);
        Object outline = new Object();
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, outline, new AABB(depot), 120);
        scene.overlay().showText(80)
            .text("Sneak-click a block to aim the rebounder, like an ejector")
            .colored(PonderPalette.OUTPUT)
            .pointAt(util.vector().blockSurface(depot, Direction.WEST))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);

        scene.overlay().showControls(util.vector().topOf(rebounder), Pointing.DOWN, 40).rightClick().withItem(item);
        scene.idle(7);
        scene.world().showSection(util.select().position(rebounder), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
            .text("It throws things on to that target. No rotation needed")
            .pointAt(util.vector().topOf(rebounder))
            .placeNearTarget();
        scene.idle(90);

        scene.world().setKineticSpeed(ejectorAndMotor, 0);
        scene.world().showSection(ejectorAndMotor, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
            .text("Aim an ejector at it")
            .pointAt(util.vector().blockSurface(ejector, Direction.WEST))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);
        scene.world().setKineticSpeed(ejectorAndMotor, 32);
        scene.idle(30);

        ItemStack iron = new ItemStack(Items.IRON_INGOT, 8);
        scene.world().createItemOnBeltLike(ejector, Direction.EAST, iron);
        scene.idle(10);
        scene.overlay().showText(90)
            .text("Items bounce on, up to 32 blocks. Rebounders can chain")
            .pointAt(util.vector().topOf(rebounder))
            .placeNearTarget();
        scene.idle(45);
        // the item's landing at the end of a throw isn't played out in Ponder: put it on the depot
        scene.world().createItemOnBeltLike(depot, Direction.EAST, iron);
        scene.idle(55);

        scene.overlay().showText(90)
            .text("Thrown players and mobs bounce too. Anything else lands softly")
            .pointAt(util.vector().topOf(rebounder))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(80)
            .text("Only thrown things bounce: belts and funnels can't feed it")
            .colored(PonderPalette.RED)
            .pointAt(util.vector().blockSurface(rebounder, Direction.NORTH))
            .placeNearTarget();
        scene.idle(90);
        scene.markAsFinished();
    }
}
