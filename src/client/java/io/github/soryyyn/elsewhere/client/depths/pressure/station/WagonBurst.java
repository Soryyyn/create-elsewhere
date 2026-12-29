package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.zurrtum.create.content.contraptions.Contraption;
import com.zurrtum.create.content.trains.bogey.AbstractBogeyBlock;
import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import io.github.soryyyn.elsewhere.client.depths.pressure.Gusts;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What flies and what is heard around the wagons of a train as an Unstable Station sends or gets it. */
final class WagonBurst {
    private static final int[] COLOURS = {0xFFFFFF, 0xCFE4F2, 0xAFC8E2, 0x8A63E0, 0xB08CF5};
    /** Specks for each square block of a wagon's outside, and the outside of the biggest wagon that gets more for being bigger. */
    private static final float RUSHES = 3.2F, BURSTS = 2, LARGEST = 160;
    /** How far off the first ones start, in blocks. They need four ticks and four more for each block, see RushParticle. */
    private static final int FARTHEST = 4;
    private static final int CRUMBS = 70, KICKED = 90;
    /** Specks along a block in an outline, the most that one wagon and a whole train get, and how far off it is still made, in blocks. */
    private static final int FINE = 3;
    private static final float WAGON = 1200, TRAIN = 6000, SEEN = 80;
    /** The specks come in two sizes, given as how opaque they are, see RushParticle. */
    private static final int LARGE = 0x40, SMALL = 0xA0;

    private WagonBurst() {
    }

    /** Specks that race into a wagon from all sides and are in it that many ticks from now, all at once with the ones before and after. */
    static void rush(ClientLevel level, CarriageContraptionEntity wagon, int ticksLeft, float dense) {
        float far = (ticksLeft - 4) / 4F;
        if (far <= 0 || far > FARTHEST)
            return;
        int batches = FARTHEST * 4;
        float share = (batches + 1 - far * 4) * 2 / (batches * (batches + 1F));
        specks(level, wagon, DepthsParticles.RUSHED_IN, RUSHES * dense * share, 0.5, far, far);
    }

    /** That many chips come off the ground beside a wagon and hang in the air. */
    static void lift(ClientLevel level, CarriageContraptionEntity wagon, int chips, Supplier<HungChip.Air> air) {
        Contraption contraption = wagon.getContraption();
        if (contraption == null || contraption.bounds == null)
            return;
        AABB box = contraption.bounds;
        Direction.Axis along = wagon.getInitialOrientation().getCounterClockWise().getAxis();
        RandomSource random = level.getRandom();
        for (float more = chips * share(wagon); more > random.nextFloat(); more--) {
            Vec3 spot = beside(box, random);
            Vec3 into = box.getCenter().with(along, Mth.clamp(spot.get(along), box.min(along) + 1, box.max(along) - 1));
            Vec3 above = wagon.toGlobalVector(spot, 1), middle = wagon.toGlobalVector(into, 1);
            onGround(level, above, (pos, state, top) -> {
                double high = random.nextDouble();
                Minecraft.getInstance().particleEngine.add(new HungChip(level, new Vec3(above.x, top, above.z), state, pos, 0.4 + high * high * 3.2, middle, air));
            });
        }
    }

    /** Somewhere within three blocks of a wagon's box, or under it, as high as a platform beside it. */
    private static Vec3 beside(AABB box, RandomSource random) {
        AABB around = box.inflate(3, 0, 3);
        return new Vec3(Mth.lerp(random.nextDouble(), around.minX, around.maxX), box.minY + 2, Mth.lerp(random.nextDouble(), around.minZ, around.maxZ));
    }

