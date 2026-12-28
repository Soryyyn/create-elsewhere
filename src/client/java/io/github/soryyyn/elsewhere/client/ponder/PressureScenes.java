package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.ParticleEmitter;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.element.ElementLink;
import com.zurrtum.create.client.ponder.api.element.WorldSectionElement;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlock;
import io.github.soryyyn.elsewhere.depths.pressure.VacuumTankBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.PressureHolder;
import io.github.soryyyn.elsewhere.depths.pressure.Frost;
import io.github.soryyyn.elsewhere.depths.pressure.VoidLungBlock;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CrystallizationChamberBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.depths.pressure.machine.Seed;
import io.github.soryyyn.elsewhere.registry.DepthsItems;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * The Ponder scenes of negative pressure: the Void Lung, the tank, the Atmospheric Engine, the
 * Condenser and the Crystallization Chamber. Ponder's world is neither the End nor a server, so nothing fills or flows by
 * itself here: the scenes set the gauges ({@code DIAL}) and the rest by hand, as the real blocks would show them.
 */
final class PressureScenes {
    private static final int SPEED = 64;

    private PressureScenes() {
    }

    /**
     * void_lung: the thin north edge of an End island, its top at y 14. Over the edge a Rope Pulley at (3, 15, 1), its shaft
     * along x, with a Void Lung hanging under it at (3, 14, 1). A cogwheel at (2, 15, 1) turns the pulley; as in Create's
     * scenes the power comes out of the ground, from a large cogwheel sunk into the island at (2, 14, 2).
     */
    static void lung(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("void_lung", "Filling a Void Lung");
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.72f);
        scene.setSceneOffsetY(-8.3f);
        scene.removeShadow();
        BlockPos pulley = util.grid().at(3, 15, 1), lung = util.grid().at(3, 14, 1);
        Selection drive = util.select().position(2, 15, 1).add(util.select().position(2, 14, 2)),
            pulleyAt = util.select().position(pulley), lungAt = util.select().position(lung);
        Selection island = util.select().fromTo(0, 12, 1, 6, 15, 4).substract(drive).substract(pulleyAt).substract(lungAt);

