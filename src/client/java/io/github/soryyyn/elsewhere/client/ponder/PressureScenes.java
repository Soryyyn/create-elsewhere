package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.ParticleEmitter;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock;
import com.zurrtum.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.pressure.VacuumTankBlock;
import io.github.soryyyn.elsewhere.pressure.VacuumTankBlockEntity;
import io.github.soryyyn.elsewhere.pressure.Frost;
import io.github.soryyyn.elsewhere.pressure.machine.CondenserBlockEntity;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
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
 * The Ponder scenes of vacuum: the tank, the Atmospheric Engine and the Condenser. Ponder's world is neither the End nor a server, so nothing fills or flows by
 * itself here: the scenes set the gauges ({@code DIAL}) and the rest by hand, as the real blocks would show them.
 */
final class PressureScenes {
    private static final int SPEED = 64;
    /** Where the needle of a tank stands that is half full, as good as. */
    private static final int HALF = 4;

    private PressureScenes() {
    }

    /**
     * vacuum_tank: a Condenser at (5, 2, 2) on a kindled Blaze Burner, joined by the pipes at (5, 2, 3) and (5, 1, 3) to a pump at
     * (4, 1, 3) that faces west and fills the tank at (2, 1, 3) through a pipe at (3, 1, 3). An Atmospheric Engine at (1, 1, 3)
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
        BlockPos tank = util.grid().at(2, 1, 3), pump = util.grid().at(4, 1, 3), engine = util.grid().at(1, 1, 3), condenser = util.grid().at(5, 2, 2);
        BlockPos[] cold = {util.grid().at(5, 1, 3), util.grid().at(5, 2, 3), util.grid().at(3, 1, 3), pump};
        ItemStack potion = PotionContents.createItemStack(Items.POTION, Potions.WIND_CHARGED);

        scene.world().showSection(util.select().position(tank), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showText(90)
            .text("A *Vacuum Tank* stores vacuum. It _never fills by itself_")
            .pointAt(util.vector().blockSurface(tank, Direction.NORTH)).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        scene.world().modifyBlockEntity(condenser, CondenserBlockEntity.class, be -> be.pour(potion));
        scene.world().showSection(util.select().fromTo(5, 1, 2, 5, 2, 2), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().fromTo(5, 1, 3, 5, 2, 3).add(util.select().fromTo(3, 1, 3, 4, 1, 3)),
            Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(4, 0, 7), Direction.UP);
        scene.world().showSection(util.select().fromTo(4, 1, 4, 4, 1, 6), Direction.DOWN);
        scene.idle(15);
        turnPump(scene, util, pump, 3, SPEED);
        frost(scene, util, 6, 130, cold);
        scene.overlay().showText(110)
            .text("*Pump* vacuum into it. It holds as much as _2 canisters_")
            .colored(PonderPalette.INPUT).pointAt(util.vector().topOf(pump)).placeNearTarget().attachKeyFrame();
        for (int filled = 1; filled <= HALF; filled++) {
            scene.idle(24);
            needle(scene, tank, filled);
        }
        scene.idle(10);

        scene.overlay().showText(100)
            .text("However full it is, its vacuum is _as strong_ as what was pumped in")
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
        scene.world().setBlock(stacked, PressureBlocks.VACUUM_TANK.defaultBlockState().setValue(VacuumTankBlock.DIAL, HALF / 2), false);
        needle(scene, tank, HALF / 2);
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
     * atmospheric_engine: a Vacuum Tank at (3, 1, 3). An Atmospheric Engine on its east side at (4, 1, 3) faces east, its shaft
     * running to (6, 1, 3); a second one on its west side at (2, 1, 3) faces west, its shaft running to (0, 1, 3).
     */
    static void engine(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("atmospheric_engine", "Running an Atmospheric Engine");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos holder = util.grid().at(3, 1, 3), engine = util.grid().at(4, 1, 3);
        Selection first = util.select().fromTo(4, 1, 3, 6, 1, 3), second = util.select().fromTo(0, 1, 3, 2, 1, 3);
        Vec3 gauge = util.vector().blockSurface(holder, Direction.NORTH);
        needle(scene, holder, 10);

        scene.world().showSection(util.select().position(holder), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(engine), Direction.WEST);
        scene.idle(20);
        scene.overlay().showText(100)
            .text("An *Atmospheric Engine* runs on the tank, condenser or rack _at its back_. !No lines!")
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

        scene.overlay().showText(90)
            .text("Vacuum from a *Void Tap*, at strength _10_, gives _10240 SU_")
            .pointAt(gauge).placeNearTarget().attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(110)
            .text("It stays _just as strong_ until the tank is _empty_, after _40 minutes_")
            .pointAt(gauge).placeNearTarget().attachKeyFrame();
        for (int left = 9; left >= 8; left--) {
            scene.idle(45);
            needle(scene, holder, left);
        }
        scene.idle(30);

        scene.world().showSection(second, Direction.EAST);
        scene.idle(15);
        scene.world().setKineticSpeed(second, SPEED);
        scene.overlay().showText(100)
            .text("Several engines can share one tank. Two empty it _twice as fast_")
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
            .text("A *Condenser* makes vacuum _at home_, from *water* and some *potions*")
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
        scene.world().modifyBlockEntity(condenser, CondenserBlockEntity.class, be -> be.pour(potion));
        scene.overlay().showText(80)
            .text("Pour it in from a *bucket* or a *bottle*, or let *pipes* bring it")
            .colored(PonderPalette.INPUT).pointAt(util.vector().topOf(condenser)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(110)
            .text("The liquid sets the strength: *water* _1_, *Slow Falling* _4_, *Wind Charging* _6_")
            .pointAt(front).placeNearTarget().attachKeyFrame();
        scene.idle(120);

        scene.overlay().showControls(util.vector().topOf(condenser), Pointing.DOWN, 40).rightClick();
        scene.idle(7);
        scene.world().modifyBlockEntity(condenser, CondenserBlockEntity.class, CondenserBlockEntity::takeBottles);
        scene.world().createItemEntity(util.vector().topOf(condenser).add(0, 0.2, 0), new Vec3(0, 0.25, -0.08),
            new ItemStack(Items.GLASS_BOTTLE, 2));
        scene.overlay().showText(80)
            .text("*Hoppers* and *funnels* can put bottles in. An _empty hand_ takes the empty ones out")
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
            level.addParticle(ElsewhereParticleTypes.SNOW, x + (random.nextDouble() - 0.5) * 2 * spread, y - 0.25,
                z + (random.nextDouble() - 0.5) * 2 * spread, 0, 0, 0);
        };
    }
}
