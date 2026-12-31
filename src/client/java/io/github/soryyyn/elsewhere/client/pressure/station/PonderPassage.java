package io.github.soryyyn.elsewhere.client.pressure.station;

import com.zurrtum.create.client.ponder.api.element.ElementLink;
import com.zurrtum.create.client.ponder.api.element.ParrotElement;
import com.zurrtum.create.client.ponder.api.element.WorldSectionElement;
import com.zurrtum.create.client.ponder.api.level.PonderLevel;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import com.zurrtum.create.client.ponder.foundation.PonderScene;
import com.zurrtum.create.client.ponder.foundation.instruction.TickingInstruction;
import io.github.soryyyn.elsewhere.client.mixin.ParticleEngineAccessor;
import io.github.soryyyn.elsewhere.client.mixin.PonderLevelAccessor;
import io.github.soryyyn.elsewhere.pressure.station.Step;
import io.github.soryyyn.elsewhere.pressure.station.UnstableStationBlockEntity;
import io.github.soryyyn.elsewhere.pressure.station.WagonPlace;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What {@link PassageView} shows of a train on its way, for a train of one wagon in a Ponder scene: there it is no entity but a part of the scene. */
public final class PonderPassage extends TickingInstruction {
    /** The ticks after which the train is gone, and after which it is at the other station. */
    public static final int GOES = PassageView.GOES, COMES = Step.LEAVES.ticks + PassageView.CLOSES_IN;
    private static final int FADES = 10;
    private final Selection wagon;
    private final ElementLink<WorldSectionElement> section;
    private final ElementLink<ParrotElement> driver;
    private final BlockPos from, to;
    private ClientLevel level;
    private Swarm.Air air;
    private Swarm around, ahead;

    /** @param wagon the blocks in {@code section}, at their place in the schematic */
    public PonderPassage(Selection wagon, ElementLink<WorldSectionElement> section, ElementLink<ParrotElement> driver, BlockPos from, BlockPos to) {
        super(false, COMES + FADES);
        this.wagon = wagon;
        this.section = section;
        this.driver = driver;
        this.from = from;
        this.to = to;
    }

    @Override
    protected void firstTick(PonderScene scene) {
        PonderLevel stage = scene.getLevel();
        ParticleEngine particles = ((PonderLevelAccessor) stage).createElsewhere$particleEngine();
        level = ((ParticleEngineAccessor) particles).createElsewhere$level();
        air = new Stage(particles);
        List<BlockPos> blocks = new ArrayList<>();
        wagon.forEach(pos -> {
            if (!stage.getBlockState(pos).isAir())
                blocks.add(pos.immutable());
        });
        AABB box = AABB.of(BoundingBox.encapsulatingPositions(blocks).orElseThrow());
        Vec3 stands = scene.resolve(section).getAnimatedOffset();
        around = new Swarm(place(box, stands), air);
        ahead = new Swarm(place(box, stands.add(over())), air);
        around.skin = ahead.skin = Skin.of(blocks, stage::getBlockState, stage);
    }

    private Vec3 over() {
        return Vec3.atLowerCornerOf(to.subtract(from));
    }

    private static WagonPlace place(AABB box, Vec3 offset) {
        return new WagonPlace(box, offset, new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, 1), Direction.Axis.X);
    }

    @Override
    public void tick(PonderScene scene) {
        super.tick(scene);
        int tick = totalTicks - remainingTicks;
        glow(scene, from, tick < GOES);
        glow(scene, to, tick < COMES);
        if (tick >= PassageView.LIFTS_FROM && tick <= PassageView.LIFTS_TO) {
            Swarm.lift(level, air, from, 1.5);
            Swarm.lift(level, air, to, 1);
        }
        if (tick < GOES)
            PassageView.gather(around, level, tick, 0, 1);
        if (tick < Step.LEAVES.ticks)
            ahead.await(level, PassageView.waiting(tick), 1);
        if (tick == GOES) {
            around.over = true;
            shows(scene, false);
        }
        if (tick == Step.LEAVES.ticks) {
            ahead.await(level, 1, 1);
            ahead.pulls = true;
        }
        if (tick == COMES) {
            ahead.comes = ahead.over = true;
            WorldSectionElement train = scene.resolve(section);
            train.setAnimatedOffset(train.getAnimatedOffset().add(over()), true);
            ParrotElement drives = scene.resolve(driver);
            drives.setPositionOffset(drives.getPositionOffset().add(over()), true);
            shows(scene, true);
        }
    }

    private void shows(PonderScene scene, boolean seen) {
        scene.resolve(section).setVisible(seen);
        scene.resolve(driver).setVisible(seen);
    }

    private static void glow(PonderScene scene, BlockPos at, boolean busy) {
        if (scene.getLevel().getBlockEntity(at) instanceof UnstableStationBlockEntity station)
            StationGlow.ponder(station, busy);
    }

    /** All of them, however few particles the player wants to see: they are what the scene is about. */
    private record Stage(ParticleEngine engine) implements Swarm.Air {
        @Override
        public void add(Particle speck) {
            engine.add(speck);
        }

        @Override
        public float share(Vec3 at) {
            return 1;
        }
    }
}
