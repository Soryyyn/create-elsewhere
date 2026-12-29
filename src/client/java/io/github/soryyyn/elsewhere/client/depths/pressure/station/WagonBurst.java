package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.zurrtum.create.content.contraptions.Contraption;
import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.Gusts;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What flies and what is heard around the wagons of a train as an Unstable Station sends or gets it. */
final class WagonBurst {
    private static final int[] COLOURS = {0xFFFFFF, 0xCFE4F2, 0xAFC8E2, 0x8A63E0, 0xB08CF5};
    /** Specks for each square block of a wagon's outside, and the outside of the biggest wagon that gets more for being bigger. */
    private static final float RUSHES = 3.2F, BURSTS = 3, LARGEST = 160;
    /** How far off the first ones start, in blocks. They need four ticks and four more for each block, see RushParticle. */
    private static final int FARTHEST = 4;
    private static final int CRUMBS = 56;
    /** The specks come in two sizes, given as how opaque they are, see RushParticle. */
    private static final int LARGE = 0x40, SMALL = 0xA0;

    private WagonBurst() {
    }

    /** Specks that race into a wagon from all sides and are in it that many ticks from now, all at once with the ones before and after. */
    static void rush(ClientLevel level, CarriageContraptionEntity wagon, int ticksLeft) {
        float far = (ticksLeft - 4) / 4F;
        if (far <= 0 || far > FARTHEST)
            return;
        int batches = FARTHEST * 4;
        float share = (batches + 1 - far * 4) * 2 / (batches * (batches + 1F));
        specks(level, wagon, DepthsParticles.RUSHED_IN, RUSHES * share, 0.5, far, far);
    }

    /** A wagon is gone, or there, within a tick: specks and crumbs of its blocks fly off all round and steam shoots out at its axles. */
    static void burst(ClientLevel level, CarriageContraptionEntity wagon) {
        specks(level, wagon, DepthsParticles.FLUNG_OUT, BURSTS, 1.2, 0.8F, 3.4F);
        crumbs(level, wagon);
        Carriage carriage = wagon.getCarriage();
        Direction along = wagon.getInitialOrientation().getCounterClockWise();
        Vec3 ahead = along.getUnitVec3(), aside = along.getClockWise().getUnitVec3();
        for (int bogey = 0; bogey < (carriage == null || !carriage.isOnTwoBogeys() ? 1 : 2); bogey++) {
            Vec3 axle = new Vec3(0.5, 0.2, 0.5).add(ahead.scale(bogey == 0 ? 0 : carriage.bogeySpacing));
            for (int side = -1; side <= 1; side += 2)
                for (int end = -1; end <= 1; end += 2)
                    Gusts.jet(level, wagon.toGlobalVector(axle.add(aside.scale(side * 1.1)).add(ahead.scale(end * 0.5)), 1),
                        wagon.applyRotation(aside.scale(side).add(ahead.scale(end * 0.6)).add(0, 0.05, 0), 1));
        }
    }

    /** That many for each square block of the wagon's box, between its outside and somewhere so far off it. */
    private static void specks(ClientLevel level, CarriageContraptionEntity wagon, ParticleType<ColorParticleOption> type, float dense, double stray, float near, float far) {
        Contraption contraption = wagon.getContraption();
        if (contraption == null || contraption.bounds == null)
            return;
        AABB box = contraption.bounds;
        double ends = box.getYsize() * box.getZsize(), sides = box.getYsize() * box.getXsize(), roof = box.getXsize() * box.getZsize();
        double outside = 2 * ends + 2 * sides + roof;
        RandomSource random = level.getRandom();
        for (double more = dense * Math.min(outside, LARGEST); more > random.nextDouble(); more--) {
            double pick = random.nextDouble() * outside;
            Direction face = pick < roof ? Direction.UP : pick < roof + 2 * ends ? pick < roof + ends ? Direction.WEST : Direction.EAST
                : pick < outside - sides ? Direction.NORTH : Direction.SOUTH;
            Vec3 out = face.getUnitVec3();
            Vec3 on = new Vec3(on(out.x, box.minX, box.maxX, random), on(out.y, box.minY, box.maxY, random), on(out.z, box.minZ, box.maxZ, random));
            Vec3 way = out.add(random.nextGaussian() * stray * 0.5, random.nextGaussian() * stray * 0.5, random.nextGaussian() * stray * 0.5)
                .normalize().scale(near + random.nextFloat() * (far - near));
            add(level, ColorParticleOption.create(type, ARGB.color(random.nextBoolean() ? LARGE : SMALL, COLOURS[random.nextInt(COLOURS.length)])), wagon.toGlobalVector(on, 1), wagon.applyRotation(way, 1));
        }
    }

    private static double on(double out, double from, double to, RandomSource random) {
        return out < 0 ? from : out > 0 ? to : from + random.nextDouble() * (to - from);
    }

    private static void crumbs(ClientLevel level, CarriageContraptionEntity wagon) {
        Contraption contraption = wagon.getContraption();
        if (contraption == null || contraption.bounds == null)
            return;
        List<StructureBlockInfo> blocks = contraption.getBlocks().values().stream().filter(block -> block.state().getRenderShape() == RenderShape.MODEL).toList();
        RandomSource random = level.getRandom();
        Vec3 middle = contraption.bounds.getCenter();
        for (int i = 0; i < CRUMBS && !blocks.isEmpty(); i++) {
            StructureBlockInfo block = blocks.get(random.nextInt(blocks.size()));
            Vec3 at = Vec3.atLowerCornerOf(block.pos()).add(random.nextDouble(), random.nextDouble(), random.nextDouble());
            Vec3 off = at.subtract(middle).normalize().scale(0.1 + random.nextDouble() * 0.15);
            add(level, new BlockParticleOption(ParticleTypes.BLOCK, block.state()), wagon.toGlobalVector(at, 1), wagon.applyRotation(off, 1));
        }
    }

    private static void add(ClientLevel level, ParticleOptions what, Vec3 at, Vec3 way) {
        level.addParticle(what, at.x, at.y, at.z, way.x, way.y, way.z);
    }

    /** The train sinks into its springs, strains, and what pulls at it swells until it is gone. */
    static void loads(ClientLevel level, Collection<CarriageContraptionEntity> wagons) {
        sound(level, wagons, ElsewhereSounds.VOIDPORT_SHUT, 0.6F, 0.7F);
        sound(level, wagons, ElsewhereSounds.VOIDPORT_STRAIN, 0.5F, 0.9F);
        // its swell ends with the sound: at this speed that is when the train is gone
        sound(level, wagons, ElsewhereSounds.VOIDPORT_PULL, 0.9F, 1.2F);
    }

    static void thumps(ClientLevel level, Collection<CarriageContraptionEntity> wagons, float pitch) {
        sound(level, wagons, ElsewhereSounds.VOIDPORT_THUMP, 1, pitch);
    }

    /** From the wagon closest to the listener: one for each would add up. */
    private static void sound(ClientLevel level, Collection<CarriageContraptionEntity> wagons, SoundEvent sound, float volume, float pitch) {
        Vec3 ear = Minecraft.getInstance().gameRenderer.mainCamera().position();
        wagons.stream().map(wagon -> wagon.getBoundingBox().getCenter()).min(Comparator.comparingDouble(ear::distanceToSqr)).ifPresent(at ->
            level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch, false));
    }
}
