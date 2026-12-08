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
            .text("Sneak and use a Slime Rebounder on a block to aim it there, like a Weighted Ejector")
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
            .text("Placed, it throws on what lands on it, toward that target. It needs no rotation")
            .pointAt(util.vector().topOf(rebounder))
            .placeNearTarget();
        scene.idle(90);

        scene.world().setKineticSpeed(ejectorAndMotor, 0);
        scene.world().showSection(ejectorAndMotor, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
            .text("A Weighted Ejector aimed at the rebounder throws items to it")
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
            .text("They bounce off it and fly on, as far as an ejector throws (32 blocks). Rebounders can bounce to each other")
            .pointAt(util.vector().topOf(rebounder))
            .placeNearTarget();
        scene.idle(45);
        // the item's landing at the end of a throw isn't played out in Ponder: put it on the depot
        scene.world().createItemOnBeltLike(depot, Direction.EAST, iron);
        scene.idle(55);

        scene.overlay().showText(90)
            .text("Players and mobs an ejector throws at it bounce on too. Anything else just lands softly on it")
            .pointAt(util.vector().topOf(rebounder))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(80)
            .text("Belts, funnels and chutes can't feed it: it only throws on what is thrown at it")
            .colored(PonderPalette.RED)
            .pointAt(util.vector().blockSurface(rebounder, Direction.NORTH))
            .placeNearTarget();
        scene.idle(90);
        scene.markAsFinished();
    }
}
