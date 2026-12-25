package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.AllItems;
import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.ParticleEmitter;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.element.ElementLink;
import com.zurrtum.create.client.ponder.api.element.EntityElement;
import com.zurrtum.create.client.ponder.api.element.WorldSectionElement;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumRegulatorBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlock;
import io.github.soryyyn.elsewhere.depths.pressure.intake.IntakeBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureMachines;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * The Ponder scene of the Intake. As in {@link PressureScenes}, what the server would do is done by hand here: Ponder's world finds no
 * entities for the Intake, so the scene moves what it draws in.
 */
final class IntakeScenes {
    private static final int SPEED = 32;
    /** Ticks an item flies, and a mob is dragged. */
    private static final int FLIES = 16, DRAGS = 50;
    /** Ticks a leaf takes for a block. */
    private static final int LEAF = 5;

    private IntakeScenes() {
    }

    /**
     * intake: an Intake at (5, 1, 4) that faces west, five blocks of open field before it, a belt behind it from (6, 1, 4) to (8, 1, 4). A line
     * at its south side, (5, 1, 5), comes from a Vacuum Regulator at (5, 1, 6) that faces north and a tank at (5, 1, 7). On top of it a lever.
     * Leaves from (1, 1, 3) to (2, 2, 5), but none at (1, 2, 4) and (2, 2, 4). As in Create's scenes the belt's power comes out of the ground behind the plate: a
     * large cogwheel sunk in at (7, 0, 9) turns the cogwheel at (8, 1, 9) and the shafts from (8, 1, 8) to (8, 1, 5). At the end a second
     * Intake, not in the schematic, goes beside the first at (5, 1, 3).
     */
    static void drawing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("intake", "Drawing in what is loose");
        scene.configureBasePlate(0, 0, 9);
        scene.scaleSceneView(0.72f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos intake = util.grid().at(5, 1, 4), regulator = util.grid().at(5, 1, 6), tank = regulator.south(), line = intake.south(), belt = intake.east(),
            beltEnd = belt.east(2), lever = intake.above(), second = intake.north();
        Selection belts = util.select().fromTo(belt, beltEnd), shafts = util.select().fromTo(8, 1, 5, 8, 1, 9), large = util.select().position(7, 0, 9);
        Vec3 mouth = util.vector().blockSurface(intake, Direction.WEST), wheel = util.vector().topOf(regulator);

        scene.world().showSection(util.select().position(intake), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(large, Direction.UP);
        scene.world().showSection(util.select().fromTo(belt, beltEnd).add(shafts), Direction.DOWN);
        scene.idle(15);
        scene.world().setKineticSpeed(belts, -SPEED);
        scene.world().setKineticSpeed(shafts, -SPEED);
        scene.world().setKineticSpeed(large, SPEED / 2f);
        scene.overlay().showText(80)
            .text("An *Intake* _sucks in_ what is loose _straight in front_ of it")
            .pointAt(mouth).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        PressureScenes.needle(scene, tank, 10);
        scene.world().modifyBlockEntity(regulator, VacuumRegulatorBlockEntity.class, be -> be.set(3));
        scene.world().showSection(util.select().fromTo(line, tank), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(90)
            .text("It runs on _vacuum_ alone, from a tank or a line _at its sides_")
            .colored(PonderPalette.INPUT).pointAt(util.vector().topOf(line)).placeNearTarget().attachKeyFrame();
        pull(scene, regulator, 0, 3, 1, intake);
        scene.effects().emitParticles(mouth, dust(), 0.8f, 800);
        scene.idle(80);

        List<ElementLink<EntityElement>> items = new ArrayList<>();
        List<ItemStack> stacks = List.of(new ItemStack(Items.WHEAT), new ItemStack(Items.IRON_INGOT), new ItemStack(AllItems.ANDESITE_ALLOY));
        for (int i = 0; i < stacks.size(); i++) {
            items.add(scene.world().createItemEntity(util.vector().of(3.7 - 0.6 * i, 2.4, 4.4 + 0.1 * i), Vec3.ZERO, stacks.get(i)));
            scene.idle(4);
        }
        ItemStack carrot = new ItemStack(Items.CARROT);
        ElementLink<EntityElement> beside = scene.world().createItemEntity(util.vector().of(3.6, 2.4, 3.3), Vec3.ZERO, carrot);
        scene.idle(12);
        scene.overlay().showText(110)
            .text("What it swallows comes out _at its back_: on a belt, in a chest, or in the open air")
            .colored(PonderPalette.OUTPUT).pointAt(util.vector().topOf(belt)).attachKeyFrame();
        for (int i = 0; i < stacks.size(); i++) {
            draw(scene, items.get(i), util.vector().of(5.1, 1.35, 4.5), FLIES);
            scene.world().modifyEntity(items.get(i), Entity::discard);
            gulp(scene, intake);
            scene.world().createItemOnBelt(belt, Direction.WEST, stacks.get(i));
        }
        scene.idle(65);
        scene.world().removeItemsFromBelt(beltEnd);

        List<BlockPos> before = List.of(util.grid().at(2, 1, 4), util.grid().at(1, 1, 4)), aside = List.of(util.grid().at(2, 1, 3), util.grid().at(1, 1, 3));
        List<ElementLink<WorldSectionElement>> leaves = new ArrayList<>();
        for (List<BlockPos> row : List.of(before, aside))
            for (BlockPos leaf : row)
                leaves.add(scene.world().showIndependentSection(util.select().position(leaf), Direction.DOWN));
        scene.world().showSection(util.select().fromTo(1, 1, 5, 2, 2, 5).add(util.select().fromTo(1, 2, 3, 2, 2, 3)), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showFilterSlotInput(wheel, Direction.UP, 60);
        scene.overlay().showControls(wheel, Pointing.DOWN, 40).rightClick();
        scene.idle(7);
        scene.overlay().showText(130)
            .text("Each _VU_ reaches _one block_ farther and moves _heavier_ things. _4 VU_ tear leaves loose...")
            .pointAt(util.vector().topOf(before.getFirst())).attachKeyFrame();
        pull(scene, regulator, 3, 4, 2, intake);
        scene.overlay().showOutline(PonderPalette.GREEN, intake, util.select().fromTo(1, 1, 4, 4, 1, 4), 90);
        scene.idle(45);
        List<ItemStack> drops = List.of(new ItemStack(Items.STICK), new ItemStack(Items.OAK_SAPLING));
        for (int i = 0; i < before.size(); i++) {
            tear(scene, leaves.get(i), before.get(i), intake);
            scene.world().createItemOnBelt(belt, Direction.WEST, drops.get(i));
        }
        scene.idle(60);
        scene.overlay().showText(80)
            .text("..._6_ drag monsters off, and _8_ move players and sand")
            .pointAt(mouth).attachKeyFrame();
        ElementLink<EntityElement> zombie = scene.world().createEntity(level -> {
            LivingEntity mob = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.LOAD);
            mob.snapTo(0.5, 1, 4.5, 90, 0);
            mob.yHeadRot = mob.yHeadRotO = mob.yBodyRot = mob.yBodyRotO = 90;
            return mob;
        });
        scene.idle(15);
        pull(scene, regulator, 4, 6, 3, intake);
        scene.world().removeItemsFromBelt(beltEnd);
        scene.idle(5);
        draw(scene, zombie, util.vector().of(4.7, 1, 4.5), DRAGS);
        // Its legs go on as fast as it moves in a tick: it wants away
        scene.world().modifyEntity(zombie, mob -> mob.xo = mob.getX() + 0.12);
        scene.idle(10);
        scene.overlay().showText(100)
            .text("Mobs are _held at the mouth_, never swallowed. What happens to them there is _up to you_")
            .colored(PonderPalette.GREEN).pointAt(util.vector().of(4.7, 2.4, 4.5)).attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().position(lever), Direction.DOWN);
        scene.idle(15);
        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.world().modifyBlock(intake, state -> state.setValue(IntakeBlock.POWERED, true).setValue(Frost.LEVEL, 0), false);
        scene.effects().indicateRedstone(lever);
        scene.overlay().showText(80)
            .text("A _redstone signal_ slams it shut, and it !lets go!")
            .colored(PonderPalette.RED).pointAt(util.vector().centerOf(lever)).attachKeyFrame();
        scene.idle(10);
        draw(scene, zombie, util.vector().of(0.4, 1, 4.5), DRAGS);
        scene.world().modifyEntity(zombie, Entity::discard);
        scene.idle(35);

        scene.world().toggleRedstonePower(util.select().position(lever));
        scene.world().modifyBlock(intake, state -> state.setValue(IntakeBlock.POWERED, false), false);
        scene.world().setBlock(second, PressureMachines.INTAKE.defaultBlockState().setValue(IntakeBlock.FACING, Direction.WEST), false);
        scene.world().showSection(util.select().position(second), Direction.DOWN);
        scene.idle(15);
        // By the sides of a mouth that faces up: south and north of one that faces west
        scene.world().modifyBlock(second, state -> state.setValue(IntakeBlock.JOINS.get(Direction.WEST), true), false);
        scene.world().modifyBlock(intake, state -> state.setValue(IntakeBlock.JOINS.get(Direction.EAST), true), false);
        scene.idle(2);
        pull(scene, regulator, 6, 6, 3, second, intake);
        scene.overlay().showText(90)
            .text("Side by side, Intakes join into _one wide mouth_. _One line_ and _one output_ are enough for all")
            .pointAt(util.vector().of(5, 1.5, 4)).placeNearTarget().attachKeyFrame();
        scene.idle(20);
        draw(scene, beside, util.vector().of(5.1, 1.35, 3.5), FLIES);
        scene.world().modifyEntity(beside, Entity::discard);
        gulp(scene, second);
        for (int i = 0; i < aside.size(); i++)
            tear(scene, leaves.get(before.size() + i), aside.get(i), second);
        scene.idle(50);
        scene.markAsFinished();
    }

    /** Fills the blocks of one mouth, so that it pulls that hard. */
    static void fill(CreateSceneBuilder scene, float vu, BlockPos... mouth) {
        for (BlockPos pos : mouth)
            scene.world().modifyBlockEntity(pos, IntakeBlockEntity.class, be -> {
                be.held().clear();
                if (be.leads() == be)
                    be.held().add(Held.BOTTOM, vu * be.size());
            });
    }

    /** Turns the regulator from one VU to another. The mouth follows, and frosts over. */
    private static void pull(CreateSceneBuilder scene, BlockPos regulator, int from, int to, int frost, BlockPos... mouth) {
        scene.world().modifyBlockEntity(regulator, VacuumRegulatorBlockEntity.class, be -> be.set(to));
        for (int vu = Math.min(from + 1, to); vu <= to; vu++) {
            int now = vu;
            PressureScenes.tell(scene, regulator, nbt -> nbt.putFloat("Out", now));
            fill(scene, vu, mouth);
            scene.idle(5);
        }
        for (BlockPos pos : mouth)
            scene.world().modifyBlock(pos, state -> state.setValue(Frost.LEVEL, frost), false);
    }

    /** Moves something there from where it is, faster and faster, and waits until it is there. */
    private static void draw(CreateSceneBuilder scene, ElementLink<EntityElement> what, Vec3 to, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            double left = 1 - Mth.square(tick / (double) ticks), leftThen = 1 - Mth.square((tick + 1) / (double) ticks);
            scene.world().modifyEntity(what, entity -> {
                entity.setOldPosAndRot();
                entity.setNoGravity(true);
                entity.setDeltaMovement(Vec3.ZERO);
                entity.setPos(entity.position().lerp(to, 1 - leftThen / left));
            });
            scene.idle(1);
        }
    }

