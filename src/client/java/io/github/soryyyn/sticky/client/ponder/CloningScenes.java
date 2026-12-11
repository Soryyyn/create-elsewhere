package io.github.soryyyn.sticky.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.element.ElementLink;
import com.zurrtum.create.client.ponder.api.element.EntityElement;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import io.github.soryyyn.sticky.client.ooze.OozeLook;
import io.github.soryyyn.sticky.ooze.CloneSamples;
import io.github.soryyyn.sticky.ooze.Cloning;
import io.github.soryyyn.sticky.ooze.CloningChamberBlockEntity;
import io.github.soryyyn.sticky.ooze.CloningChamberBlockEntity.Status;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Ponder scene of cloning: sampling with the Ooze Syringe, and the Cloning Chamber growing ooze copies. */
final class CloningScenes {
    private CloningScenes() {
    }

    /**
     * cloning: a creative motor (2, 1, 2) facing up, the Cloning Chamber (2, 2, 2) on it and a fluid pipe (2, 3, 2) to
     * (2, 4, 2) coming down into its top.
     */
    static void cloning(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("cloning", "Cloning mobs with the Cloning Chamber");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos chamber = util.grid().at(2, 2, 2);
        Selection kinetics = util.select().fromTo(2, 1, 2, 2, 2, 2);
        Selection pipe = util.select().fromTo(2, 3, 2, 2, 4, 2);
        scene.world().setKineticSpeed(kinetics, 0);

        // sampling
        Vec3 cowAt = util.vector().of(1.2, 1, 3.4);
        ElementLink<EntityElement> cow = scene.world().createEntity(level -> cow(level, cowAt, false));
        scene.idle(15);
        Vec3 cowSide = cowAt.add(0, 1.1, 0);
        scene.overlay().showControls(cowSide, Pointing.DOWN, 40).rightClick()
            .withItem(new ItemStack(StickyItems.OOZE_SYRINGE));
        scene.idle(8);
        scene.effects().emitParticles(cowSide, scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.ITEM_SLIME,
            Vec3.ZERO), 6, 1);
        scene.overlay().showText(90)
            .text("Use an Ooze Syringe on a mob to take a sample. Each mob gives one")
            .pointAt(cowSide)
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(80)
            .text("A syringe holds 50 samples of one kind of mob. Bosses give none")
            .independent(40);
        scene.idle(90);
        scene.world().modifyEntity(cow, Entity::discard);
        scene.idle(10);

        // the chamber and its mob
        scene.world().showSection(kinetics, Direction.DOWN);
        scene.idle(20);
        Vec3 side = util.vector().blockSurface(chamber, Direction.WEST);
        scene.overlay().showControls(side, Pointing.LEFT, 40).rightClick().withItem(fullSyringe());
        scene.idle(10);
        chamber(scene, util, chamber, Status.NO_OOZE);
        scene.overlay().showText(80)
            .text("A full syringe sets the Cloning Chamber's mob")
            .pointAt(side)
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(90);

        // the ooze, poured in from the top
        scene.world().showSection(pipe, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(90)
            .text("Pipe Mysterious Ooze in from the top. A copy takes 250 mB")
            .pointAt(util.vector().topOf(chamber))
            .placeNearTarget()
            .attachKeyFrame();
        for (int i = 0; i < 8; i++) {
            scene.world().modifyBlockEntity(chamber, CloningChamberBlockEntity.class, be -> be.tank().fill(125));
            scene.idle(5);
        }
        scene.idle(60);
        scene.overlay().showText(80)
            .text("A mixer makes it from a slime ball, an experience nugget and water")
            .independent(40);
        scene.idle(90);

        // growing
        scene.world().setKineticSpeed(kinetics, 64);
        chamber(scene, util, chamber, Status.GROWING);
        scene.overlay().showText(90)
            .text("Turn it from below. The faster it turns, the sooner a copy grows")
            .pointAt(util.vector().blockSurface(chamber.below(), Direction.WEST))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(100);

        // bubbling, and a copy comes out
        chamber(scene, util, chamber, Status.BUBBLING);
        scene.overlay().showText(80)
            .text("When a copy is grown the ooze bubbles, and the copy climbs out nearby")
            .pointAt(util.vector().topOf(chamber))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(CloningChamberBlockEntity.BUBBLE_TICKS);
        scene.world().modifyBlockEntity(chamber, CloningChamberBlockEntity.class,
            be -> be.tank().drain(CloningChamberBlockEntity.COST_MB));
        chamber(scene, util, chamber, Status.GROWING);
        Vec3 copyAt = util.vector().of(3.4, 1, 1.4);
        scene.world().createEntity(level -> cow(level, copyAt, true));
        scene.effects().emitParticles(copyAt.add(0, 0.6, 0),
            scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.ITEM_SLIME, Vec3.ZERO), 8, 1);
        scene.idle(70);
        scene.overlay().showText(90)
            .text("Ooze copies drop half the loot and a quarter of the experience, and never breed or trade")
            .pointAt(copyAt.add(0, 1.2, 0))
            .placeNearTarget()
            .attachKeyFrame();
        scene.idle(100);
        scene.overlay().showText(80)
            .text("It waits while 6 copies are around it")
            .independent(40);
        scene.idle(90);
        scene.markAsFinished();
    }

    private static Cow cow(Level level, Vec3 at, boolean copy) {
        Cow cow = EntityTypes.COW.create(level, EntitySpawnReason.LOAD);
        cow.setPosRaw(at.x, at.y, at.z);
        cow.setYRot(cow.yRotO = 200);
        cow.setYHeadRot(200);
        cow.setYBodyRot(200);
        return copy ? OozeLook.force(cow) : cow;
    }

    private static ItemStack fullSyringe() {
        ItemStack syringe = new ItemStack(StickyItems.OOZE_SYRINGE);
        syringe.set(StickyDataComponents.CLONE_SAMPLES, new CloneSamples(EntityTypes.COW, Cloning.SAMPLES));
        return syringe;
    }

    /** Sets the chamber growing cows, doing {@code status}. */
    private static void chamber(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos chamber, Status status) {
        scene.world().modifyBlockEntityNBT(util.select().position(chamber), CloningChamberBlockEntity.class, nbt -> {
            nbt.putString("Mob", "minecraft:cow");
            nbt.putInt("Status", status.ordinal());
            nbt.putInt("Bubbling", status == Status.BUBBLING ? CloningChamberBlockEntity.BUBBLE_TICKS : 0);
        });
    }
}
