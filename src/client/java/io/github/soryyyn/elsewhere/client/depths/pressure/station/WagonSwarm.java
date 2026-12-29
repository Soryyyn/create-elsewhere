package io.github.soryyyn.elsewhere.client.depths.pressure.station;

import com.zurrtum.create.content.contraptions.Contraption;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The specks of Unstable Matter around a wagon that an Unstable Station sends or gets. */
final class WagonSwarm {
    private static final String[] SPOTS = {"pink", "mint", "cyan", "peach"};
    /** Specks for each square block of a wagon's outside, the biggest outside that still gets more, and how far off they are still made, in blocks. */
    private static final float DENSE = 2, LARGEST = 170, SEEN = 80;
    /** The roof gets this part of what the sides get: most of what swerves round the sides comes past it too. */
    private static final float ROOF = 0.3F;
    /** One in so many is a bright spot instead of a dark crumb. */
    private static final int SPOT = 4;
    /** The part of a swarm that stays behind. */
    private static final float LEFT = 0.7F;

    private WagonSwarm() {
    }

    /** That part of a wagon's swarm. Each speck swerves about it somewhere between those distances, and from its turn on it sinks in. */
    static void gather(ClientLevel level, CarriageContraptionEntity wagon, float part, double nearest, double farthest, Timing timing, BooleanSupplier ends) {
        specks(level, wagon, part, (box, random) -> {
            double from = Mth.lerp(random.nextDouble() * random.nextDouble(), nearest, farthest);
            int life = timing.life(random);
            return speck(level, wagon, box, somewhere(box, from, random), from, -0.5, Math.min(timing.turns(random), life - 10), life, ends);
        });
    }

    /** The specks an enderman would leave, as many as a wagon needs: all through the place where it stands. They hardly move, and go out one by one. */
    static void leave(ClientLevel level, CarriageContraptionEntity wagon) {
        specks(level, wagon, LEFT, (box, random) -> {
            AABB around = box.inflate(0.5);
            Vec3 start = new Vec3(Mth.lerp(random.nextDouble(), around.minX, around.maxX), Mth.lerp(random.nextDouble(), box.minY, around.maxY),
                Mth.lerp(random.nextDouble(), around.minZ, around.maxZ));
            return speck(level, wagon, box, start, 0.2, 0.6, 0, 14 + random.nextInt(30), () -> false).left();
        });
    }

    private static void specks(ClientLevel level, CarriageContraptionEntity wagon, float part, Maker maker) {
        Contraption contraption = wagon.getContraption();
        if (contraption == null || contraption.bounds == null)
            return;
        AABB box = contraption.bounds;
        double outside = 2 * box.getYsize() * (box.getXsize() + box.getZsize()) + box.getXsize() * box.getZsize();
        RandomSource random = level.getRandom();
        for (double more = part * share(wagon) * DENSE * Math.min(outside, LARGEST); more > random.nextDouble(); more--)
            Minecraft.getInstance().particleEngine.add(maker.make(box, random));
    }

    private static SwarmSpeck speck(ClientLevel level, CarriageContraptionEntity wagon, AABB box, Vec3 start, double from, double to, int turns, int life, BooleanSupplier ends) {
        RandomSource random = level.getRandom();
        boolean spot = random.nextInt(SPOT) == 0;
        float large = random.nextFloat();
        TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
        TextureAtlasSprite sprite = atlas.getSprite(CreateElsewhere.asResource("unstable_matter_" + (spot ? "spot_" + SPOTS[random.nextInt(SPOTS.length)] : "crumb_" + random.nextInt(4))));
        return new SwarmSpeck(level, box, WagonFrame.of(wagon), start, from, to, turns, life, (0.035F + large * large * 0.075F) * (spot ? 0.7F : 1), sprite, ends);
    }

    /** A place that far off a wagon's box, on any side but below. */
    private static Vec3 somewhere(AABB box, double off, RandomSource random) {
        double ends = box.getYsize() * box.getZsize(), sides = box.getYsize() * box.getXsize(), roof = box.getXsize() * box.getZsize() * ROOF;
        double pick = random.nextDouble() * (2 * ends + 2 * sides + roof);
        double x = Mth.lerp(random.nextDouble(), box.minX, box.maxX), y = Mth.lerp(random.nextDouble(), box.minY, box.maxY), z = Mth.lerp(random.nextDouble(), box.minZ, box.maxZ);
        if (pick < roof)
            return new Vec3(x, box.maxY + off, z);
        if (pick < roof + 2 * ends)
            return new Vec3(pick < roof + ends ? box.minX - off : box.maxX + off, y, z);
        return new Vec3(x, y, pick < roof + 2 * ends + sides ? box.minZ - off : box.maxZ + off);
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

    private interface Maker {
        SwarmSpeck make(AABB box, RandomSource random);
    }

    /** The ticks from now at which a speck turns to its wagon, and at which it is in it: that many at least, and up to so many more. */
    record Timing(int turns, int turnsLater, int life, int lifeLater) {
        int turns(RandomSource random) {
            return Math.max(0, turns + random.nextInt(turnsLater + 1));
        }

        int life(RandomSource random) {
            return life + random.nextInt(lifeLater + 1);
        }
    }
}
