package io.github.soryyyn.elsewhere.depths;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.weather.EndWeather;
import io.github.soryyyn.elsewhere.registry.PressureBlocks;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** How far a contraption on a Rope Pulley swings under the End. Server and client work it out alike from the time, so nothing is sent. */
public final class Swing {
    private static final double CALM = 0.011, CALM_MOST = 1.3, BLOWN = 0.03, BLOWN_MOST = 3.2;
    /** Seconds for once there and back, one way and across. */
    private static final double THERE = 8.6, ACROSS = 11.3;
    /** Degrees it tips for each block it is off the middle. */
    private static final float TIPS = 1.7f, TIPS_MOST = 5;

    /** Ticks a knock shakes it for, and how many it takes to get going: whoever stands on it would be left behind otherwise. */
    private static final int SHAKES = 240, STARTS = 20;
    /** Harder knocks than this would throw people off. */
    private static final float HARDEST = 1.4f;

    /** A comet that hit it, or went past close by, and how much it still shook from the one before. */
    private record Knock(long at, float y, float hard, float before) {
    }

    private static final AttachmentType<Knock> KNOCK = AttachmentRegistry.create(CreateElsewhere.asResource("knock"), builder -> builder.syncWith(
        StreamCodec.composite(ByteBufCodecs.VAR_LONG, Knock::at, ByteBufCodecs.FLOAT, Knock::y, ByteBufCodecs.FLOAT, Knock::hard, ByteBufCodecs.FLOAT, Knock::before, Knock::new), AttachmentSyncPredicate.all()));

    private Swing() {
    }

    public static void init() {
    }

    public static void shake(ServerLevel level, double y, float hard) {
        float before = (float) knocked(level, y), most = Math.min(HARDEST, hard);
        if (before < most)
            level.setAttached(KNOCK, new Knock(level.getGameTime(), (float) y, most, before));
    }

    /** How much what hangs at this height still shakes, from 0 to {@link #HARDEST}. */
    private static double knocked(Level level, double y) {
        Knock knock = level.getAttached(KNOCK);
        long since = knock == null ? SHAKES : level.getGameTime() - knock.at;
        if (since < 0 || since >= SHAKES || Math.abs(knock.y - y) > 40)
            return 0;
        return Mth.lerp(Mth.smoothstep(Math.min(1, (float) since / STARTS)), knock.before, knock.hard) * Math.pow(1 - (double) since / SHAKES, 2);
    }

    public static Vec3 of(Level level, double rope, Vec3 at) {
        double y = at.y;
        if (level.dimension() != Level.END)
            return Vec3.ZERO;
        // not in a shaft through the island
        double free = Mth.clamp(Mth.inverseLerp(y, DepthLight.FEET, -25), 0, 1);
        if (free == 0)
            return Vec3.ZERO;
        double time = level.getGameTime() % 1728000 / 20.0 * Math.TAU;
        double calm = Math.min(CALM_MOST, rope * CALM) * free;
        Vec3 wind = EndWeather.slowWind(level, at);
        double blown = Math.min(BLOWN_MOST, rope * BLOWN) * free;
        double knocked = 1.8 * knocked(level, y) * Math.min(1, rope / 30) * free;
        double there = Math.sin(time / THERE), across = Math.sin(time / ACROSS + 1.3);
        return new Vec3(calm * there + knocked * Math.sin(time / 3.4) + blown * (wind.x * (0.75 + 0.4 * there) - wind.z * 0.3 * across), 0,
            0.7 * calm * across + knocked * Math.sin(time / 4.3) + blown * (wind.z * (0.75 + 0.4 * there) + wind.x * 0.3 * across));
    }

    /** Whether it runs along a vacuum line, which holds it. Deployers that lay the line reach 2 blocks. */
    public static boolean isGuided(Level level, AABB hangs) {
        for (BlockPos pos : BlockPos.betweenClosed(hangs.inflate(2, 0, 2)))
            if (level.getBlockState(pos).is(PressureBlocks.VACUUM_LINE))
                return true;
        return false;
    }

    /** Degrees it tips when it is so far off the middle. */
    public static float tip(double off) {
        return Mth.clamp((float) off * TIPS, -TIPS_MOST, TIPS_MOST);
    }
}
