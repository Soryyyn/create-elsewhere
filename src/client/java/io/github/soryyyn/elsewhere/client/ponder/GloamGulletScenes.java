package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.element.ElementLink;
import com.zurrtum.create.client.ponder.api.element.EntityElement;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageStyles;
import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import io.github.soryyyn.elsewhere.client.gullet.GulletEffects;
import io.github.soryyyn.elsewhere.fluid.ElsewhereFluids;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlock;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity.Status;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.gullet.GulletDrop;
import io.github.soryyyn.elsewhere.gullet.GulletLanding;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** The Ponder scenes of the Gloam Gullet. Every Gullet faces north, the way the camera looks from. */
final class GloamGulletScenes {
    /** From a package falling in to the rings on the pool of the Gullet it goes to. */
    private static final int WAY = 22;
    private static final int FALL = 12;
    private static final ItemStack FIRST = new ItemStack(Items.ENDER_PEARL), SECOND = new ItemStack(Items.AMETHYST_SHARD);

    private GloamGulletScenes() {
    }

    /** gloam_gullet_opening: two closed Gullets without items or Gloam, their middles at (6, 1, 2) and (2, 1, 6). */
    static void opening(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("gloam_gullet_opening", "Opening a Gloam Gullet");
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos here = util.grid().at(6, 1, 2), there = util.grid().at(2, 1, 6);

        scene.world().showSection(around(util, here), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showOutlineWithText(around(util, here), 90)
            .text("A Gloam Gullet sends _packages_ to other Gloam Gullets. One item opens up into _3x3 blocks_")
            .pointAt(util.vector().topOf(here)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.addKeyframe();
        tune(scene, here, FIRST, SECOND);
        scene.overlay().showText(90)
            .text("Set _two items_ as its frequency. Gloam Gullets with the _same two items_ are linked together")
            .pointAt(slot(here, 1)).placeNearTarget();
        scene.idle(100);

        scene.overlay().showControls(util.vector().topOf(here), Pointing.DOWN, 50).rightClick()
            .withItem(new ItemStack(ElsewhereFluids.GLOAM_BUCKET));
        scene.idle(7);
        scene.overlay().showText(80)
            .text("Then feed it Gloam, with a *bucket*, a *Gel Cube* or a *pipe*")
            .pointAt(util.vector().topOf(here)).placeNearTarget().attachKeyFrame();
        scene.idle(30);
        wake(scene, util, here);
        scene.idle(60);
        scene.overlay().showText(60)
            .text("The pool begins to turn: it is _open_")
            .pointAt(util.vector().topOf(here)).placeNearTarget();
        scene.idle(75);

        scene.world().showSection(around(util, there), Direction.DOWN);
        scene.idle(20);
        scene.addKeyframe();
        tune(scene, there, FIRST, SECOND);
        wake(scene, util, there);
        scene.overlay().showText(90)
            .text("Give another Gloam Gullet the _same two items_, and they find each other")
            .pointAt(slot(there, 1)).placeNearTarget();
        scene.idle(100);
        throwIn(scene, here, box(0));
        scene.overlay().showText(60)
            .text("Let a package fall into one...")
            .pointAt(util.vector().topOf(here)).placeNearTarget().attachKeyFrame();
        scene.idle(WAY);
        arrive(scene, there);
        scene.idle(50);
        scene.overlay().showText(80)
            .text("...and it waits in the other. _Right-click with an empty hand_ to take it out")
            .pointAt(util.vector().topOf(there)).placeNearTarget();
        scene.idle(15);
        scene.overlay().showControls(util.vector().topOf(there), Pointing.DOWN, 50).rightClick();
        scene.idle(80);
        scene.markAsFinished();
    }

    /**
     * gloam_gullet_feeding: an open Gullet that sends, its middle at (6, 1, 2), with a belt from (6, 1, 8) to (6, 1, 4)
     * running into it and a Weighted Ejector at (1, 1, 2) aimed at it, both with a motor; and an open one that receives
     * at (3, 1, 6).
     */
    static void feeding(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("gloam_gullet_feeding", "Feeding a Gloam Gullet");
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(0.8f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos sender = util.grid().at(6, 1, 2), receiver = util.grid().at(3, 1, 6), ejector = util.grid().at(1, 1, 2),
            belt = util.grid().at(6, 1, 7);
        scene.world().showSection(around(util, sender), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(around(util, receiver), Direction.DOWN);
        scene.idle(20);

        scene.overlay().showText(90)
            .text("Only _packages_ go in. Throw one in, and the dark closes over it")
            .pointAt(util.vector().topOf(sender)).placeNearTarget().attachKeyFrame();
        scene.idle(30);
        throwIn(scene, sender, box(0));
        scene.idle(WAY);
        arrive(scene, receiver);
        scene.idle(60);

        scene.world().showSection(util.select().fromTo(6, 1, 4, 7, 1, 8), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(90)
            .text("*Belts*, *funnels* and *chutes* can feed it from the _top or any side_")
            .pointAt(util.vector().topOf(6, 1, 4)).placeNearTarget().attachKeyFrame();
        for (int i = 1; i <= 3; i++) {
            scene.world().createItemOnBelt(belt, Direction.SOUTH, box(i));
            scene.idle(25);
        }
        for (int i = 0; i < 3; i++) {
            scene.idle(20);
            arrive(scene, receiver);
        }
        scene.idle(20);

        scene.world().showSection(util.select().fromTo(1, 1, 1, 1, 1, 2), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(90)
            .text("A *Weighted Ejector* can toss them in _from afar_")
            .pointAt(util.vector().topOf(ejector)).placeNearTarget().attachKeyFrame();
        scene.idle(15);
        scene.world().createItemOnBeltLike(ejector, Direction.WEST, box(2));
        for (int i = 0; i < 45; i++) {
            scene.world().modifyEntities(EjectorItemEntity.class, thrown -> catchThrown(thrown, sender));
            scene.idle(1);
        }
        scene.idle(10);
        arrive(scene, receiver);
        scene.idle(35);

        scene.overlay().showText(110)
            .text("With nowhere to send them, it holds up to _nine packages_. After that, !it takes no more!")
            .pointAt(util.vector().topOf(sender)).placeNearTarget().attachKeyFrame();
        scene.idle(120);
        scene.markAsFinished();
    }

    /**
     * gloam_gullet_falling: an open Gullet that receives, its middle at (4, 5, 4), on girders, over a belt from (4, 1, 4) to
     * (0, 1, 4) with a motor at (4, 1, 5).
     */
    static void falling(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("gloam_gullet_falling", "Out the other side");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.8f);
        scene.setSceneOffsetY(-1.5f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos gullet = util.grid().at(4, 5, 4), belt = util.grid().at(4, 1, 4), end = util.grid().at(0, 1, 4);
        scene.world().showSection(util.select().fromTo(3, 1, 5, 3, 4, 5).add(util.select().fromTo(5, 1, 3, 5, 4, 3)),
            Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(around(util, gullet), Direction.DOWN);
        scene.idle(20);

        Vec3 edge = util.vector().blockSurface(gullet.west(), Direction.WEST);
        scene.overlay().showText(100)
            .text("What arrives _stays inside_ as long as nothing below can catch it")
            .pointAt(edge).placeNearTarget().attachKeyFrame();
        scene.idle(30);
        for (int i = 0; i < 3; i++) {
            arrive(scene, gullet);
            scene.idle(25);
        }
        scene.idle(10);

        scene.world().showSection(util.select().fromTo(0, 1, 4, 4, 1, 4).add(util.select().position(4, 1, 5)),
            Direction.EAST);
        scene.idle(15);
        scene.overlay().showText(110)
            .text("Put a *belt*, a *chute* or a *chest* below its middle, and packages _fall out of the bottom_")
            .pointAt(util.vector().topOf(end)).placeNearTarget().attachKeyFrame();
        scene.idle(10);
        for (int i = 0; i < 4; i++) {
            fallOut(scene, gullet, belt, box(i));
            scene.idle(18);
        }

        scene.overlay().showText(90)
            .text("They can fall _up to four blocks_ deep")
            .pointAt(util.vector().centerOf(3, 3, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(20);
        for (int i = 0; i < 2; i++) {
            fallOut(scene, gullet, belt, box(i));
            scene.idle(25);
        }
        scene.idle(15);
        scene.overlay().showText(90)
            .text("*Funnels* !can't pull packages out!. Only your _empty hand_ can reach in")
            .pointAt(edge).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.markAsFinished();
    }

    /**
     * gloam_gullet_dimensions: two places in one, shown one after the other. An open Gullet that sends, its middle at
     * (4, 1, 2); and an open one that receives at (2, 4, 5), over a belt from (2, 1, 5) to (2, 1, 1) with a motor at
     * (3, 1, 5).
     */
    static void dimensions(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("gloam_gullet_dimensions", "Into another dimension");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.8f);
        scene.setSceneOffsetY(-1);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos here = util.grid().at(4, 1, 2), there = util.grid().at(2, 4, 5), belt = util.grid().at(2, 1, 5);
        Selection floor = util.select().fromTo(0, 0, 0, 6, 0, 6);
        scene.world().showSection(around(util, here), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(80)
            .text("No distance is too far for a Gloam Gullet. Let a package fall in _here_...")
            .pointAt(util.vector().topOf(here)).placeNearTarget().attachKeyFrame();
        scene.idle(45);
        throwIn(scene, here, box(0));
        scene.idle(50);
        scene.world().hideSection(floor.add(around(util, here)), Direction.UP);
        scene.idle(25);

        Selection posts = util.select().fromTo(1, 1, 6, 1, 3, 6).add(util.select().fromTo(3, 1, 6, 3, 3, 6)),
            chorus = util.select().fromTo(5, 1, 4, 5, 2, 4), flower = util.select().position(5, 3, 4);
        scene.world().setBlocks(floor, Blocks.END_STONE.defaultBlockState(), false);
        scene.world().setBlocks(posts, Blocks.PURPUR_PILLAR.defaultBlockState(), false);
        scene.world().setBlocks(chorus, Blocks.CHORUS_PLANT.defaultBlockState()
            .setValue(BlockStateProperties.UP, true).setValue(BlockStateProperties.DOWN, true), false);
        scene.world().setBlocks(flower, Blocks.CHORUS_FLOWER.defaultBlockState(), false);
        scene.world().showSection(floor, Direction.UP);
        scene.idle(10);
        scene.world().showSection(posts.copy().add(chorus).add(flower), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(2, 1, 1, 2, 1, 5).add(util.select().position(3, 1, 5)),
            Direction.DOWN);
        scene.world().showSection(around(util, there), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(80)
            .text("...and it comes out _in the End_")
            .pointAt(util.vector().blockSurface(there.west(), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(20);
        fallOut(scene, there, belt, box(0));
        scene.idle(70);
        scene.overlay().showText(80)
            .text("It works between _all dimensions_, in both directions")
            .pointAt(util.vector().blockSurface(there.west(), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(90)
            .text("_Nobody has to be there_. The package wakes up the other side")
            .pointAt(util.vector().blockSurface(there.west(), Direction.WEST)).placeNearTarget();
        scene.idle(20);
        fallOut(scene, there, belt, box(1));
        scene.idle(75);
        scene.markAsFinished();
    }

    /**
     * gloam_gullet_many: four open Gullets, their middles at (7, 1, 1), which sends, (1, 1, 1), (1, 1, 7) and (7, 1, 5), the
     * nearest. A lever at (1, 1, 5), off, next to the third.
     */
    static void sharing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("gloam_gullet_sharing", "Who gets the package");
        Many gullets = many(scene, util);
        BlockPos sender = gullets.sender;

        scene.overlay().showFilterSlotInput(slot(sender, 2), Direction.NORTH, 180);
        scene.overlay().showText(80)
            .text("The _third slot_ sets what a Gloam Gullet does: _send_, _receive_ or _both_")
            .pointAt(slot(sender, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(80)
            .text("It also sets who gets the next package, if there are several to choose from")
            .pointAt(slot(sender, 2)).placeNearTarget();
        scene.idle(90);

        split(scene, sender, GulletSplit.ROUND_ROBIN);
        scene.overlay().showText(70)
            .text("_Round robin_: each one gets a package in turn")
            .pointAt(slot(sender, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(75);
        send(scene, util, sender, gullets.first, gullets.second, gullets.nearest, gullets.first);

        split(scene, sender, GulletSplit.RANDOM);
        scene.overlay().showText(70)
            .text("_Random_: any of them can be next")
            .pointAt(slot(sender, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(75);
        send(scene, util, sender, gullets.second, gullets.nearest, gullets.nearest, gullets.first);

        split(scene, sender, GulletSplit.NEAREST);
        scene.overlay().showText(90)
            .text("_Nearest first_: the closest one gets them all. Only when it is !full! the next one does")
            .pointAt(slot(sender, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(95);
        send(scene, util, sender, gullets.nearest, gullets.nearest, gullets.nearest);
        scene.idle(10);
        scene.markAsFinished();
    }

    /** The same four Gullets as {@link #sharing}. */
    static void linking(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("gloam_gullet_linking", "Many Gloam Gullets together");
        Many gullets = many(scene, util);
        BlockPos sender = gullets.sender, lever = util.grid().at(1, 1, 5);

        scene.overlay().showText(80)
            .text("_Any number_ of Gloam Gullets can share the same two items")
            .pointAt(slot(sender, 1)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.addKeyframe();
        tune(scene, gullets.nearest, new ItemStack(Items.ECHO_SHARD), new ItemStack(Items.BLAZE_POWDER));
        scene.overlay().showText(90)
            .text("_Other items_ make a link of their own. This one no longer gets their packages")
            .pointAt(slot(gullets.nearest, 1)).placeNearTarget();
        scene.idle(95);
        send(scene, util, sender, gullets.first, gullets.second);

        scene.world().showSection(util.select().position(lever), Direction.DOWN);
        scene.idle(15);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.effects().indicateRedstone(lever);
        show(scene, util, gullets.second, Status.POWERED);
        scene.overlay().showText(90)
            .text("A *redstone signal* !closes! a Gloam Gullet. Packages then go to the _others_")
            .pointAt(util.vector().topOf(gullets.second)).placeNearTarget().attachKeyFrame();
        scene.idle(95);
        send(scene, util, sender, gullets.first, gullets.first);

        scene.overlay().showText(90)
            .text("While open, it sips _1 mB of Gloam a second_, even with nothing to send")
            .pointAt(util.vector().topOf(gullets.first)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        show(scene, util, gullets.first, Status.NO_GLOAM);
        scene.overlay().showText(80)
            .text("Without Gloam it !falls asleep! until you feed it again")
            .pointAt(util.vector().topOf(gullets.first)).placeNearTarget();
        scene.idle(90);
        scene.markAsFinished();
    }

    private record Many(BlockPos sender, BlockPos first, BlockPos second, BlockPos nearest) {
    }

    private static Many many(CreateSceneBuilder scene, SceneBuildingUtil util) {
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(0.62f);
        scene.showBasePlate();
        scene.idle(10);
        Many gullets = new Many(util.grid().at(7, 1, 1), util.grid().at(1, 1, 1), util.grid().at(1, 1, 7),
            util.grid().at(7, 1, 5));
        for (BlockPos gullet : List.of(gullets.sender, gullets.first, gullets.second, gullets.nearest)) {
            scene.world().showSection(around(util, gullet), Direction.DOWN);
            scene.idle(5);
        }
        scene.idle(15);
        return gullets;
    }

    private static void split(CreateSceneBuilder scene, BlockPos middle, GulletSplit split) {
        gullet(scene, middle, gullet -> gullet.mode().set(GulletDirection.SEND, split));
    }

    /** One package after the other to each of them, with a frame round the one that gets it. */
    private static void send(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos sender, BlockPos... receivers) {
        for (int i = 0; i < receivers.length; i++) {
            throwIn(scene, sender, box(i));
            scene.idle(WAY);
            arrive(scene, receivers[i]);
            scene.overlay().showOutline(PonderPalette.GREEN, receivers[i], around(util, receivers[i]), 18);
            scene.idle(20);
        }
        scene.idle(10);
    }

    /** All nine blocks round a Gullet's middle. */
    private static Selection around(SceneBuildingUtil util, BlockPos middle) {
        return util.select().fromTo(middle.offset(-1, 0, -1), middle.offset(1, 0, 1));
    }

    /** A slot on the front, counted from the left. */
    private static Vec3 slot(BlockPos middle, int number) {
        return Vec3.atLowerCornerOf(middle.north()).add(1 - (3.25 + 4.75 * number) / 16, 6 / 16.0, 0);
    }

    private static void gullet(CreateSceneBuilder scene, BlockPos middle, Consumer<GloamGulletBlockEntity> change) {
        scene.world().modifyBlockEntity(middle.north(), GloamGulletBlockEntity.class, change);
    }

    private static void effects(CreateSceneBuilder scene, BlockPos middle, Consumer<GulletEffects> play) {
        gullet(scene, middle, gullet -> play.accept(gullet.getBehaviour(GulletEffects.TYPE)));
    }

    /** Clicks both frequency slots, one after the other: takes 45 ticks. */
    private static void tune(CreateSceneBuilder scene, BlockPos middle, ItemStack left, ItemStack right) {
        for (int i = 0; i < 2; i++) {
            ItemStack item = i == 0 ? left : right;
            boolean first = i == 0;
            scene.overlay().showFilterSlotInput(slot(middle, i), Direction.NORTH, 30);
            scene.overlay().showControls(slot(middle, i), first ? Pointing.RIGHT : Pointing.LEFT, 25).rightClick()
                .withItem(item);
            scene.idle(7);
            gullet(scene, middle, gullet -> gullet.frequency().setFrequency(first, item));
            scene.idle(8);
        }
        scene.idle(15);
    }

    private static void wake(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos middle) {
        show(scene, util, middle, Status.IDLE);
    }

    private static void show(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos middle, Status status) {
        scene.world().modifyBlockEntityNBT(util.select().position(middle.north()), GloamGulletBlockEntity.class,
            nbt -> nbt.putString("Status", status.name()));
        scene.world().modifyBlocks(around(util, middle), state -> state.setValue(GloamGulletBlock.OPEN, status.isOpen()),
            false);
    }

    private static ItemStack box(int style) {
        return new ItemStack(PackageStyles.STANDARD_BOXES.get(style % PackageStyles.STANDARD_BOXES.size()));
    }

    /** Takes 9 ticks, until the pool has it. */
    private static void throwIn(CreateSceneBuilder scene, BlockPos middle, ItemStack box) {
        ElementLink<EntityElement> thrown = scene.world().createEntity(level -> {
            PackageEntity entity = new PackageEntity(level, middle.getX() - 0.6, middle.getY() + 2.6, middle.getZ() + 0.1);
            entity.box = box;
            entity.setDeltaMovement(0.11, 0.12, 0.04);
            return entity;
        });
        scene.idle(9);
        scene.world().modifyEntity(thrown, entity -> {
            if (entity.level().getBlockEntity(middle.north()) instanceof GloamGulletBlockEntity gullet)
                gullet.getBehaviour(GulletEffects.TYPE).fallIn(new GulletLanding(-1, box,
                    entity.position().subtract(Vec3.atLowerCornerOf(middle)), entity.getDeltaMovement(),
                    entity.getYRot(), 1));
            entity.discard();
        });
    }

    private static void arrive(CreateSceneBuilder scene, BlockPos middle) {
        effects(scene, middle, GulletEffects::arrive);
    }

    /** Takes the package a Weighted Ejector threw shortly before it lands: in Ponder the ejector just drops it there. */
    private static void catchThrown(EjectorItemEntity thrown, BlockPos middle) {
        if (thrown.launcher == null || thrown.progress + 7 < thrown.launcher.getTotalFlyingTicks()
            || !(thrown.level().getBlockEntity(middle.north()) instanceof GloamGulletBlockEntity gullet))
            return;
        Vec3 now = thrown.getLaunchedItemLocation(thrown.progress);
        gullet.getBehaviour(GulletEffects.TYPE).fallIn(new GulletLanding(-1, thrown.getItem().copy(),
            now.subtract(Vec3.atLowerCornerOf(middle)).subtract(0, 3 / 16.0, 0),
            thrown.getLaunchedItemLocation(thrown.progress + 1).subtract(now), -90 - thrown.progress * 20,
            GloamGulletBlockEntity.CARRIED_SIZE));
        thrown.discard();
    }

    /** Takes {@link #FALL} ticks, until the package lies on the belt. */
    private static void fallOut(CreateSceneBuilder scene, BlockPos middle, BlockPos belt, ItemStack box) {
        float depth = middle.getY() - belt.getY() - 13 / 16f;
        effects(scene, middle, gullet -> gullet.fallOut(new GulletDrop(box, depth, true, FALL)));
        scene.idle(FALL);
        scene.world().createItemOnBelt(belt, Direction.DOWN, box);
    }
}