    /** Tears a leaf loose that is in line with the mouth, and waits until it is in. */
    private static void tear(CreateSceneBuilder scene, ElementLink<WorldSectionElement> section, BlockPos leaf, BlockPos mouth) {
        double far = mouth.getX() - 0.9 - leaf.getX();
        int ticks = (int) (far * LEAF);
        scene.world().moveSection(section, new Vec3(far, 0, 0), ticks);
        scene.idle(ticks);
        scene.world().hideIndependentSection(section, Direction.EAST);
        gulp(scene, mouth);
    }

    /** Its flaps flinch. */
    private static void gulp(CreateSceneBuilder scene, BlockPos intake) {
        PressureScenes.tell(scene, intake, nbt -> nbt.putInt("Gulps", nbt.getIntOr("Gulps", 0) + 1));
    }

    /** Dust that goes into a mouth that faces west, as in the world. */
    private static ParticleEmitter dust() {
        return (level, x, y, z) -> {
            RandomSource random = level.getRandom();
            double far = 1 + 3 * random.nextDouble();
            int shade = 158 + random.nextInt(77);
            level.addParticle(ColorParticleOption.create(DepthsParticles.DRAWN_IN, ARGB.color(shade, shade, shade)), x, y, z,
                -far, (random.nextDouble() - 0.5) * 0.8, (random.nextDouble() - 0.5) * 0.8);
        };
    }
}
