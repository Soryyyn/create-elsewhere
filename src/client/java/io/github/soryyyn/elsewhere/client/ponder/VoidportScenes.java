package io.github.soryyyn.elsewhere.client.ponder;

import com.zurrtum.create.catnip.math.Pointing;
import com.zurrtum.create.client.foundation.ponder.CreateSceneBuilder;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.box.PackageStyles;
import io.github.soryyyn.elsewhere.depths.pressure.Held;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.Act;
import io.github.soryyyn.elsewhere.depths.pressure.voidport.VoidportBlockEntity;
import io.github.soryyyn.elsewhere.registry.ElsewhereItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The Ponder scene of the Voidport. As in {@link PressureScenes}, what the server would do is done by hand here. */
final class VoidportScenes {
    private static final int SPEED = 32;
    private static final String NAME = "End Base";
    /** Ticks a package rides from the start of the belt into the tunnel, and from there to the end of the other belt. */
    private static final int RIDES = 42;

    private VoidportScenes() {
    }

    /**
     * voidport: two plates, x from 0 to 3 and, of End stone, from 5 to 8. On the first a belt from (0, 1, 2) to (3, 1, 2) that runs east with a
     * Voidport over it at (2, 2, 2), a line on its roof at (2, 3, 2), a pump behind that at (2, 3, 3) that faces north, and a tank three
     * blocks high from (2, 1, 4) up. Cogwheels from (3, 1, 3) to (3, 3, 3) turn the pump. As in Create's scenes the power comes out of the
     * ground behind the plate: a large cogwheel sunk in at (2, 0, 7) turns the cogwheel at (3, 1, 7) and the shafts from (3, 1, 6) to
     * (3, 1, 4). The same stands on the second plate, five blocks east, where the belt runs west.
     */
    static void sending(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("voidport", "Sending packages through the void");
        scene.configureBasePlate(0, -1, 9);
        scene.scaleSceneView(0.7f);
        scene.removeShadow();
        BlockPos sends = util.grid().at(2, 2, 2), gets = sends.east(5);
        Vec3 sendsSide = util.vector().blockSurface(sends, Direction.WEST), getsSide = util.vector().blockSurface(gets, Direction.WEST);
        ItemStack box = PackageStyles.getDefaultBox().copy(), matter = new ItemStack(ElsewhereItems.STABILIZED_MATTER);
        PackageItem.addAddress(box, NAME);

        scene.world().showSection(util.select().fromTo(0, 0, 0, 3, 0, 6), Direction.UP);
        scene.idle(10);
        belt(scene, util, 0);
        scene.idle(10);
        scene.world().showSection(util.select().position(sends), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(90)
            .text("A *Voidport* stands over a *belt* and sends *packages* to another Voidport")
            .pointAt(sendsSide).placeNearTarget().attachKeyFrame();
        scene.idle(100);

        feed(scene, util, 0);
        scene.idle(10);
        scene.overlay().showText(90)
            .text("It needs a full _10 VU_, from a *Vacuum Line* on its _roof_")
            .colored(PonderPalette.INPUT).pointAt(util.vector().blockSurface(sends.above(), Direction.WEST)).placeNearTarget().attachKeyFrame();
        fill(scene, util, sends);
        scene.idle(40);

        scene.world().showSection(util.select().fromTo(5, 0, 0, 8, 0, 6), Direction.UP);
        scene.idle(10);
        belt(scene, util, 5);
        scene.world().showSection(util.select().position(gets), Direction.DOWN);
        scene.idle(5);
        feed(scene, util, 5);
        scene.idle(10);
        scene.overlay().showText(110)
            .text("The other end needs the same. It can be _as far away as you like_, even in _another dimension_")
            .pointAt(getsSide).placeNearTarget().attachKeyFrame();
        fill(scene, util, gets);
        scene.idle(60);

        scene.overlay().showControls(util.vector().blockSurface(gets, Direction.NORTH), Pointing.RIGHT, 50).rightClick();
        scene.idle(7);
        PressureScenes.tell(scene, gets, nbt -> nbt.putString("Name", NAME));
        scene.overlay().showText(100)
            .text("Right-click it to give it a _name_. Packages with that _address_ come out there")
            .colored(PonderPalette.GREEN).pointAt(getsSide).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        load(scene, util, gets, matter);
        scene.overlay().showText(100)
            .text("Each package it gets uses up one *Stabilized Matter*. Its _window_ shows whether it has some")
            .colored(PonderPalette.INPUT).pointAt(getsSide).placeNearTarget().attachKeyFrame();
        scene.idle(110);

        scene.world().createItemOnBelt(util.grid().at(0, 1, 2), Direction.WEST, box);
        PressureScenes.tell(scene, sends, nbt -> nbt.putString("Stopped", NAME));
        scene.overlay().showText(80)
            .text("A package rides in, the doors _slam shut_, and it is _pulled apart_...")
            .pointAt(sendsSide).placeNearTarget().attachKeyFrame();
        scene.idle(RIDES);
        send(scene, util, sends, gets, box);
        scene.overlay().showText(80)
            .text("...and _built again_ at the other end")
            .colored(PonderPalette.OUTPUT).pointAt(getsSide).placeNearTarget().attachKeyFrame();
        arrive(scene, util, gets, box);
        scene.idle(50);

        scene.world().createItemOnBelt(util.grid().at(0, 1, 2), Direction.WEST, box);
        PressureScenes.tell(scene, sends, nbt -> nbt.putBoolean("Waits", true));
        scene.idle(20);
        scene.overlay().showText(110)
            .text("Without matter, or with less than _10 VU_ at either end, the next package _waits in front_")
            .colored(PonderPalette.RED).pointAt(util.vector().topOf(1, 1, 2)).placeNearTarget().attachKeyFrame();
        scene.idle(120);
        scene.world().removeItemsFromBelt(util.grid().at(5, 1, 2));

        load(scene, util, gets, matter);
        scene.idle(10);
        PressureScenes.tell(scene, sends, nbt -> nbt.putBoolean("Waits", false));
        scene.idle(20);
        scene.overlay().showText(100)
            .text("Voidports !never load chunks!, so both ends have to be _loaded_")
            .colored(PonderPalette.RED).pointAt(getsSide).placeNearTarget().attachKeyFrame();
        send(scene, util, sends, gets, box);
        arrive(scene, util, gets, box);
        scene.idle(50);
        scene.markAsFinished();
    }

    /** The belt of the plate that starts at that x, and what turns it. */
    private static void belt(CreateSceneBuilder scene, SceneBuildingUtil util, int x) {
        Selection belt = util.select().fromTo(x, 1, 2, x + 3, 1, 2), shafts = util.select().fromTo(x + 3, 1, 3, x + 3, 1, 7),
            large = util.select().position(x + 2, 0, 7);
        scene.world().showSection(large, Direction.UP);
        scene.world().showSection(shafts, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(belt, Direction.DOWN);
        int speed = speed(x);
        scene.world().setKineticSpeed(belt, speed);
        scene.world().setKineticSpeed(shafts, speed);
        scene.world().setKineticSpeed(large, -speed / 2f);
    }

    private static int speed(int x) {
        return x == 0 ? -SPEED : SPEED;
    }

    /** The tank, the pump and the line there, and the cogwheels that turn the pump. */
    private static void feed(CreateSceneBuilder scene, SceneBuildingUtil util, int x) {
        for (int y = 1; y <= 3; y++)
            PressureScenes.needle(scene, util.grid().at(x + 2, y, 4), 10);
        scene.world().showSection(util.select().fromTo(x + 2, 1, 4, x + 2, 3, 4), Direction.DOWN);
        scene.idle(5);
        Selection pump = util.select().position(x + 2, 3, 3);
        scene.world().showSection(util.select().fromTo(x + 3, 2, 3, x + 3, 3, 3), Direction.DOWN);
        scene.world().showSection(pump.add(util.select().position(x + 2, 3, 2)), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(x + 3, 3, 3), speed(x));
        scene.world().setKineticSpeed(util.select().position(x + 3, 2, 3), -speed(x));
        scene.world().setKineticSpeed(util.select().position(x + 2, 3, 3), -speed(x));
    }

    /** What it holds goes from nothing to 10 VU. */
    private static void fill(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos voidport) {
        BlockPos line = voidport.above(), pump = line.south();
        PressureScenes.frost(scene, util, true, 50, line, pump);
        for (int vu = 1; vu <= 10; vu++) {
            scene.idle(5);
            holds(scene, voidport, vu);
        }
        PressureScenes.frost(scene, util, false, 0, line, pump);
    }

    private static void holds(CreateSceneBuilder scene, BlockPos voidport, float vu) {
        scene.world().modifyBlockEntity(voidport, VoidportBlockEntity.class, be -> {
            be.held().clear();
            be.held().add(Held.BOTTOM, vu * VoidportBlockEntity.SIZE);
        });
    }

    private static void load(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos voidport, ItemStack matter) {
        scene.overlay().showControls(util.vector().blockSurface(voidport, Direction.NORTH), Pointing.RIGHT, 40).rightClick().withItem(matter);
        scene.idle(7);
        PressureScenes.tell(scene, voidport, nbt -> PressureScenes.put(scene, nbt, "Matter", matter));
    }

    /** From the package in the middle of the first tunnel until the doors of the second are shut. */
    private static void send(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos sends, BlockPos gets, ItemStack box) {
        scene.idle(RIDES / 3);
        begin(scene, sends, Act.SENDS, Act.STARTS);
        scene.idle(Act.SENDS.shut - 1 - Act.STARTS);
        scene.world().removeItemsFromBelt(sends.below());
        PressureScenes.tell(scene, sends, nbt -> PressureScenes.put(scene, nbt, "Inside", box));
        scene.idle(Act.GETS.falls - Act.SENDS.shut + 1);
        begin(scene, gets, Act.GETS, Act.GETS.falls);
        scene.idle(Act.SENDS.sucked - Act.GETS.falls);
        PressureScenes.tell(scene, sends, nbt -> PressureScenes.put(scene, nbt, "Inside", ItemStack.EMPTY));
        PressureScenes.tell(scene, gets, nbt -> {
            PressureScenes.put(scene, nbt, "Inside", box);
            PressureScenes.put(scene, nbt, "Matter", ItemStack.EMPTY);
        });
        scene.idle(Act.SENDS.ends - Act.SENDS.sucked);
        end(scene, sends);
    }

    /** From there until the package is on the second belt and the glow is out. */
    private static void arrive(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos gets, ItemStack box) {
        scene.idle(Act.GETS.out - Act.SENDS.ends);
        scene.world().modifyBlockEntity(gets.below(), BeltBlockEntity.class, piece -> {
            TransportedItemStack item = new TransportedItemStack(box.copy());
            item.angle = 180;
            item.sideOffset = item.prevSideOffset = 0;
            item.beltPosition = item.prevBeltPosition = piece.index + 0.5F;
            item.insertedAt = piece.index;
            piece.getControllerBE().getInventory().addItem(item);
        });
        scene.idle(1);
        PressureScenes.tell(scene, gets, nbt -> PressureScenes.put(scene, nbt, "Inside", ItemStack.EMPTY));
        scene.idle(Act.GETS.ends - Act.GETS.out);
        end(scene, gets);
    }

    private static void begin(CreateSceneBuilder scene, BlockPos voidport, Act act, int tick) {
        PressureScenes.tell(scene, voidport, nbt -> {
            nbt.store("Act", Act.CODEC, act);
            nbt.putInt("Tick", tick);
        });
    }

    private static void end(CreateSceneBuilder scene, BlockPos voidport) {
        PressureScenes.tell(scene, voidport, nbt -> {
            nbt.remove("Act");
            nbt.putInt("Tick", 0);
        });
    }
}