        scene.world().showSection(island, Direction.UP);
        scene.idle(10);
        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(pulleyAt, Direction.DOWN);
        ElementLink<WorldSectionElement> hanging = scene.world().showIndependentSection(lungAt, Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(100)
            .text("A *Void Lung* fills with _vacuum_ in the void. Hang it from a *Rope Pulley*")
            .pointAt(util.vector().blockSurface(lung, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.overlay().showText(60)
            .text("Let it down into the _void_ under the island")
            .pointAt(util.vector().blockSurface(pulley, Direction.WEST)).placeNearTarget().attachKeyFrame();
        lower(scene, util, hanging, pulley, 3, 40);
        scene.idle(15);
        BlockPos shallow = lung.below(3);
        scene.overlay().showText(80)
            .text("There the void slowly _fills it_. Its gauge shows _how full_ it is")
            .pointAt(util.vector().blockSurface(shallow, Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.effects().emitParticles(util.vector().centerOf(shallow), drawnIn(), 2, 80);
        for (int full = 1; full <= 4; full++) {
            scene.idle(20);
            needle(scene, lung, full);
        }
        scene.idle(10);
        scene.overlay().showText(80)
            .text("The _depth_ sets how strong its vacuum is: _1_ just under the islands")
            .pointAt(util.vector().blockSurface(shallow, Direction.WEST)).placeNearTarget();
        scene.idle(90);

        scene.overlay().showControls(util.vector().blockSurface(pulley, Direction.DOWN), Pointing.UP, 50).rightClick()
            .withItem(new ItemStack(DepthsItems.LITTORITE_CABLE));
        scene.idle(7);
        scene.overlay().showText(90)
            .text("A Rope Pulley reaches no deeper. With a *cable* it goes further down")
            .pointAt(util.vector().blockSurface(pulley, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        lower(scene, util, hanging, pulley, 2, 30);
        // What it holds shrinks as it gets stronger
        needle(scene, lung, 2);
        BlockPos deep = lung.below(5);
        scene.overlay().showText(100)
            .text("The deeper it hangs, the _stronger its vacuum_: _10_ at the bottom")
            .pointAt(util.vector().blockSurface(deep, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.effects().emitParticles(util.vector().centerOf(deep), drawnIn(), 3, 60);
        for (int full = 3; full <= 10; full++) {
            scene.idle(12);
            needle(scene, lung, full);
        }
        scene.idle(14);

        scene.world().modifyBlock(lung, state -> state.setValue(VoidLungBlock.STRAINED, true), false);
        scene.effects().emitParticles(util.vector().centerOf(deep), snow(0.4), 1, 100);
        scene.overlay().showOutlineWithText(util.select().position(deep), 110)
            .text("Down there it _strains_. Once its needle is in the red, !pull it up! or it implodes")
            .colored(PonderPalette.RED).pointAt(util.vector().blockSurface(deep, Direction.WEST)).placeNearTarget()
            .attachKeyFrame();
        scene.idle(120);

        lower(scene, util, hanging, pulley, -5, 60);
        scene.idle(10);
        scene.world().modifyBlock(lung, state -> state.setValue(VoidLungBlock.STRAINED, false), false);
        scene.overlay().showText(100)
            .text("Back up, it _keeps its vacuum_. Mined, it keeps it too, so you can carry it home")
            .pointAt(util.vector().blockSurface(lung, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(110);
        scene.markAsFinished();
    }

    /** Lets the lung down so many blocks, or pulls it up for a negative distance, and stops the pulley again. */
    private static void lower(CreateSceneBuilder scene, SceneBuildingUtil util, ElementLink<WorldSectionElement> hanging,
        BlockPos pulley, int blocks, int ticks) {
        float speed = blocks > 0 ? SPEED : -SPEED;
        scene.world().setKineticSpeed(util.select().fromTo(2, 15, 1, 3, 15, 1), speed);
        scene.world().setKineticSpeed(util.select().position(2, 14, 2), -speed / 2);
        scene.world().movePulley(pulley, blocks, ticks);
        scene.world().moveSection(hanging, util.vector().of(0, -blocks, 0), ticks);
        scene.idle(ticks);
        scene.world().setKineticSpeed(util.select().fromTo(2, 15, 1, 3, 15, 1), 0);
        scene.world().setKineticSpeed(util.select().position(2, 14, 2), 0);
    }

    /**
     * vacuum_tank: four Void Lungs, two stacked at (5, 1, 2) and two at (6, 1, 3), joined by the pipes at (5, 1, 3)
     * and (5, 2, 3) to a pump at (4, 1, 3) that faces west and fills the tank at (2, 1, 3) through a pipe at (3, 1, 3). An Atmospheric Engine at (1, 1, 3)
     * runs on the tank, its shaft at (0, 1, 3). As in Create's scenes
     * the pump's power comes out of the ground behind the plate: a large cogwheel sunk in at (4, 0, 7) turns the cogwheels from (4, 1, 6) to
     * (4, 1, 4). At the end a second one, not in the schematic, is stacked at (2, 2, 3) and the two become one.
     */
    static void tank(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("vacuum_tank", "Storing vacuum");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos tank = util.grid().at(2, 1, 3), pump = util.grid().at(4, 1, 3), engine = util.grid().at(1, 1, 3);
        List<BlockPos> lungs = List.of(util.grid().at(5, 1, 2), util.grid().at(6, 1, 3), util.grid().at(5, 2, 2),
            util.grid().at(6, 2, 3));
        BlockPos[] cold = {util.grid().at(5, 1, 3), util.grid().at(5, 2, 3), util.grid().at(3, 1, 3), pump}, emptied = {cold[0], cold[1]};

        scene.world().showSection(util.select().position(tank), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(90)
            .text("A *Vacuum Tank* stores vacuum. It _never fills by itself_")
            .pointAt(util.vector().blockSurface(tank, Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        for (BlockPos lung : lungs)
            needle(scene, lung, 10);
        scene.world().showSection(util.select().fromTo(5, 1, 2, 5, 2, 2).add(util.select().fromTo(6, 1, 3, 6, 2, 3)),
            Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(5, 1, 3, 5, 2, 3).add(util.select().fromTo(3, 1, 3, 4, 1, 3)),
            Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(4, 0, 7), Direction.UP);
        scene.world().showSection(util.select().fromTo(4, 1, 4, 4, 1, 6), Direction.DOWN);
        scene.idle(15);
        turnPump(scene, util, pump, 3, SPEED);
        frost(scene, util, 10, 130, cold);
        scene.overlay().showText(110)
            .text("Pump lungs into it. It holds as much as _8 lungs_")
            .colored(PonderPalette.INPUT).pointAt(util.vector().topOf(pump)).placeNearTarget().attachKeyFrame();
        int held = 0;
        for (BlockPos lung : lungs)
            for (int left = 9; left >= 0; left--) {
                scene.idle(3);
                held++;
                needle(scene, lung, left);
                needle(scene, tank, dial(held, 1));
            }
        scene.idle(10);
        frost(scene, util, 0, 0, emptied);

        scene.overlay().showText(100)
            .text("Four fill it _halfway_, and its vacuum is _as strong_ as it was in the lungs")
            .pointAt(util.vector().blockSurface(tank, Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(110);
        scene.overlay().showText(100)
            .text("It holds only _one strength_ at a time. Another goes in once it is _empty_")
            .pointAt(util.vector().blockSurface(tank, Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().fromTo(0, 1, 3, 1, 1, 3), Direction.EAST);
        scene.idle(15);
        scene.world().setKineticSpeed(util.select().fromTo(0, 1, 3, 1, 1, 3), SPEED);
        scene.overlay().showText(100)
            .text("*Atmospheric Engines* on its sides run on it. Mined, it _keeps what it holds_")
            .colored(PonderPalette.OUTPUT).pointAt(util.vector().topOf(engine)).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        BlockPos stacked = tank.above();
        scene.world().setBlock(stacked, PressureBlocks.VACUUM_TANK.defaultBlockState().setValue(VacuumTankBlock.DIAL, dial(held, 2)), false);
        needle(scene, tank, dial(held, 2));
        scene.world().showSection(util.select().position(stacked), Direction.DOWN);
        scene.idle(15);
        scene.world().modifyBlock(tank, state -> state.setValue(VacuumTankBlock.TOP, false), false);
        scene.world().modifyBlock(stacked, state -> state.setValue(VacuumTankBlock.BOTTOM, false), false);
        scene.world().modifyBlockEntityNBT(util.select().position(tank), VacuumTankBlockEntity.class, nbt -> nbt.putInt("Height", 2));
        scene.overlay().showText(100)
            .text("Put together, they make _one bigger tank_. It holds more, but its vacuum gets _no stronger_")
            .pointAt(util.vector().blockSurface(stacked, Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(110);
        scene.markAsFinished();
    }

    /**
     * atmospheric_engine: a Void Lung at (3, 1, 3), its output to the east and its gauge to the west. An Atmospheric Engine at
     * its output at (4, 1, 3) faces east, its shaft running to (6, 1, 3); a second one, for the tank that takes the lung's
     * place, on the west side at (2, 1, 3) faces west, its shaft running to (0, 1, 3).
     */
    static void engine(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("atmospheric_engine", "Running an Atmospheric Engine");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos holder = util.grid().at(3, 1, 3), engine = util.grid().at(4, 1, 3);
        Selection first = util.select().fromTo(4, 1, 3, 6, 1, 3), second = util.select().fromTo(0, 1, 3, 2, 1, 3);
        Vec3 gauge = util.vector().blockSurface(holder, Direction.WEST);
        needle(scene, holder, 10);

        scene.world().showSection(util.select().position(holder), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(engine), Direction.WEST);
        scene.idle(20);
        scene.overlay().showText(100)
            .text("An *Atmospheric Engine* runs on the lung, tank or condenser _at its back_. !No lines!")
            .pointAt(gauge).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().showSection(util.select().fromTo(5, 1, 3, 6, 1, 3), Direction.WEST);
        scene.idle(15);
        scene.world().setKineticSpeed(first, SPEED);
        scene.overlay().showText(90)
            .text("Air rushing into the vacuum drives its piston. Its shaft turns at _64 RPM_")
            .colored(PonderPalette.OUTPUT).pointAt(gauge).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(90)
            .text("The _stronger_ the vacuum, the stronger the engine. At strength 1 it gives _1024 SU_")
            .pointAt(gauge).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().setBlock(holder, PressureBlocks.VOID_LUNG.defaultBlockState()
            .setValue(VoidLungBlock.FACING, Direction.EAST).setValue(VoidLungBlock.DIAL, 10), true);
        scene.idle(15);
        scene.overlay().showText(90)
            .text("A lung from the bottom of the void, at strength _10_, gives _10240 SU_")
            .pointAt(gauge).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(110)
            .text("It stays _just as strong_ until the lung is _empty_, after _5 minutes_")
            .pointAt(gauge).placeNearTarget().attachKeyFrame();
        for (int left = 9; left >= 8; left--) {
            scene.idle(45);
            needle(scene, holder, left);
        }
        scene.idle(30);

        scene.world().setBlock(holder, PressureBlocks.VACUUM_TANK.defaultBlockState()
            .setValue(VacuumTankBlock.DIAL, 10), true);
        scene.idle(10);
        scene.world().showSection(second, Direction.EAST);
        scene.idle(15);
        scene.world().setKineticSpeed(second, SPEED);
        scene.overlay().showText(100)
            .text("Several engines can share one *Vacuum Tank*. Full, it runs one for _40 minutes_")
            .pointAt(util.vector().topOf(holder)).placeNearTarget().attachKeyFrame();
        scene.idle(110);
        scene.markAsFinished();
    }

    /**
     * condenser: a Condenser at (2, 2, 2) on a smouldering Blaze Burner. An Atmospheric Engine at its west side,
     * at (1, 2, 2) on a block of industrial iron, faces west, its shaft at (0, 2, 2).
     */
    static void condenser(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("condenser", "Making vacuum at home");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos burner = util.grid().at(2, 1, 2), condenser = util.grid().at(2, 2, 2), engine = util.grid().at(1, 2, 2);
        Vec3 front = util.vector().blockSurface(condenser, Direction.NORTH);
        ItemStack potion = PotionContents.createItemStack(Items.POTION, Potions.SLOW_FALLING);

        scene.world().showSection(util.select().position(burner), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(condenser), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(90)
            .text("A *Condenser* makes vacuum _without diving_, from *Potions of Slow Falling*")
            .pointAt(front).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showControls(util.vector().blockSurface(burner, Direction.NORTH), Pointing.RIGHT, 40).rightClick()
            .withItem(new ItemStack(Items.OAK_LOG));
        scene.idle(7);
        scene.world().modifyBlock(burner, state -> state.setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED), false);
        scene.overlay().showText(70)
            .text("It needs _heat_: put it on a lit *Blaze Burner*")
            .pointAt(util.vector().blockSurface(burner, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(condenser), Pointing.DOWN, 40).rightClick().withItem(potion);
        scene.idle(7);
        scene.world().modifyBlockEntity(condenser, CondenserBlockEntity.class, be -> be.addPotion(potion.copy()));
        scene.world().modifyBlockEntityNBT(util.select().position(condenser), CondenserBlockEntity.class,
            nbt -> nbt.putBoolean("Cooking", true));
        scene.overlay().showText(80)
            .text("Right-click it with the potion, or let a *hopper* or *funnel* put it in")
            .colored(PonderPalette.INPUT).pointAt(util.vector().topOf(condenser)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(110)
            .text("A potion cooks in _60 seconds_. Two _fill it_, always with vacuum of strength _1_")
            .pointAt(front).placeNearTarget().attachKeyFrame();
        scene.idle(110);
        scene.world().modifyBlockEntityNBT(util.select().position(condenser), CondenserBlockEntity.class,
            nbt -> nbt.putBoolean("Cooking", false));
        scene.idle(10);

        scene.overlay().showControls(util.vector().topOf(condenser), Pointing.DOWN, 40).rightClick();
        scene.idle(7);
        scene.world().modifyBlockEntity(condenser, CondenserBlockEntity.class, CondenserBlockEntity::takeBottles);
        scene.world().createItemEntity(util.vector().topOf(condenser).add(0, 0.2, 0), new Vec3(0, 0.25, -0.08),
            new ItemStack(Items.GLASS_BOTTLE, 2));
        scene.overlay().showText(80)
            .text("Take the empty bottles out with an _empty hand_, a *hopper* or a *funnel*")
            .colored(PonderPalette.OUTPUT).pointAt(util.vector().topOf(condenser)).placeNearTarget().attachKeyFrame();
        scene.idle(90);

        scene.world().showSection(util.select().fromTo(0, 1, 2, 1, 2, 2), Direction.EAST);
        scene.idle(15);
        Selection drive = util.select().fromTo(0, 2, 2, 1, 2, 2);
        scene.world().setKineticSpeed(drive, SPEED);
        scene.overlay().showText(100)
            .text("An *Atmospheric Engine* or a *pump* takes the vacuum out again")
            .colored(PonderPalette.OUTPUT).pointAt(util.vector().topOf(engine)).placeNearTarget().attachKeyFrame();
        scene.idle(110);
        scene.world().setKineticSpeed(drive, 0);
        scene.idle(20);
        scene.markAsFinished();
    }

    /**
     * crystallization_chamber: a pillar of three Crystallization Chambers from (2, 1, 2) up. A pump at (3, 1, 2) faces west and fills it
     * from the tank at (4, 1, 2). As in Create's scenes the pump's power comes out of the ground behind the plate:
     * a large cogwheel sunk in at (3, 0, 5) turns the cogwheels at (3, 1, 4) and (3, 1, 3).
     */
    static void chamber(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("crystallization_chamber", "Growing crystals");
        scene.configureBasePlate(0, 0, 5);
        scene.scaleSceneView(0.9f);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos bottom = util.grid().at(2, 1, 2), middle = bottom.above(), top = bottom.above(2),
            pump = util.grid().at(3, 1, 2), tank = util.grid().at(4, 1, 2);
        Seed seed = Seed.PELAGITE;

        for (int y = 0; y < 3; y++) {
            scene.world().showSection(util.select().position(bottom.above(y)), Direction.DOWN);
            scene.idle(5);
        }
        scene.idle(15);
        scene.overlay().showText(90)
            .text("A *Crystallization Chamber* grows crystals from their _dust_. Stack up to _5_ in a pillar")
            .pointAt(util.vector().blockSurface(middle, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.overlay().showControls(util.vector().topOf(top), Pointing.DOWN, 40).rightClick()
            .withItem(new ItemStack(Items.WATER_BUCKET));
        scene.idle(7);
        scene.overlay().showText(90)
            .text("Fill it with *water*, by bucket or through pipes. It is _not used up_")
            .colored(PonderPalette.INPUT).pointAt(util.vector().blockSurface(middle, Direction.WEST)).placeNearTarget().attachKeyFrame();
        for (int i = 0; i < 30; i++) {
            scene.world().modifyBlockEntity(bottom, CrystallizationChamberBlockEntity.class, be -> be.water().fill(100));
            scene.idle(2);
        }
        scene.idle(40);

        scene.overlay().showText(90)
            .text("Add _a dust for each layer_")
            .colored(PonderPalette.INPUT).pointAt(util.vector().topOf(top)).placeNearTarget().attachKeyFrame();
        scene.idle(10);
        ItemStack dust = new ItemStack(DepthsItems.PELAGITE_DUST, 3);
        scene.overlay().showControls(util.vector().topOf(top), Pointing.DOWN, 30).rightClick().withItem(dust);
        scene.idle(7);
        scene.world().modifyBlockEntity(bottom, CrystallizationChamberBlockEntity.class, be -> be.add(dust.copy()));
        scene.idle(80);

        needle(scene, tank, 10);
        scene.world().showSection(util.select().position(tank), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(pump), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(3, 0, 5), Direction.UP);
        scene.world().showSection(util.select().fromTo(3, 1, 3, 3, 1, 4), Direction.DOWN);
        scene.idle(15);
        turnPump(scene, util, pump, 2, SPEED);
        scene.overlay().showText(130)
            .text("Each dust needs vacuum of _its own strength_: Littorite 1, Pelagite 3, Umbrite 6, Hadalite 10")
            .pointAt(util.vector().blockSurface(middle, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(70);
        needle(scene, tank, 9);
        scene.idle(70);

        scene.world().modifyBlockEntityNBT(util.select().position(bottom), CrystallizationChamberBlockEntity.class, nbt -> {
            nbt.putString("Growing", seed.id());
            nbt.putInt("Layers", 3);
            nbt.putInt("Progress", 0);
        });
        scene.world().modifyBlockEntity(bottom, CrystallizationChamberBlockEntity.class,
            be -> be.hold().setItem(CrystallizationChamberBlockEntity.DUST, ItemStack.EMPTY));
        scene.overlay().showText(100)
            .text("Then the crystal _grows up the pillar_, a shard in every layer")
            .pointAt(util.vector().blockSurface(middle, Direction.WEST)).placeNearTarget().attachKeyFrame();
        for (int step = 1; step <= 40; step++) {
            int progress = step * CrystallizationChamberBlockEntity.CYCLE / 40;
            scene.idle(2);
            scene.world().modifyBlockEntityNBT(util.select().position(bottom), CrystallizationChamberBlockEntity.class,
                nbt -> nbt.putInt("Progress", progress));
        }
        scene.world().modifyBlockEntityNBT(util.select().position(bottom), CrystallizationChamberBlockEntity.class, nbt -> {
            nbt.remove("Growing");
            nbt.putInt("Progress", 0);
        });
        ItemStack shards = new ItemStack(DepthsItems.PELAGITE_SHARD, 3);
        scene.world().modifyBlockEntity(bottom, CrystallizationChamberBlockEntity.class,
            be -> be.hold().setItem(CrystallizationChamberBlockEntity.SHARDS, shards.copy()));
        turnPump(scene, util, pump, 2, 0);
        scene.idle(30);

        scene.overlay().showControls(util.vector().blockSurface(bottom, Direction.NORTH), Pointing.RIGHT, 40).rightClick();
        scene.idle(7);
        scene.world().modifyBlockEntity(bottom, CrystallizationChamberBlockEntity.class, CrystallizationChamberBlockEntity::takeShards);
        scene.world().createItemEntity(util.vector().blockSurface(bottom, Direction.NORTH), new Vec3(0, 0.2, -0.1),
            shards.copy());
        scene.overlay().showText(80)
            .text("Take the shards out with an _empty hand_, a *hopper* or a *funnel*")
            .colored(PonderPalette.OUTPUT).pointAt(util.vector().blockSurface(bottom, Direction.WEST)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.markAsFinished();
    }

    /** A pump with that many cogwheels behind it (south) and a large cogwheel sunk in the ground under the last one. */
    private static void turnPump(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pump, int cogs, float speed) {
        scene.world().setKineticSpeed(util.select().position(pump), speed);
        for (int i = 1; i <= cogs; i++)
            scene.world().setKineticSpeed(util.select().position(pump.south(i)), i % 2 == 0 ? speed : -speed);
        scene.world().setKineticSpeed(util.select().position(pump.offset(0, -1, cogs + 1)), cogs % 2 == 0 ? -speed / 2 : speed / 2);
    }

    /** Where a holder's gauge needle stands, 0 to 10, whichever holder it is. */
    static void needle(CreateSceneBuilder scene, BlockPos holder, int dial) {
        scene.world().modifyBlock(holder, state -> withDial(state, dial), false);
    }

    private static BlockState withDial(BlockState state, int dial) {
        return state.getBlock().getStateDefinition().getProperty("dial") instanceof IntegerProperty property
            ? state.setValue(property, dial) : state;
    }

    /** Where the needle of a tank of so many blocks stands with that in it. */
    private static int dial(int held, int blocks) {
        return PressureHolder.dial(held / (float) (blocks * VacuumTankBlockEntity.SIZE * PressureHolder.PER_SIZE));
    }

    /** Changes what the server would tell players about a block: a scene's own way loads only what is saved with the world. */
    static void tell(CreateSceneBuilder scene, BlockPos pos, Consumer<CompoundTag> change) {
        scene.world().modifyBlockEntity(pos, SmartBlockEntity.class, block -> {
            RegistryAccess registries = block.getLevel().registryAccess();
            CompoundTag told = block.getUpdateTag(registries);
            change.accept(told);
            block.readClient(TagValueInput.create(ProblemReporter.DISCARDING, registries, told));
        });
    }

    /** What it holds, told as the server does. None: nothing. */
    static void put(CreateSceneBuilder scene, CompoundTag told, String key, ItemStack stack) {
        told.store(key, ItemStack.OPTIONAL_CODEC, scene.world().getHolderLookupProvider().createSerializationContext(NbtOps.INSTANCE), stack);
    }

    /** Frosts the pipes and pump as vacuum of that strength does, 0 thaws them, and lets snow drift off them for so many ticks. */
    static void frost(CreateSceneBuilder scene, SceneBuildingUtil util, int strength, int ticks, BlockPos... cold) {
        for (BlockPos at : cold) {
            scene.world().modifyBlock(at, state -> state.setValue(Frost.LEVEL, Frost.of(strength)), false);
            if (ticks > 0)
                scene.effects().emitParticles(util.vector().centerOf(at), snow(0.3), 0.05f, ticks);
        }
    }

    private static ParticleEmitter snow(double spread) {
        return (level, x, y, z) -> {
            RandomSource random = level.getRandom();
            level.addParticle(DepthsParticles.SNOW, x + (random.nextDouble() - 0.5) * 2 * spread, y - 0.25,
                z + (random.nextDouble() - 0.5) * 2 * spread, 0, 0, 0);
        };
    }

    /** Specks of the void drawn into a filling lung, as in the world. */
    private static ParticleEmitter drawnIn() {
        return (level, x, y, z) -> {
            RandomSource random = level.getRandom();
            Vec3 from = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(1.2);
            level.addParticle(ParticleTypes.PORTAL, x, y, z, from.x, from.y - 0.5, from.z);
        };
    }
}