    private static void onGround(ClientLevel level, Vec3 above, Ground does) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(above).mutable();
        for (int i = 0; i < 6; i++, pos.move(Direction.DOWN)) {
            BlockState state = level.getBlockState(pos);
            if (state.getRenderShape() != RenderShape.MODEL)
                continue;
            VoxelShape shape = state.getShape(level, pos);
            does.found(pos.immutable(), state, pos.getY() + (shape.isEmpty() ? 0 : shape.max(Direction.Axis.Y)));
            return;
        }
    }

    private interface Ground {
        void found(BlockPos pos, BlockState state, double top);
    }

    /** What is left of a wagon in the air once it is gone, or there before it comes: specks all over the sides one sees from outside, but for the windows. */
    static void outline(ClientLevel level, CarriageContraptionEntity wagon, Vec3 shift, boolean flies, int blow) {
        Contraption contraption = wagon.getContraption();
        if (contraption == null || contraption.bounds == null)
            return;
        RandomSource random = level.getRandom();
        List<Vec3> spots = new ArrayList<>();
        for (Direction face : Direction.values())
            if (face != Direction.DOWN)
                outermost(contraption, face).forEach(block -> spots(wagon, block, face, spots));
        Vec3 middle = contraption.bounds.getCenter();
        float most = Math.min(WAGON, TRAIN / wagon.getCarriage().train.carriages.size());
        float kept = share(wagon) * Math.min(1, most / spots.size());
        for (Vec3 spot : spots) {
            if (random.nextFloat() >= kept)
                continue;
            Vec3 off = spot.subtract(middle).normalize().add(random.nextGaussian() * 0.35, random.nextGaussian() * 0.35, random.nextGaussian() * 0.35);
            Vec3 way = wagon.applyRotation(off.scale(1.5 + random.nextFloat() * 4.5), 1), at = wagon.toGlobalVector(spot, 1).add(shift);
            Minecraft.getInstance().particleEngine.add(new OutlineSpeck(level, flies ? at.add(way) : at, at, way,
                flies ? blow - 3 - random.nextInt(blow / 2) : 0, blow, COLOURS[random.nextInt(COLOURS.length)]));
        }
    }

    private static Collection<StructureBlockInfo> outermost(Contraption contraption, Direction face) {
        Direction.Axis axis = face.getAxis();
        Map<BlockPos, StructureBlockInfo> columns = new HashMap<>();
        for (StructureBlockInfo block : contraption.getBlocks().values())
            columns.merge(block.pos().relative(axis, -block.pos().get(axis)), block, (one, other) ->
                (one.pos().get(axis) - other.pos().get(axis)) * face.getAxisDirection().getStep() > 0 ? one : other);
        return columns.values();
    }

    private static void spots(CarriageContraptionEntity wagon, StructureBlockInfo block, Direction face, List<Vec3> spots) {
        VoxelShape shape = block.state().getShape(wagon.getContraption().getContraptionWorld(), block.pos());
        boolean wheels = block.state().getBlock() instanceof AbstractBogeyBlock<?>;
        if (shape.isEmpty() || !wheels && !block.state().canOcclude() && Block.isShapeFullBlock(shape))
            return;
        AABB box = shape.bounds();
        if (wheels) {
            Vec3 along = wagon.getInitialOrientation().getCounterClockWise().getUnitVec3();
            box = box.inflate(0.4 + 0.5 * Math.abs(along.x), 0, 0.4 + 0.5 * Math.abs(along.z));
        }
        Direction.Axis[] axes = Direction.Axis.values();
        Direction.Axis out = face.getAxis(), across = axes[(out.ordinal() + 1) % 3], up = axes[(out.ordinal() + 2) % 3];
        int wide = Math.max(1, (int) Math.round((box.max(across) - box.min(across)) * FINE)), high = Math.max(1, (int) Math.round((box.max(up) - box.min(up)) * FINE));
        for (int i = 0; i < wide; i++)
            for (int j = 0; j < high; j++)
                spots.add(Vec3.atLowerCornerOf(block.pos()).add(Vec3.ZERO.with(out, face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(out) : box.min(out))
                    .with(across, Mth.lerp((i + 0.5) / wide, box.min(across), box.max(across))).with(up, Mth.lerp((j + 0.5) / high, box.min(up), box.max(up)))));
    }

    /** How much of it this player wants to see, and is near enough to see. */
    private static float share(CarriageContraptionEntity wagon) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer.mainCamera().position().distanceTo(wagon.position()) > SEEN)
            return 0;
        return switch (mc.options.particles().get()) {
            case ALL -> 1;
            case DECREASED -> 0.5F;
            case MINIMAL -> 0;
        };
    }

    /** Where a wagon comes down the ground jumps, and steam shoots out all along under it. */
    static void kick(ClientLevel level, CarriageContraptionEntity wagon) {
        Contraption contraption = wagon.getContraption();
        if (contraption == null || contraption.bounds == null)
            return;
        RandomSource random = level.getRandom();
        for (int i = 0; i < KICKED; i++) {
            Vec3 above = wagon.toGlobalVector(beside(contraption.bounds, random), 1);
            onGround(level, above, (pos, state, top) -> add(level, new BlockParticleOption(ParticleTypes.BLOCK, state),
                new Vec3(above.x, top + 0.1, above.z), new Vec3(0, 0.2 + random.nextDouble() * 0.2, 0)));
        }
        Direction along = wagon.getInitialOrientation().getCounterClockWise();
        AABB box = contraption.bounds;
        for (double at = box.min(along.getAxis()) + 0.5; at < box.max(along.getAxis()); at++)
            for (Direction side : new Direction[] {along.getClockWise(), along.getCounterClockWise()}) {
                Vec3 from = box.getCenter().with(Direction.Axis.Y, box.minY + 0.4).with(along.getAxis(), at).add(side.getUnitVec3().scale(1.2));
                Gusts.jet(level, wagon.toGlobalVector(from, 1), wagon.applyRotation(side.getUnitVec3(), 1));
            }
    }

    /** The blow: specks and crumbs of a wagon's blocks fly off all round and steam shoots out at its axles. */
    static void blow(ClientLevel level, CarriageContraptionEntity wagon) {
        specks(level, wagon, DepthsParticles.FLUNG_OUT, BURSTS, 1.2, 1.5F, 6);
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
            Vec3 off = at.subtract(middle).normalize().scale(0.15 + random.nextDouble() * 0.25);
            add(level, new BlockParticleOption(ParticleTypes.BLOCK, block.state()), wagon.toGlobalVector(at, 1), wagon.applyRotation(off, 1));
        }
    }

    private static void add(ClientLevel level, ParticleOptions what, Vec3 at, Vec3 way) {
        level.addParticle(what, at.x, at.y, at.z, way.x, way.y, way.z);
    }

    /** From the wagon closest to the listener: one for each would add up. */
    static void sound(ClientLevel level, Collection<CarriageContraptionEntity> wagons, SoundEvent sound, float volume, float pitch) {
        Vec3 ear = Minecraft.getInstance().gameRenderer.mainCamera().position();
        wagons.stream().map(wagon -> wagon.getBoundingBox().getCenter()).min(Comparator.comparingDouble(ear::distanceToSqr)).ifPresent(at ->
            level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch, false));
    }
}
