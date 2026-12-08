package io.github.soryyyn.sticky.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import io.github.soryyyn.sticky.belt.scraper.ScraperBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Ponder scenes of belts coated with honey or slime. */
final class StickyBeltScenes {
    private StickyBeltScenes() {
    }

    /**
     * sticky_belt: a belt standing straight up at (1, 1..4, 2) between two shafts along z, a creative motor at
     * (1, 1, 3) facing north, a ledge of polished andesite at (2..4, 1..3, 1..3) and a plain belt on it from (2, 4, 2)
     * to (3, 4, 2). Coated with honey, items ride its west face and go over its top to the east, onto the plain belt.
     */
    static void climbing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("sticky_belt", "Coating belts with honey or slime");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos bottom = util.grid().at(1, 1, 2);
        Selection belt = util.select().fromTo(1, 1, 2, 1, 4, 2).add(util.select().position(1, 1, 3));
        Selection ledge = util.select().fromTo(2, 1, 1, 4, 3, 3);
        Selection topBelt = util.select().fromTo(2, 4, 2, 3, 4, 2);

        scene.world().setKineticSpeed(belt, 0);
        scene.world().setKineticSpeed(topBelt, 0);
        scene.world().showSection(ledge, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(belt, Direction.DOWN);
        scene.idle(20);
        scene.overlay().showControls(util.vector().blockSurface(util.grid().at(1, 2, 2), Direction.WEST), Pointing.LEFT, 30)
            .rightClick().withItem(new ItemStack(Items.HONEY_BOTTLE));
        scene.idle(10);
        coat(scene, util.select().fromTo(1, 1, 2, 1, 4, 2), "honey");
        scene.overlay().showText(70)
            .text("Use a honey bottle or a slimeball on a belt to coat it. Water washes it off")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 3, 2), Direction.WEST))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(80);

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

    /**
     * sticky_belt_scraper: a honey-coated belt from (0, 3, 2) to (4, 3, 2) between shafts along z, a creative motor at
     * (0, 3, 3) facing north on a pillar of polished andesite, a Belt Scraper at (2, 2, 2) pointing up at it and a
     * chest under the scraper at (2, 1, 2).
     */
    static void scraping(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("sticky_belt_scraper", "Scraping items off a coated belt");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.9f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos start = util.grid().at(0, 3, 2);
        BlockPos scraperPos = util.grid().at(2, 2, 2);
        Selection belt = util.select().fromTo(0, 3, 2, 4, 3, 2).add(util.select().fromTo(0, 1, 3, 0, 3, 3));
        Selection scraper = util.select().position(scraperPos).add(util.select().position(2, 1, 2));

        scene.world().showSection(belt, Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(70)
            .text("At the end, items stick underneath and ride back")
            .pointAt(util.vector().blockSurface(util.grid().at(3, 3, 2), Direction.DOWN))
            .placeNearTarget()
            .attachKeyFrame();
        for (int i = 0; i < 2; i++) {
            scene.world().createItemOnBelt(start, Direction.DOWN, new ItemStack(Items.COPPER_INGOT));
            scene.idle(25);
        }
        scene.idle(90);

        scene.world().showSection(scraper, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70)
            .text("A Belt Scraper under it peels them off into the block behind it")
            .pointAt(util.vector().blockSurface(scraperPos, Direction.NORTH))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);

        scene.overlay().showControls(util.vector().blockSurface(scraperPos, Direction.NORTH), Pointing.DOWN, 40)
            .rightClick().withItem(new ItemStack(Items.EMERALD));
        scene.idle(7);
        scene.world().setFilterData(util.select().position(scraperPos), ScraperBlockEntity.class,
            new ItemStack(Items.EMERALD));
        scene.overlay().showText(70)
            .text("Its filter picks which items it takes")
            .colored(PonderPalette.GREEN)
            .pointAt(util.vector().blockSurface(scraperPos, Direction.NORTH))
            .placeNearTarget()
            .attachKeyFrame();
        for (Item item : List.of(Items.EMERALD, Items.COPPER_INGOT, Items.EMERALD)) {
            scene.world().createItemOnBelt(start, Direction.DOWN, new ItemStack(item));
            scene.idle(25);
        }
        scene.idle(120);
        scene.markAsFinished();
    }

    /** Sets the coat on every belt segment in {@code belt}, as a honey bottle or a slimeball does. */
    private static void coat(CreateSceneBuilder scene, Selection belt, String coat) {
        scene.world().modifyBlockEntityNBT(belt, BeltBlockEntity.class, nbt -> nbt.putString("create_sticky:coat", coat));
    }
}
