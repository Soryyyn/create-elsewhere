package io.github.soryyyn.elsewhere.client.pressure.station;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.pressure.station.WagonPlace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The specks of Unstable Matter for one wagon of a train that an Unstable Station sends or gets. They end up on its blocks, all over it, and then it goes or is there. */
final class Swarm {
    private static final String[] SPOTS = {"pink", "mint", "cyan", "peach"};
    /** Specks for each square block of a wagon's outside, how many a train has at most, and how far off all of them and the last of them are made, in blocks. */
    private static final float DENSE = 29, MOST = 7000, CLOSE = 24, SEEN = 80;
    /** The part of them that waits for a train. */
    private static final float WAITS = 0.7F;
    /** One in so many is a bright spot instead of a dark crumb. */
    private static final int SPOT = 5;
    /** How far from the wagon they begin, in blocks. */
    private static final double NEAREST = 0.35, FARTHEST = 2.2;
    /** The track lies this far below a wagon's zero, in blocks. */
    private static final double TRACK = 0.9;
    /** How far to either side of the middle of the track specks come off it. */
    private static final double RAILS = 0.65;
    private static final double LID = 13 / 16.0;
    /** The wagon's place, and its blocks once they are here. */
    volatile WagonPlace place;
    volatile @Nullable Skin skin;
    /** Whether they fly to the wagon that just came, whether the train went or is there, and whether nothing comes of it. */
    volatile boolean pulls, over, comes, off;
    private final Air air;
    private int made;

    Swarm(WagonPlace place) {
        this(place, Air.WORLD);
    }

    Swarm(WagonPlace place, Air air) {
        this.place = place;
        this.air = air;
    }

    /** Some more around a wagon that is about to go, until it has that part of all. Each lands on it somewhere between those two ticks from now. */
    void gather(ClientLevel level, float part, int wagons, int first, int last) {
        RandomSource random = level.getRandom();
        for (int wanted = (int) Math.round(part * all(wagons)); made < wanted; made++) {
            double off = Mth.lerp(random.nextDouble() * random.nextDouble(), NEAREST, FARTHEST);
            add(level, somewhere(place.box(), off, random), off, (int) Math.round(Mth.lerp(Math.pow(random.nextFloat(), 0.8), first, last)));
        }
    }

    /** Some more that float up off the track where a wagon is going to stand, until there is that part of them. */
    void await(ClientLevel level, float part, int wagons) {
        AABB box = place.box();
        Direction.Axis across = place.track() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        RandomSource random = level.getRandom();
        for (int wanted = (int) Math.round(part * WAITS * all(wagons)); made < wanted; made++) {
            Vec3 start = new Vec3(Mth.lerp(random.nextDouble(), box.minX, box.maxX), box.minY - TRACK, Mth.lerp(random.nextDouble(), box.minZ, box.maxZ))
                .with(across, box.getCenter().get(across) + (random.nextDouble() * 2 - 1) * RAILS);
            add(level, start, -0.15 - random.nextDouble() * random.nextDouble() * 2.6, Integer.MAX_VALUE);
        }
    }

    private void add(ClientLevel level, Vec3 start, double off, int lands) {
        Look look = Look.any(level.getRandom());
        air.add(new SwarmSpeck(level, this, start, off, lands, look.size, look.sprite));
    }

    /** Some come off the window in a station's lid, about so many each tick. */
    static void lift(ClientLevel level, Air air, BlockPos station, double each) {
        RandomSource random = level.getRandom();
        for (double more = each * air.share(Vec3.atCenterOf(station)); more > random.nextDouble(); more--) {
            Look look = Look.any(random);
            air.add(new RisingSpeck(level, Vec3.atLowerCornerOf(station).add(0.35 + random.nextDouble() * 0.3, LID, 0.35 + random.nextDouble() * 0.3),
                0.35 + random.nextDouble() * 0.5, 18 + random.nextInt(14), look.size, look.sprite));
        }
    }

    /** How many this wagon has for this player, in a train of so many. */
    private double all(int wagons) {
        AABB box = place.box();
        double outside = 2 * box.getYsize() * (box.getXsize() + box.getZsize()) + box.getXsize() * box.getZsize();
        return air.share(place.middle()) * Math.min(DENSE * outside, MOST / wagons);
    }

    /** A place that far off a wagon's box, on any side but below. */
    private static Vec3 somewhere(AABB box, double off, RandomSource random) {
        double ends = box.getYsize() * box.getZsize(), sides = box.getYsize() * box.getXsize(), roof = box.getXsize() * box.getZsize();
        double pick = random.nextDouble() * (2 * ends + 2 * sides + roof);
        double x = Mth.lerp(random.nextDouble(), box.minX, box.maxX), y = Mth.lerp(random.nextDouble(), box.minY, box.maxY), z = Mth.lerp(random.nextDouble(), box.minZ, box.maxZ);
        if (pick < roof)
            return new Vec3(x, box.maxY + off, z);
        if (pick < roof + 2 * ends)
            return new Vec3(pick < roof + ends ? box.minX - off : box.maxX + off, y, z);
        return new Vec3(x, y, pick < roof + 2 * ends + sides ? box.minZ - off : box.maxZ + off);
    }

    /** How much of what is there this player wants to see, and is near enough to see. */
    private static float share(Vec3 at) {
        Minecraft mc = Minecraft.getInstance();
        double far = mc.gameRenderer.mainCamera().position().distanceTo(at);
        if (far > SEEN)
            return 0;
        return (float) Mth.clampedMap(far, CLOSE, SEEN, 1, 0.2) * switch (mc.options.particles().get()) {
            case ALL -> 1;
            case DECREASED -> 0.5F;
            case MINIMAL -> 0;
        };
    }

    /** Where specks fly, and what part of them does in a place: around the player, or in a Ponder scene. */
    interface Air {
        Air WORLD = new Air() {
            @Override
            public void add(Particle speck) {
                Minecraft.getInstance().particleEngine.add(speck);
            }

            @Override
            public float share(Vec3 at) {
                return Swarm.share(at);
            }
        };

        void add(Particle speck);

        float share(Vec3 at);
    }

    static TextureAtlasSprite sprite(boolean spot, RandomSource random) {
        TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
        return atlas.getSprite(CreateElsewhere.asResource("unstable_matter_" + (spot ? "spot_" + SPOTS[random.nextInt(SPOTS.length)] : "crumb_" + random.nextInt(4))));
    }

    private record Look(TextureAtlasSprite sprite, float size) {
        static Look any(RandomSource random) {
            boolean spot = random.nextInt(SPOT) == 0;
            float large = random.nextFloat();
            return new Look(Swarm.sprite(spot, random), (0.035F + large * large * 0.075F) * (spot ? 0.7F : 1));
        }
    }
}
