package io.github.soryyyn.sticky.client.ponder;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.element.ElementLink;
import com.zurrtum.create.client.ponder.api.element.EntityElement;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.packager.PackagerBlockEntity;
import io.github.soryyyn.sticky.bee.BeeVariant;
import io.github.soryyyn.sticky.bee.CagedBeeItem;
import io.github.soryyyn.sticky.flight.CourierBee;
import io.github.soryyyn.sticky.hive.ApiaryBlockEntity;
import io.github.soryyyn.sticky.registry.StickyEntityTypes;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Ponder scenes of the Apiary: building one, sending packages, and the Hive Link. */
final class HiveScenes {
    private HiveScenes() {
    }

    /** apiary/intro: a 3x3x2 hive at (1..3, 1..2, 1..3); its controller is the bottom corner (1, 1, 1). */
    static void intro(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("apiary_intro", "Building an Apiary");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        showHive(scene, util);

        scene.overlay().showText(80)
            .text("Apiary blocks placed next to each other join into one hive, up to 3x3 wide and 8 high")
            .pointAt(util.vector().topOf(1, 2, 3))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(80)
            .text("Every block houses 3 bees and holds 2000 mB of honey, so a bigger hive sends more bees at once")
            .pointAt(util.vector().topOf(2, 2, 2))
            .placeNearTarget();
        scene.idle(90);

        Vec3 side = util.vector().blockSurface(util.grid().at(2, 2, 1), Direction.NORTH);
        scene.overlay().showControls(side, Pointing.DOWN, 40).rightClick().withItem(new ItemStack(AllItems.HONEY_BUCKET));
        scene.idle(10);
        BlockPos controller = util.grid().at(1, 1, 1);
        for (int i = 0; i < 9; i++) {
            scene.world().modifyBlockEntity(controller, ApiaryBlockEntity.class, hive -> hive.honey().fill(2000));
            scene.idle(3);
        }
        scene.overlay().showText(80)
            .text("Pipe in honey, or use honey bottles and buckets on it. Every flight costs honey")
            .pointAt(side)
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(70)
            .text("The sight glass on every box shows how much is left")
            .pointAt(util.vector().blockSurface(util.grid().at(1, 1, 3), Direction.WEST))
            .placeNearTarget();
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(2, 2, 2), Pointing.DOWN, 40).rightClick()
            .withItem(new ItemStack(Items.NAME_TAG));
        scene.idle(10);
        scene.overlay().showText(80)
            .text("Name it with a name tag: the name is the hive's address")
            .pointAt(util.vector().topOf(2, 2, 2))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);

        // a bee caught in a cage, then moved into the hive
        Vec3 wild = util.vector().of(4.5, 2.2, 1.5);
        ElementLink<EntityElement> bee = bee(scene, wild, ItemStack.EMPTY);
        scene.idle(15);
        scene.overlay().showControls(wild.add(0, 0.4, 0), Pointing.DOWN, 40).rightClick()
            .withItem(new ItemStack(StickyItems.BEE_CAGE));
        scene.idle(10);
        gone(scene, bee);
        scene.overlay().showText(70)
            .text("Catch a bee with a Bee Cage")
            .pointAt(wild)
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(80);
        scene.overlay().showControls(util.vector().topOf(3, 2, 2), Pointing.DOWN, 40).rightClick()
            .withItem(CagedBeeItem.of(BeeVariant.COMMON));
        scene.idle(10);
        Vec3 entrance = entrance(util, 2, 2);
        ElementLink<EntityElement> moving = bee(scene, entrance.add(0, 1.6, 0), ItemStack.EMPTY);
        fly(scene, moving, t -> entrance.add(0, 1.6 * (1 - t), 0), 20);
        gone(scene, moving);
        scene.overlay().showText(90)
            .text("Use the Caged Bee on the hive to move the bee in; the empty cage comes back. A Bee Cage on the hive takes a bee out")
            .pointAt(util.vector().topOf(3, 2, 2))
            .placeNearTarget();
        scene.idle(100);
        scene.markAsFinished();
    }

    /**
     * apiary/sending: on the left of the view a hive, a packager facing west with a Stock Link on it and a chest at
     * (4..6, 1, 1); on the right a hive, a packager facing north and a chest at (1, 1, 4..6).
     */
    static void sending(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("apiary_sending", "Sending packages with bees");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos packager = util.grid().at(5, 1, 1);
        BlockPos hive = util.grid().at(4, 1, 1);
        BlockPos otherHive = util.grid().at(1, 1, 4);
        BlockPos otherPackager = util.grid().at(1, 1, 5);

        scene.world().showSection(util.select().fromTo(5, 1, 1, 6, 2, 1), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(hive), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(80)
            .text("Next to a packager, a hive takes the packages it makes, like a frogport")
            .pointAt(util.vector().topOf(hive))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(80)
            .text("The Stock Link on that packager puts the hive on its network")
            .pointAt(util.vector().topOf(5, 2, 1))
            .placeNearTarget();
        scene.idle(90);

        scene.world().showSection(util.select().fromTo(1, 1, 4, 1, 1, 6), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(80)
            .text("Name another hive with a name tag, then address packages to that name")
            .pointAt(util.vector().topOf(otherHive))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);

        ItemStack box = PackageItem.containing(List.of(new ItemStack(Items.EMERALD, 16)));
        PackageItem.addAddress(box, "Garden");
        scene.world().modifyBlockEntity(packager, PackagerBlockEntity.class, be -> {
            be.heldBox = box.copy();
            be.animationInward = false;
            be.animationTicks = PackagerBlockEntity.CYCLE;
        });
        scene.idle(25);
        scene.world().modifyBlockEntity(packager, PackagerBlockEntity.class, be -> be.heldBox = ItemStack.EMPTY);
        Vec3 from = entrance(util, 4, 1).subtract(0, 1, 0);
        Vec3 to = entrance(util, 1, 4).subtract(0, 1, 0);
        ElementLink<EntityElement> bee = bee(scene, from, box);
        scene.overlay().showText(80)
            .text("Once a bee is home and the hive has honey for the trip, the bee flies the package over")
            .pointAt(from.add(0, 1, 0))
            .placeNearTarget();
        fly(scene, bee, t -> from.lerp(to, t).add(0, 1.4 * Mth.sin(t * Mth.PI), 0), 50);
        gone(scene, bee);
        scene.world().modifyBlockEntity(otherPackager, PackagerBlockEntity.class, be -> {
            be.heldBox = box.copy();
            be.animationInward = true;
            be.animationTicks = PackagerBlockEntity.CYCLE;
        });
        scene.idle(10);
        scene.overlay().showText(80)
            .text("The other hive hands it to the packager next to it, which unpacks it")
            .pointAt(util.vector().topOf(otherPackager))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(90)
            .text("Address a package to @PlayerName and a bee brings it to that player, even into the Nether or the End")
            .independent(40);
        scene.idle(100);

        scene.effects().indicateRedstone(otherHive);
        scene.overlay().showOutline(PonderPalette.RED, otherHive, util.select().position(otherHive), 80);
        scene.overlay().showText(80)
            .text("Redstone power closes a hive: it takes no packages while powered")
            .colored(PonderPalette.RED)
            .pointAt(util.vector().topOf(otherHive))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }

    /** apiary/intro again, for the Hive Link. */
    static void hiveLink(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("hive_link", "Ordering with a Hive Link");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        showHive(scene, util);

        scene.overlay().showControls(util.vector().topOf(2, 2, 2), Pointing.DOWN, 40).rightClick()
            .withItem(new ItemStack(StickyItems.HIVE_LINK));
        scene.idle(10);
        scene.effects().indicateSuccess(util.grid().at(2, 2, 2));
        scene.overlay().showText(80)
            .text("Use a Hive Link on a hive to link it: one Hive Link holds up to 8 hives")
            .pointAt(util.vector().topOf(2, 2, 2))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);
        scene.overlay().showControls(util.vector().topOf(2, 2, 2), Pointing.DOWN, 40).rightClick().whileSneaking()
            .withItem(new ItemStack(StickyItems.HIVE_LINK));
        scene.overlay().showText(70)
            .text("Sneak and use it on a hive to unlink it again")
            .pointAt(util.vector().topOf(2, 2, 2))
            .placeNearTarget();
        scene.idle(80);

        scene.overlay().showText(90)
            .text("Use it anywhere, at any distance and in any dimension, to order from the linked hive's network")
            .independent(40)
            .attachKeyFrame();
        scene.idle(100);
        ItemStack box = PackageItem.containing(List.of(new ItemStack(Items.BREAD, 8)));
        Vec3 from = entrance(util, 2, 2);
        Vec3 away = util.vector().of(-1.5, 5, 6.5);
        ElementLink<EntityElement> bee = bee(scene, from, box);
        scene.overlay().showText(80)
            .text("A bee then brings the order to you")
            .pointAt(from.add(0, 0.5, 0))
            .placeNearTarget();
        fly(scene, bee, t -> from.lerp(away, t * t).add(0, 1.5 * Mth.sin(t * Mth.PI / 2), 0), 50);
        gone(scene, bee);
        scene.idle(40);
        scene.markAsFinished();
    }

    private static void showHive(CreateSceneBuilder scene, SceneBuildingUtil util) {
        Selection bottom = util.select().fromTo(1, 1, 1, 3, 1, 3);
        Selection top = util.select().fromTo(1, 2, 1, 3, 2, 3);
        scene.world().showSection(bottom, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(top, Direction.DOWN);
        scene.idle(20);
    }

    /** The upper entrance in the middle of a hive's roof, the top of the hive's column at x, z. */
    private static Vec3 entrance(SceneBuildingUtil util, int x, int z) {
        return util.vector().of(x + 0.5, 3.05, z + 0.5);
    }

    /** A bee that only moves where the scene puts it, with a package hanging below it (or none). */
    static ElementLink<EntityElement> bee(CreateSceneBuilder scene, Vec3 at, ItemStack cargo) {
        return scene.world().createEntity(level -> {
            CourierBee bee = StickyEntityTypes.COURIER_BEE.create(level, EntitySpawnReason.EVENT);
            if (bee == null)
                throw new IllegalStateException("no courier bee");
            bee.setCargo(cargo);
            bee.snapTo(at.x, at.y, at.z, 0, 0);
            return bee;
        });
    }

    /** Takes a bee out of the scene. */
    static void gone(CreateSceneBuilder scene, ElementLink<EntityElement> bee) {
        scene.world().modifyEntity(bee, net.minecraft.world.entity.Entity::discard);
    }

    /** Flies a bee along {@code path} (0 to 1), one step a tick. */
    static void fly(CreateSceneBuilder scene, ElementLink<EntityElement> bee, Function<Float, Vec3> path, int ticks) {
        for (int tick = 1; tick <= ticks; tick++) {
            Vec3 pos = path.apply(tick / (float) ticks);
            scene.world().modifyEntity(bee, entity -> ((CourierBee) entity).driveTo(pos, 0));
            scene.idle(1);
        }
    }
}
