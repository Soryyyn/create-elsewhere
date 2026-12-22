package io.github.soryyyn.elsewhere.client.depths.weather;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.soryyyn.elsewhere.depths.DepthsParticles;
import io.github.soryyyn.elsewhere.depths.weather.Comet;
import io.github.soryyyn.elsewhere.depths.Crystal;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather.Kind;
import io.github.soryyyn.elsewhere.depths.weather.FrozenMobs;
import io.github.soryyyn.elsewhere.client.depths.VoidMist;
import io.github.soryyyn.elsewhere.depths.weather.Weathers;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** What one sees, hears and feels of the weather of the End. */
public final class WeatherView {
    private static final int COMETS = 14;
    /** From so far away the front of a gust can be seen, and so far to both sides. */
    private static final int SWEEPS = 40;
    /** The colour of its dust: end stone. Down in the void it is grit, pale violet. */
    private static final int DUST = 0xD9D2B0, GRIT = 0x9A93B8;
    /** Motes of comet dust a tick, in a full Comet Shower. */
    private static final float SIFTS = 3;
    /** Chips the wind tears along, a tick, in the calm; in a gust many more. A few of them are petals of chorus. */
    private static final float CHIPS = 3;
    private static final int CHORUS = 0xA77FB4;
    /** Specks of frost a tick, in a full Black Frost. */
    private static final float GLINTS = 6;

    /** The seed of the weather whose beginning was heard. */
    private static int heard;
    /** From 0 behind a wall to 1 in the open. */
    private static float open, openBefore;
    private static float gustBefore, breathBefore;

    private WeatherView() {
    }

