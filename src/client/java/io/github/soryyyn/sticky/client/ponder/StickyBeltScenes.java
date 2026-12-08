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

/** Ponder scene of the Sticky Belt. */
final class StickyBeltScenes {
    private StickyBeltScenes() {
    }

    /**
     * sticky_belt: a Sticky Belt standing straight up at (1, 1..4, 2) between two shafts along z, a creative motor at
     * (1, 1, 3) facing north, a ledge of polished andesite at (2..4, 1..3, 1..3) and a plain belt on it from (2, 4, 2)
     * to (3, 4, 2). Items ride the sticky one's west face and go over its top to the east, onto the plain belt.
     */
    static void climbing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("sticky_belt", "Lifting items with a Sticky Belt");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos bottom = util.grid().at(1, 1, 2);
        BlockPos top = util.grid().at(1, 4, 2);
        Selection belt = util.select().fromTo(1, 1, 2, 1, 4, 2).add(util.select().position(1, 1, 3));
        Selection ledge = util.select().fromTo(2, 1, 1, 4, 3, 3);
        Selection topBelt = util.select().fromTo(2, 4, 2, 3, 4, 2);

        scene.world().setKineticSpeed(belt, 0);
        scene.world().setKineticSpeed(topBelt, 0);
        scene.world().showSection(ledge, Direction.DOWN);
        scene.idle(10);
        ItemStack stickyBelt = new ItemStack(StickyItems.STICKY_BELT);
        scene.overlay().showControls(util.vector().blockSurface(bottom, Direction.WEST), Pointing.LEFT, 30).rightClick()
            .withItem(stickyBelt);
        scene.idle(35);
        scene.overlay().showControls(util.vector().blockSurface(top, Direction.WEST), Pointing.LEFT, 30).rightClick()
            .withItem(stickyBelt);
        scene.idle(10);
        scene.world().showSection(belt, Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(60)
            .text("Connect two shafts with a Sticky Belt, like a belt")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 3, 2), Direction.WEST))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(70);

        scene.world().showSection(topBelt, Direction.DOWN);
        scene.idle(15);
        scene.world().setKineticSpeed(belt, -32);
        scene.world().setKineticSpeed(topBelt, -32);
        scene.idle(10);
        scene.overlay().showText(60)
            .text("Items stick to it, so it carries them straight up")
            .colored(PonderPalette.GREEN)
            .pointAt(util.vector().blockSurface(util.grid().at(1, 2, 2), Direction.WEST))
            .placeNearTarget()
            .attachKeyFrame();
        for (int i = 0; i < 2; i++) {
            scene.world().createItemOnBelt(bottom, Direction.WEST, new ItemStack(Items.COPPER_INGOT));
            scene.idle(30);
        }
        scene.overlay().showText(70)
            .text("At the top, they go over the edge onto the block beside it")
            .pointAt(util.vector().topOf(util.grid().at(2, 4, 2)))
            .placeNearTarget()
            .attachKeyFrame();
        for (int i = 0; i < 3; i++) {
            scene.world().createItemOnBelt(bottom, Direction.WEST, new ItemStack(Items.COPPER_INGOT));
            scene.idle(30);
        }
        scene.idle(60);
        scene.markAsFinished();
    }
}
