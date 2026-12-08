package io.github.soryyyn.sticky.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.logistics.depot.DepotBlockEntity;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Ponder scenes of the honey things: Bulk Waxing and Honey Grease. */
final class HoneyScenes {
    private HoneyScenes() {
    }

    /**
     * bulk_waxing: a depot (1, 1, 2), a honeycomb block (2, 1, 2), an encased fan (3, 1, 2) facing west and a creative
     * motor (4, 1, 2) driving it.
     */
    static void bulkWaxing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("bulk_waxing", "Bulk Waxing");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos depot = util.grid().at(1, 1, 2);
        BlockPos comb = util.grid().at(2, 1, 2);
        Selection fan = util.select().fromTo(3, 1, 2, 4, 1, 2);
        // the schematic was saved turning: still until the scene starts it
        scene.world().setKineticSpeed(fan, 0);
        scene.world().showSection(fan, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().position(depot), Direction.DOWN);
        scene.idle(10);
        scene.world().setKineticSpeed(fan, 64);
        scene.idle(20);
        scene.world().showSection(util.select().position(comb), Direction.DOWN);
        scene.idle(15);

        scene.overlay().showText(90)
            .text("An Encased Fan blowing through a Honeycomb Block waxes what it blows on: the air goes through the comb's cells")
            .pointAt(util.vector().topOf(comb))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(100);

        scene.world().createItemOnBeltLike(depot, Direction.EAST, new ItemStack(item("copper_block")));
        scene.idle(40);
        swap(scene, util, depot, new ItemStack(item("waxed_copper_block")));
        scene.overlay().showText(90)
            .text("Copper blocks, Create's copper shingles and tiles, and everything else honeycomb can wax turn into their waxed version")
            .pointAt(util.vector().topOf(depot))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(100);

        swap(scene, util, depot, new ItemStack(Items.STRING, 4));
        scene.idle(40);
        swap(scene, util, depot, new ItemStack(Items.CANDLE, 4));
        scene.overlay().showText(80)
            .text("String turns into candles")
            .pointAt(util.vector().topOf(depot))
            .placeNearTarget();
        scene.idle(90);
        scene.overlay().showText(80)
            .text("Mobs caught in the air stream get sticky and slow down")
            .independent(40);
        scene.idle(90);
        scene.markAsFinished();
    }

    /** Copper blocks are a weathering collection in code, so by id. */
    private static net.minecraft.world.item.Item item(String id) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id));
    }

    private static void swap(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos depot, ItemStack to) {
        scene.world().modifyBlockEntity(depot, DepotBlockEntity.class,
            be -> be.setHeldItem(new TransportedItemStack(to.copy())));
        scene.effects().emitParticles(util.vector().topOf(depot),
            scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.WAX_ON, Vec3.ZERO), 3, 3);
    }

    /** honey_grease: a creative motor (2, 1, 2) facing up, driving a millstone (2, 2, 2). */
    static void grease(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("honey_grease", "Greasing machines with Honey Grease");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos machine = util.grid().at(2, 2, 2);
        Selection kinetics = util.select().fromTo(2, 1, 2, 2, 2, 2);
        scene.world().setKineticSpeed(kinetics, 0);
        scene.world().showSection(kinetics, Direction.DOWN);
        scene.idle(10);
        scene.world().setKineticSpeed(kinetics, 32);
        scene.idle(20);

        Vec3 side = util.vector().blockSurface(machine, Direction.WEST);
        scene.overlay().showControls(side, Pointing.LEFT, 40).rightClick().whileSneaking()
            .withItem(new ItemStack(StickyItems.HONEY_GREASE));
        scene.idle(10);
        scene.overlay().showText(90)
            .text("Use Honey Grease on a machine (sneak if the machine takes items from your hand)")
            .pointAt(side)
            .placeNearTarget()
            .attachKeyFrame();
        drip(scene, util, machine, 90);
        scene.overlay().showText(90)
            .text("It needs a quarter less stress until it has turned 10,000 times, and drips honey meanwhile")
            .pointAt(util.vector().topOf(machine))
            .placeNearTarget();
        drip(scene, util, machine, 100);
        scene.overlay().showText(90)
            .text("A tube holds 5 coats. A machine takes a new coat once less than a quarter is left; goggles show how much")
            .independent(40)
            .attachKeyFrame();
        drip(scene, util, machine, 100);
        scene.overlay().showText(90)
            .text("Fill an empty tube with 250 mB of honey in a spout, or craft it with a honey bottle")
            .independent(40);
        drip(scene, util, machine, 100);
        scene.overlay().showText(90)
            .text("A Mechanical Arm greases too: give it the tube from a chest and the machines as its outputs")
            .independent(40);
        drip(scene, util, machine, 100);
        scene.markAsFinished();
    }

    /** Honey dripping off a greased machine for {@code ticks}. */
    private static void drip(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos machine, int ticks) {
        for (int t = 0; t < ticks; t += 20) {
            scene.effects().emitParticles(util.vector().of(machine.getX() + 0.5, machine.getY() + 0.1,
                    machine.getZ() + 0.5),
                scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.DRIPPING_HONEY, Vec3.ZERO), 1, 1);
            scene.idle(20);
        }
    }
}