    public static void register() {
        ClientTickEvents.END_LEVEL_TICK.register(WeatherView::tick);
        LevelRenderEvents.COLLECT_SUBMITS.register(WeatherView::draw);
        ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Comet comet)
                Minecraft.getInstance().getSoundManager().play(new CometSound(comet));
        });
        Impacts.register();
        Streaks.init();
    }

    private static void tick(ClientLevel level) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null)
            return;
        Impacts.tick(level, player);
        CometTrail.tick(level);
        RandomSource random = level.getRandom();
        Meteors.tick(level, player, random);
        float shower = EndWeather.strength(level, Kind.COMET_SHOWER, 0);
        if (shower > 0 && minecraft.options.particles().get() != ParticleStatus.MINIMAL)
            for (float i = random.nextFloat(); i < SIFTS * shower; i++)
                sift(level, player, random);
        int seed = EndWeather.seed(level);
        if (seed != heard)
            nears(level, player, EndWeather.kind(level));
        heard = seed;
        Vec3 wind = EndWeather.wind(level, player.position(), 0);
        VoidMist.blow(wind);
        openBefore = open;
        if (wind != Vec3.ZERO) {
            open = Mth.lerp(0.15f, open, Weathers.isInTheOpen(level, player, wind) ? 1 : 0);
            player.addDeltaMovement(Weathers.push(player));
            WindSound.blow(minecraft);
            float gust = EndWeather.gust(level, player.position(), 0), breath = EndWeather.breath(level, player.position(), 0);
            boolean begins = gust > 0 && gustBefore == 0;
            if (begins) {
                Impacts.jolt(0.5f + open);
                level.playLocalSound(player, ElsewhereSounds.WIND_GUST, SoundSource.WEATHER, 0.5f + open, 1);
                for (int i = 0; i < 30; i++)
                    raise(level, player, wind, random);
            }
            if (breath > 0 && breathBefore == 0)
                level.playLocalSound(player, ElsewhereSounds.WIND_BREATH, SoundSource.WEATHER, 0.5f + 0.5f * open, 1);
            Impacts.jolt(0.16f * breath + 0.3f * gust * open);
            gustBefore = gust;
            breathBefore = breath;
            for (int i = 0; i < 4 * gust; i++)
                raise(level, player, wind, random);
            if (minecraft.options.particles().get() != ParticleStatus.MINIMAL) {
                if (EndWeather.strength(level, Kind.PRESSURE_WIND, 0) >= 0.3f)
                    sweep(level, player, random);
                if (breath > 0)
                    for (int i = 0; i < 1 + 4 * breath; i++)
                        drive(level, player, wind.normalize().scale(-0.2 - 0.4 * breath), random);
                else if (!EndWeather.isStill(level, player.position()))
                    for (int i = 0; i < 2 + 12 * gust; i++)
                        drive(level, player, wind, random);
                for (float i = random.nextFloat(); i < CHIPS + 10 * gust; i++)
                    chip(level, player, wind, random);
            }
        }
        float frost = EndWeather.strength(level, Kind.BLACK_FROST, 0);
        if (frost > 0.5f && level.getGameTime() % 60 < 6)
            for (Player breathes : level.players())
                if (!breathes.isSpectator() && breathes.canFreeze())
                    breathe(level, breathes, random);
        if (minecraft.options.particles().get() != ParticleStatus.MINIMAL && frost > 0) {
            for (float i = random.nextFloat(); i < GLINTS * frost; i++)
                glint(level, player, random);
            for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48)))
                freezing(level, mob, random);
        }
    }

    /** While the ice grows over a mob, it crackles, and frost gathers on it, thickest where the ice is about to be. */
    private static void freezing(ClientLevel level, Mob mob, RandomSource random) {
        float ice = FrozenMobs.ice(mob, 0);
        if (ice <= 0 || ice >= 1)
            return;
        if (FrozenMobs.ice(mob, -1) <= 0)
            level.playLocalSound(mob.getX(), mob.getY() + mob.getBbHeight() / 2, mob.getZ(), ElsewhereSounds.FROST_FREEZES, SoundSource.WEATHER, 1, 1, false);
        float high = mob.getBbHeight() + IceAround.ROOM, half = mob.getBbWidth() / 2 + IceAround.ROOM;
        for (int i = 0; i < 2 + 2 * half; i++) {
            float turned = random.nextFloat() * Mth.TWO_PI, away = half * (0.9f + random.nextFloat() * 0.3f);
            double y = mob.getY() + Mth.clamp(ice * high + (float) random.nextGaussian() * 0.4f, 0, high);
            level.addParticle(DepthsParticles.FROST_GLINT, mob.getX() + Mth.cos(turned) * away, y, mob.getZ() + Mth.sin(turned) * away, 0, 0, 0);
        }
    }

    /** The wind takes crumbs of the ground along. */
    private static void raise(ClientLevel level, LocalPlayer player, Vec3 wind, RandomSource random) {
        BlockPos above = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(player.getX() + random.nextGaussian() * 12, 0, player.getZ() + random.nextGaussian() * 12));
        BlockState ground = level.getBlockState(above.below());
        if (Math.abs(above.getY() - player.getY()) > 12 || ground.isAir())
            return;
        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), above.getX() + random.nextDouble(), above.getY() + 0.1, above.getZ() + random.nextDouble(),
            wind.x * 9, 1.5 + random.nextDouble() * 2, wind.z * 9);
    }

    /** Where a gust begins, the ground jumps up as it does under the blow of a mace: a line that comes closer. */
    private static void sweep(ClientLevel level, LocalPlayer player, RandomSource random) {
        Vec3 way = EndWeather.windward(level), at = player.position();
        long now = EndWeather.gustAt(level, at, 0);
        for (long gust = now; gust <= now + 1; gust++) {
            double front = EndWeather.front(level, gust, at, 0);
            if (Math.abs(front) > SWEEPS)
                continue;
            for (int i = 0; i < 8; i++) {
                double aside = beside(SWEEPS, random), off = front + random.nextDouble();
                double x = at.x - way.x * off - way.z * aside, z = at.z - way.z * off + way.x * aside;
                BlockPos above = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(x, 0, z));
                BlockState ground = level.getBlockState(above.below());
                if (ground.isAir() || Math.abs(above.getY() - at.y) > 24)
                    continue;
                if (i > 2) {
                    dust(x, above.getY() + 0.2 + random.nextDouble() * 1.5, z, way.scale(0.6), 3, DUST, random);
                    continue;
                }
                Particle crumb = Minecraft.getInstance().particleEngine.createParticle(new BlockParticleOption(ParticleTypes.DUST_PILLAR, ground), x, above.getY() + 0.1, z, 0, 0, 0);
                if (crumb == null)
                    continue;
                crumb.setParticleSpeed(way.x * 0.35 + random.nextGaussian() * 0.04, 0.15 + random.nextDouble() * 0.4, way.z * 0.35 + random.nextGaussian() * 0.04);
                crumb.scale(1.5f + random.nextFloat() * 1.5f);
            }
        }
    }

    /** Dust flies past the eye, over the ground and over roofs. */
    private static void drive(ClientLevel level, LocalPlayer player, Vec3 wind, RandomSource random) {
        Vec3 way = wind.normalize();
        double off = 2 + random.nextDouble() * 18, aside = beside(14, random);
        double x = player.getX() - way.x * off - way.z * aside, y = player.getY() + random.nextDouble() * 7, z = player.getZ() - way.z * off + way.x * aside;
        if (y > level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) || y < 0 && level.isEmptyBlock(BlockPos.containing(x, y, z)))
            dust(x, y, z, wind.scale(0.9), 1.6f, y < 0 ? GRIT : DUST, random);
    }

    /** Dust of the crystals, drifting down the way the comets fall, wherever the sky is open above. */
    /** Comets are heard coming as thunder far above, the wind as the deep groaning and the frost as ice cracking below. */
    private static void nears(ClientLevel level, LocalPlayer player, Kind kind) {
        SoundEvent sound = switch (kind) {
            case CLEAR -> null;
            case COMET_SHOWER -> ElsewhereSounds.COMET_SHOWER_NEARS;
            case PRESSURE_WIND -> ElsewhereSounds.PRESSURE_WIND_NEARS;
            case BLACK_FROST -> ElsewhereSounds.BLACK_FROST_NEARS;
        };
        if (sound == null)
            return;
        double y = player.getY() + (kind == Kind.COMET_SHOWER ? 16 : -12);
        level.playLocalSound(player.getX(), y, player.getZ(), sound, SoundSource.WEATHER, 3, 1, false);
    }

    private static void sift(ClientLevel level, LocalPlayer player, RandomSource random) {
        double x = player.getX() + (random.nextDouble() - 0.5) * 28, y = player.getEyeY() - 2 + random.nextDouble() * 10, z = player.getZ() + (random.nextDouble() - 0.5) * 28;
        if (!level.isEmptyBlock(BlockPos.containing(x, y, z)) || y >= 0 && y <= level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)))
            return;
        Vec3 moves = EndWeather.fall(level).scale(0.07 + random.nextDouble() * 0.06);
        level.addParticle(ColorParticleOption.create(DepthsParticles.COMET_DUST, ARGB.opaque(Crystal.random(random).colour)), x, y, z,
            moves.x + random.nextGaussian() * 0.01, moves.y, moves.z + random.nextGaussian() * 0.01);
    }

    /** On the islands chips of end stone and petals of chorus, down in the void grit. */
    private static void chip(ClientLevel level, LocalPlayer player, Vec3 wind, RandomSource random) {
        Vec3 way = wind.normalize();
        double off = 2 + random.nextDouble() * 16, aside = beside(12, random);
        double x = player.getX() - way.x * off - way.z * aside, y = player.getEyeY() - 3 + random.nextDouble() * 8, z = player.getZ() - way.z * off + way.x * aside;
        if (!level.isEmptyBlock(BlockPos.containing(x, y, z)) || y >= 0 && y <= level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)))
            return;
        int colour = y < 0 ? GRIT : random.nextInt(5) == 0 ? CHORUS : DUST;
        Vec3 moves = wind.scale(1.2 + random.nextDouble() * 0.6);
        level.addParticle(ColorParticleOption.create(DepthsParticles.WIND_CHIP, ARGB.opaque(colour)), x, y, z,
            moves.x + random.nextGaussian() * 0.03, random.nextGaussian() * 0.02, moves.z + random.nextGaussian() * 0.03);
    }

    /** Somewhere to the left or the right, but never right into the eye. */
    private static double beside(int most, RandomSource random) {
        return (random.nextBoolean() ? 1 : -1) * (2 + random.nextDouble() * (most - 2));
    }

    private static void dust(double x, double y, double z, Vec3 moves, float size, int colour, RandomSource random) {
        Particle dust = Minecraft.getInstance().particleEngine.createParticle(
            new DustParticleOptions(colour, size * (0.6f + random.nextFloat() * 0.6f)), x, y, z, 0, 0, 0);
        if (!(dust instanceof SingleQuadParticle quad))
            return;
        // the game gives each of them a hue of its own
        float light = (0.6f + 0.4f * random.nextFloat()) / 255;
        quad.setColor(ARGB.red(colour) * light, ARGB.green(colour) * light, ARGB.blue(colour) * light);
        dust.setParticleSpeed(moves.x + random.nextGaussian() * 0.04, 0.01 + random.nextGaussian() * 0.03, moves.z + random.nextGaussian() * 0.04);
        dust.setLifetime(18 + random.nextInt(16));
    }

    /** Frost hangs in the open air round the eye. */
    private static void glint(ClientLevel level, LocalPlayer player, RandomSource random) {
        float turn = random.nextFloat() * Mth.TWO_PI, far = 2 + 20 * Mth.sqrt(random.nextFloat());
        double x = player.getX() + Mth.cos(turn) * far, y = player.getEyeY() - 3 + random.nextDouble() * 12, z = player.getZ() + Mth.sin(turn) * far;
        if (y > level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) || y < 0 && level.isEmptyBlock(BlockPos.containing(x, y, z)))
            level.addParticle(DepthsParticles.FROST_GLINT, x, y, z, 0, 0, 0);
    }

    private static void breathe(ClientLevel level, Player player, RandomSource random) {
        Vec3 looks = player.getViewVector(1), mouth = player.getEyePosition().add(looks.scale(0.6)).add(0, -0.3, 0);
        Particle puff = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.WHITE_SMOKE, mouth.x, mouth.y, mouth.z,
            looks.x * 0.05 + random.nextGaussian() * 0.006, 0.005, looks.z * 0.05 + random.nextGaussian() * 0.006);
        if (puff != null)
            puff.scale(0.3f);
    }

    /** Tilts the view in the gusts, to the side the wind blows to, and shakes it when a comet comes down: as much as the Damage Tilt setting allows. */
    public static void tilt(PoseStack poses) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null)
            return;
        float partial = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false), most = minecraft.options.damageTiltStrength().get().floatValue();
        float time = (minecraft.level.getGameTime() % 24000 + partial) / 20, gust = EndWeather.gust(minecraft.level, minecraft.player.position(), partial) * Mth.lerp(partial, openBefore, open);
        float roll = Impacts.shakes(partial, time, 0);
        if (gust > 0) {
            Vec3 way = EndWeather.windward(minecraft.level);
            float yaw = minecraft.player.getViewYRot(partial) * Mth.DEG_TO_RAD, aside = (float) -(way.x * Mth.cos(yaw) + way.z * Mth.sin(yaw));
            roll += gust * (7 * aside + 0.25f * Mth.sin(time * 19) * Mth.sin(time * 7.3f));
        }
        poses.rotateDegrees(Axis.ZP, roll * most);
        poses.rotateDegrees(Axis.XP, Impacts.shakes(partial, time, 1) * most);
    }

    private static void draw(LevelRenderContext context) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null)
            return;
        float partial = context.levelState().worldPartialTicks;
        Vec3 camera = context.levelState().cameraRenderState.pos;
        float shower = EndWeather.strength(level, Kind.COMET_SHOWER, partial);
        if (shower > 0) {
            double time = level.getGameTime() + partial;
            int seed = EndWeather.seed(level);
            Vector3f fall = EndWeather.fall(level).toVector3f();
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), Streaks.LIGHT,
                (pose, buffer) -> comets(pose, buffer, time, seed, fall, shower));
        }
        if (Bursts.any(level))
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), Streaks.LIGHT,
                (pose, buffer) -> Bursts.draw(pose, buffer, camera, level.getGameTime() + partial));
        if (Meteors.any(level))
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), Streaks.LIGHT,
                (pose, buffer) -> Meteors.draw(pose, buffer, camera, level.getGameTime() + partial));
    }

    /** Far away in the sky, where no real ones fall. */
    private static void comets(PoseStack.Pose pose, VertexConsumer buffer, double time, int seed, Vector3f way, float strength) {
        for (int i = 0; i < COMETS; i++) {
            double turn = time / (147 + 12 * (i % 7)) + i * 0.618;
            RandomSource random = RandomSource.createThreadLocalInstance(seed * 31L + i * 7919L + (long) Math.floor(turn) * 104729L);
            float gone = (float) (turn - Math.floor(turn)), turned = random.nextFloat() * Mth.TWO_PI, away = 110 + random.nextFloat() * 150;
            // halfway on its way it is beside the eye, so that the shower is as thick on every side
            Vector3f head = new Vector3f(Mth.cos(turned) * away, 10, Mth.sin(turned) * away).add(new Vector3f(way).mul((gone - 0.5f) * 460));
            float shows = strength * Mth.clamp(Math.min(gone * 8, (1 - gone) * 5), 0, 1);
            int colour = Crystal.random(random).colour;
            float size = 0.5f + 0.4f * Comet.size(random);
            Streaks.tail(pose, buffer, head, way, 46 * size, 2.2f * size, colour, 0.55f * shows);
            Streaks.tail(pose, buffer, head, way, 14 * size, 1.1f * size, 0xFFFFFF, 0.8f * shows);
            Streaks.glow(pose, buffer, head, 3.4f * size, colour, 0.7f * shows);
        }
    }
}
