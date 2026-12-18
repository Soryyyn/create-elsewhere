package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.gui.AllIcons;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.element.ElementLink;
import com.zurrtum.create.client.ponder.api.element.EntityElement;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import io.github.soryyyn.elsewhere.gloam.CloneSamples;
import io.github.soryyyn.elsewhere.gloam.Cloning;
import io.github.soryyyn.elsewhere.gloam.CloningChamberBlockEntity;
import io.github.soryyyn.elsewhere.gloam.CloningChamberBlockEntity.Status;
import io.github.soryyyn.elsewhere.registry.ElsewhereDataComponents;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Ponder scenes of the Cloning Chamber and the Sampling Syringe. Mobs stand still in Ponder: they have no AI there. */
final class CloningScenes {
    private static final int SPEED = 64;
    /** A cow facing the camera. */
    private static final float TO_CAMERA = 135;
    private static final double COW_HEIGHT = 1.4;

    private CloningScenes() {
    }

    /** cloning_chamber_sampling: a Cloning Chamber at (3, 1, 5). */
    static void sampling(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cloning_chamber_sampling", "Taking samples");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.9f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos chamber = util.grid().at(3, 1, 5);
        Vec3 first = new Vec3(4.6, 1, 1.6), second = new Vec3(1.8, 1, 2.2), third = new Vec3(5.6, 1, 4.4),
            pig = new Vec3(1.3, 1, 4.4);
        ElementLink<EntityElement> firstCow = cow(scene, first, TO_CAMERA, false);
        ElementLink<EntityElement> secondCow = cow(scene, second, TO_CAMERA + 50, false);
        ElementLink<EntityElement> thirdCow = cow(scene, third, TO_CAMERA - 40, false);
        mob(scene, EntityTypes.PIG, pig, TO_CAMERA, false);
        scene.idle(20);

        scene.overlay().showControls(above(first), Pointing.DOWN, 50).rightClick().withItem(syringe(0));
        scene.idle(7);
        scene.overlay().showText(90)
            .text("Every copy begins with samples. _Right-click_ a mob with a *Sampling Syringe* to take one")
            .pointAt(side(first)).placeNearTarget().attachKeyFrame();
        scene.idle(15);
        poke(scene, firstCow, first, 537);
        scene.idle(85);

        scene.overlay().showControls(above(first), Pointing.DOWN, 60).showing(AllIcons.I_MTD_CLOSE).withItem(syringe(1));
        scene.idle(7);
        scene.overlay().showText(90)
            .text("Each mob gives !only one!. Those you are done with _drip violet_")
            .pointAt(side(first)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showText(110)
            .text("The syringe is full with _30 samples_, all from the _same kind_ of mob")
            .pointAt(side(second)).placeNearTarget().attachKeyFrame();
        scene.idle(15);
        scene.overlay().showControls(above(second), Pointing.DOWN, 35).rightClick().withItem(syringe(15));
        scene.idle(10);
        poke(scene, secondCow, second, 322);
        scene.idle(35);
        scene.overlay().showControls(above(third), Pointing.DOWN, 35).rightClick().withItem(syringe(Cloning.SAMPLES));
        scene.idle(10);
        poke(scene, thirdCow, third, 277);
        scene.idle(50);

        scene.world().showSection(util.select().position(chamber), Direction.DOWN);
        scene.idle(20);
        Vec3 front = util.vector().blockSurface(chamber, Direction.WEST);
        scene.overlay().showControls(util.vector().topOf(chamber), Pointing.DOWN, 50).rightClick()
            .withItem(syringe(Cloning.SAMPLES));
        scene.idle(7);
        scene.overlay().showText(90)
            .text("_Right-click_ a *Cloning Chamber* with the full syringe. That is the mob it will grow")
            .pointAt(front).placeNearTarget().attachKeyFrame();
        scene.idle(15);
        scene.effects().indicateSuccess(chamber);
        scene.idle(85);
        scene.overlay().showControls(pig.add(0, 1, 0), Pointing.DOWN, 60).rightClick().withItem(syringe(0));
        scene.idle(7);
        scene.overlay().showText(80)
            .text("The syringe is _empty again_, ready for _another kind_ of mob")
            .pointAt(pig.add(-0.3, 0.5, 0)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }

    /** The machine of {@link #machine}, put together step by step. */
    static void growing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cloning_chamber_growing", "Growing copies");
        Machine machine = machine(scene, util);
        BlockPos chamber = machine.chamber;
        Vec3 side = util.vector().blockSurface(chamber, Direction.WEST);

        scene.world().showSection(machine.chamberAt, Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(80)
            .text("Once it knows its mob, the Cloning Chamber grows _copies_ of it out of Gloam")
            .pointAt(side).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.world().showSection(machine.drive, Direction.DOWN);
        scene.idle(15);
        turn(scene, util, SPEED);
        scene.overlay().showText(80)
            .text("Turn it _from below_. The _faster_ it turns, the sooner they are grown")
            .pointAt(util.vector().blockSurface(chamber.below(), Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.world().showSection(machine.supply, Direction.DOWN);
        scene.idle(15);
        scene.world().propagatePipeChange(machine.pump);
        scene.overlay().showText(90)
            .text("Gloam goes in _from the top_. Every copy takes _250 mB_")
            .pointAt(util.vector().topOf(chamber)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        status(scene, util, chamber, Status.BUBBLING);
        scene.overlay().showText(60)
            .text("When the Gloam _bubbles_, they are ready...")
            .pointAt(side).placeNearTarget().attachKeyFrame();
        scene.idle(65);
        letOut(scene, util, chamber, List.of(new Vec3(4.9, 1, 3.4), new Vec3(1.2, 1, 3.6), new Vec3(2.9, 1, 1.9),
            new Vec3(5.6, 1, 1.5)));
        scene.idle(10);
        scene.overlay().showText(80)
            .text("...and _3 to 6 copies_ climb out at once")
            .pointAt(side(new Vec3(1.2, 1, 3.6))).placeNearTarget();
        scene.idle(90);
        scene.markAsFinished();
    }

    /** The machine of {@link #machine}, running, with a lever on the Chamber's front at (3, 2, 4). */
    static void running(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cloning_chamber_running", "Keeping it running");
        Machine machine = machine(scene, util);
        BlockPos chamber = machine.chamber, lever = util.grid().at(3, 2, 4);
        Vec3 side = util.vector().blockSurface(chamber, Direction.WEST);
        scene.world().modifyBlockEntity(chamber, CloningChamberBlockEntity.class,
            be -> be.tank().fill(CloningChamberBlockEntity.CAPACITY_MB));
        turn(scene, util, SPEED);
        scene.world().showSection(machine.chamberAt.copy().add(machine.drive), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(machine.supply, Direction.DOWN);
        scene.world().propagatePipeChange(machine.pump);
        scene.idle(15);
        status(scene, util, chamber, Status.BUBBLING);
        scene.idle(CloningChamberBlockEntity.BUBBLE_TICKS);
        List<Vec3> spots = List.of(new Vec3(4.9, 1, 3.4), new Vec3(1.2, 1, 3.6), new Vec3(2.9, 1, 2.7),
            new Vec3(5.8, 1, 1.6), new Vec3(4, 1, 1.4), new Vec3(1.4, 1, 1.5));
        List<ElementLink<EntityElement>> copies = letOut(scene, util, chamber, spots);
        status(scene, util, chamber, Status.CROWDED);
        scene.idle(25);

        scene.overlay().showOutlineWithText(util.select().position(chamber), 80)
            .text("With _6 copies_ around it, the Cloning Chamber !waits!")
            .colored(PonderPalette.RED).pointAt(side).placeNearTarget().attachKeyFrame();
        scene.idle(95);

        List<Integer> killed = List.of(1, 2, 4, 5);
        scene.addKeyframe();
        for (int i = 0; i < killed.size(); i++) {
            int copy = killed.get(i);
            kill(scene, copies.get(copy), spots.get(copy), i % 2 == 1);
        }
        scene.idle(5);
        scene.overlay().showText(110)
            .text("Copies drop _half the loot_. About _every second one_ leaves *Coagulated Gloam*")
            .pointAt(spots.get(killed.get(1)).add(0, 0.25, 0)).placeNearTarget();
        scene.idle(120);

        status(scene, util, chamber, Status.BUBBLING);
        scene.overlay().showText(60)
            .text("With _room again_, the next ones get ready")
            .pointAt(side).placeNearTarget().attachKeyFrame();
        scene.idle(25);
        scene.world().showSection(util.select().position(lever), Direction.SOUTH);
        scene.idle(45);

        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.effects().indicateRedstone(lever);
        status(scene, util, chamber, Status.POWERED);
        scene.overlay().showText(90)
            .text("A *redstone signal* !pauses! it, until the signal is gone")
            .colored(PonderPalette.RED).pointAt(util.vector().centerOf(lever)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.effects().indicateRedstone(lever);
        status(scene, util, chamber, Status.BUBBLING);
        scene.idle(CloningChamberBlockEntity.BUBBLE_TICKS);
        letOut(scene, util, chamber, killed.stream().map(spots::get).toList());
        status(scene, util, chamber, Status.CROWDED);
        scene.idle(50);
        scene.markAsFinished();
    }

    private record Machine(BlockPos chamber, BlockPos pump, Selection chamberAt, Selection drive, Selection supply) {
    }

    /**
     * cloning_chamber_growing: at the back of the plate a Cloning Chamber at (3, 2, 5) on a gearbox, whose shaft goes east
     * to a cogwheel at (5, 1, 5). As in Create's scenes the power comes out of the ground behind the plate: a large
     * cogwheel sunk in at (5, 0, 7) turns the cogwheel at (5, 1, 6), that one the shaft's. A cogwheel at (5, 2, 5) takes it
     * up to a pump at (5, 3, 5), which moves Gloam from the tank at (6, 1, 5) over the pipes at y 3 into the Chamber's top.
     */
    private static Machine machine(CreateSceneBuilder scene, SceneBuildingUtil util) {
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.78f);
        scene.setSceneOffsetY(-1.2f);
        scene.showBasePlate();
        scene.idle(10);
        Selection drive = util.select().fromTo(4, 1, 5, 5, 1, 5).add(util.select().position(5, 1, 6))
            .add(util.select().position(5, 0, 7));
        Selection supply = util.select().fromTo(3, 3, 5, 6, 3, 5).add(util.select().position(5, 2, 5))
            .add(util.select().fromTo(6, 1, 5, 6, 2, 5));
        return new Machine(util.grid().at(3, 2, 5), util.grid().at(5, 3, 5), util.select().fromTo(3, 1, 5, 3, 2, 5), drive,
            supply);
    }

    private static void turn(CreateSceneBuilder scene, SceneBuildingUtil util, int speed) {
        scene.world().setKineticSpeed(util.select().fromTo(3, 1, 5, 5, 1, 5), speed);
        scene.world().setKineticSpeed(util.select().position(3, 2, 5), speed);
        scene.world().setKineticSpeed(util.select().position(5, 2, 5), -speed);
        scene.world().setKineticSpeed(util.select().position(5, 3, 5), speed);
        scene.world().setKineticSpeed(util.select().position(5, 1, 6), -speed);
        scene.world().setKineticSpeed(util.select().position(5, 0, 7), speed / 2f);
    }

    /** Only a server works out what the Chamber does. */
    private static void status(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos chamber, Status status) {
        scene.world().modifyBlockEntityNBT(util.select().position(chamber), CloningChamberBlockEntity.class, nbt -> {
            nbt.store("Mob", EntityType.CODEC, EntityTypes.COW);
            nbt.putInt("Status", status.ordinal());
        });
    }

    /** The Gloam bursts, and a copy climbs out at each of the spots. */
    private static List<ElementLink<EntityElement>> letOut(CreateSceneBuilder scene, SceneBuildingUtil util,
        BlockPos chamber, List<Vec3> spots) {
        status(scene, util, chamber, Status.GROWING);
        scene.world().modifyBlockEntity(chamber, CloningChamberBlockEntity.class, be -> {
            be.tank().drain(Math.min(be.tank().millibuckets(), spots.size() * CloningChamberBlockEntity.COST_MB));
            splash(be.getLevel(), Vec3.atCenterOf(chamber), 80, 0.6);
            for (Vec3 spot : spots)
                splash(be.getLevel(), spot.add(0, COW_HEIGHT / 2, 0), 40, 0.4);
        });
        List<ElementLink<EntityElement>> copies = new ArrayList<>();
        for (int i = 0; i < spots.size(); i++)
            copies.add(cow(scene, spots.get(i), TO_CAMERA + (i * 70) % 150 - 60, true));
        return copies;
    }

    private static ElementLink<EntityElement> cow(CreateSceneBuilder scene, Vec3 at, float yaw, boolean copy) {
        return mob(scene, EntityTypes.COW, at, yaw, copy);
    }

    private static ElementLink<EntityElement> mob(CreateSceneBuilder scene, EntityType<? extends LivingEntity> type,
        Vec3 at, float yaw, boolean copy) {
        return scene.world().createEntity(level -> {
            LivingEntity mob = type.create(level, EntitySpawnReason.LOAD);
            mob.snapTo(at.x, at.y, at.z, yaw, 0);
            mob.yBodyRot = mob.yBodyRotO = mob.yHeadRot = mob.yHeadRotO = yaw;
            if (copy)
                Cloning.markCopy(mob);
            return mob;
        });
    }

    /** Takes a sample: the cow flinches, and drips violet for {@code ticks} from then on. */
    private static void poke(CreateSceneBuilder scene, ElementLink<EntityElement> cow, Vec3 at, int ticks) {
        scene.world().modifyEntity(cow, entity -> {
            ((LivingEntity) entity).hurtTime = ((LivingEntity) entity).hurtDuration = 10;
            splash(entity.level(), at.add(0, COW_HEIGHT / 2, 0), 12, 0.25);
        });
        scene.effects().emitParticles(at.add(0, COW_HEIGHT + 0.3, 0), scene.effects().simpleParticleEmitter(
            new DustParticleOptions(Cloning.GLOAM_VIOLET, 1.4f), new Vec3(0, -0.02, 0)), 0.12f, ticks);
    }

    /** Takes 18 ticks: the copy falls over, splats and leaves its loot. One that is really dead Ponder removes at once. */
    private static void kill(CreateSceneBuilder scene, ElementLink<EntityElement> copy, Vec3 at, boolean coagulates) {
        for (int i = 1; i <= 15; i++) {
            int time = i;
            scene.world().modifyEntity(copy, entity -> ((LivingEntity) entity).deathTime = time);
            scene.idle(1);
        }
        scene.world().modifyEntity(copy, entity -> splash(entity.level(), at.add(0, 0.5, 0), 48, 0.35));
        scene.world().modifyEntity(copy, Entity::discard);
        scene.world().createItemEntity(at.add(0.2, 0.4, 0), new Vec3(0.02, 0.15, 0), new ItemStack(Items.BEEF));
        if (coagulates)
            scene.world().createItemEntity(at.add(-0.2, 0.4, 0), new Vec3(-0.03, 0.15, -0.02),
                new ItemStack(ElsewhereItems.COAGULATED_GLOAM));
        scene.idle(3);
    }

    private static void splash(Level level, Vec3 at, int bits, double spread) {
        RandomSource random = level.getRandom();
        for (int i = 0; i < bits; i++)
            level.addParticle(ElsewhereParticleTypes.GLOAM_BIT, at.x + random.nextGaussian() * spread,
                at.y + random.nextGaussian() * spread, at.z + random.nextGaussian() * spread, random.nextGaussian() * 0.1,
                random.nextGaussian() * 0.1, random.nextGaussian() * 0.1);
    }

    private static Vec3 above(Vec3 cow) {
        return cow.add(0, COW_HEIGHT + 0.1, 0);
    }

    private static Vec3 side(Vec3 cow) {
        return cow.add(-0.3, COW_HEIGHT / 2, 0);
    }

    /** A syringe with that many samples of cows. */
    private static ItemStack syringe(int samples) {
        ItemStack syringe = new ItemStack(ElsewhereItems.SAMPLING_SYRINGE);
        if (samples > 0)
            syringe.set(ElsewhereDataComponents.CLONE_SAMPLES, new CloneSamples(EntityTypes.COW, samples));
        return syringe;
    }
}
