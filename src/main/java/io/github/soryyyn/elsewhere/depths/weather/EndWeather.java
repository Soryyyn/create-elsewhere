package io.github.soryyyn.elsewhere.depths.weather;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** What the weather of the End is, and until when. Clear is a weather too. */
public record EndWeather(Kind kind, long from, long until, int seed) {
    public enum Kind implements StringRepresentable {
        CLEAR(200), COMET_SHOWER(200), PRESSURE_WIND(160), BLACK_FROST(300);

        static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        /** How long it takes to come and to go, in ticks. */
        final int fade;

        Kind(int fade) {
            this.fade = fade;
        }


        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final Codec<EndWeather> CODEC = RecordCodecBuilder.create(fields -> fields.group(
        Kind.CODEC.fieldOf("kind").forGetter(EndWeather::kind), Codec.LONG.fieldOf("from").forGetter(EndWeather::from),
        Codec.LONG.fieldOf("until").forGetter(EndWeather::until), Codec.INT.fieldOf("seed").forGetter(EndWeather::seed)
    ).apply(fields, EndWeather::new));
    private static final StreamCodec<ByteBuf, EndWeather> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.idMapper(i -> Kind.values()[i], Kind::ordinal), EndWeather::kind, ByteBufCodecs.VAR_LONG, EndWeather::from,
        ByteBufCodecs.VAR_LONG, EndWeather::until, ByteBufCodecs.VAR_INT, EndWeather::seed, EndWeather::new);
    static final AttachmentType<EndWeather> WEATHER = AttachmentRegistry.create(CreateElsewhere.asResource("weather"),
        builder -> builder.persistent(CODEC).syncWith(STREAM_CODEC, AttachmentSyncPredicate.all()));

    /** Called once, before anybody joins: a client is only sent what was registered by then. */
    static void init() {
    }

    /** From this strength on a Black Frost freezes. */
    public static final float FREEZES = 0.6f;

    /** How strong this weather is there now, from 0 to 1. */
    public static float strength(Level level, Kind kind, float partialTicks) {
        return kind(level) == kind ? strength(level, partialTicks) : 0;
    }

    /** How strong the weather is there now, whichever it is. */
    public static float strength(Level level, float partialTicks) {
        EndWeather now = level.dimension() == Level.END ? level.getAttached(WEATHER) : null;
        if (now == null || now.kind == Kind.CLEAR)
            return 0;
        float time = level.getGameTime() + partialTicks;
        return Mth.clamp(Math.min(time - now.from, now.until - time) / now.kind.fade, 0, 1);
    }

    /** For how many ticks a Black Frost has been hard enough to freeze, or 0 while it is not. */
    public static float frozenFor(Level level, float partialTicks) {
        EndWeather now = level.dimension() == Level.END ? level.getAttached(WEATHER) : null;
        if (now == null || now.kind != Kind.BLACK_FROST || strength(level, partialTicks) < FREEZES)
            return 0;
        return level.getGameTime() + partialTicks - now.from - FREEZES * now.kind.fade;
    }

    public static Kind kind(Level level) {
        EndWeather now = level.dimension() == Level.END ? level.getAttached(WEATHER) : null;
        return now == null ? Kind.CLEAR : now.kind;
    }

    /** Where the comets of this shower fall to: all the same way, so that they seem to come from one place in the sky. */
    public static Vec3 fall(Level level) {
        float turned = (seed(level) & 1023) / 1024f * Mth.TWO_PI;
        return new Vec3(Mth.cos(turned) * 0.55, -1, Mth.sin(turned) * 0.55).normalize();
    }

    public static int seed(Level level) {
        EndWeather now = level.getAttached(WEATHER);
        return now == null ? 0 : now.seed;
    }

    /** A gust can come in each turn of so many ticks, at any moment of it. First it howls, then it blows. */
    private static final int GUSTS = 320, HOWLS = 40, BLOWS = 60, HOLDS = 30;
    /** Its dust closes in so many ticks before it howls, and takes as many to clear. */
    private static final int DUSTY = 60;
    /** Gusts move over the land: so many blocks a tick. */
    private static final double PACE = 0.6;

    /** Where the wind blows to. It stays the same until the wind is over. */
    public static Vec3 windward(Level level) {
        float turned = (seed(level) & 1023) / 1024f * Mth.TWO_PI;
        return new Vec3(Mth.cos(turned), 0, Mth.sin(turned));
    }

    /** The ticks, as they count here: every gust comes later the further the wind has to go. */
    private static double here(Level level, Vec3 at, float partialTicks) {
        return level.getGameTime() + (double) partialTicks - at.dot(windward(level)) / PACE;
    }

    /** The tick that gust begins to howl, of those that count where it is. Every other turn, one in two stays away. */
    private static long begins(Level level, long gust) {
        int dice = Mth.murmurHash3Mixer((int) gust * 31 + seed(level));
        if ((gust & 1) == 1 && (dice & 256) == 0)
            return Long.MAX_VALUE / 2;
        return gust * GUSTS + DUSTY + Math.floorMod(dice, 100);
    }

    /** Which gust is the one that comes next, or is here now, or was the last. */
    public static long gustAt(Level level, Vec3 at, float partialTicks) {
        return (long) Math.floor(here(level, at, partialTicks) / GUSTS);
    }

    /** How far that gust still has to go until it is here, or how far past this place it is if less than 0. */
    public static double front(Level level, long gust, Vec3 at, float partialTicks) {
        return (begins(level, gust) + HOWLS - here(level, at, partialTicks)) * PACE;
    }

    /** Ticks since the howl began, or less than 0. */
    private static float since(Level level, Vec3 at, float partialTicks) {
        return (float) (here(level, at, partialTicks) - begins(level, gustAt(level, at, partialTicks)));
    }

    /** How hard a gust shoves now, from 0 to 1. Between gusts one can walk. */
    public static float gust(Level level, Vec3 at, float partialTicks) {
        float strength = strength(level, Kind.PRESSURE_WIND, partialTicks);
        if (strength < 0.3f)
            return 0;
        float since = since(level, at, partialTicks) - HOWLS;
        return since <= 0 || since >= BLOWS ? 0 : strength * Mth.clamp(Math.min(since / 6, (BLOWS - since) / 14), 0, 1);
    }

    /** How thick the dust of a gust is, from 0 to 1. */
    public static float dust(Level level, Vec3 at, float partialTicks) {
        float strength = strength(level, Kind.PRESSURE_WIND, partialTicks);
        if (strength < 0.3f)
            return 0;
        float since = since(level, at, partialTicks);
        return strength * Mth.smoothstep(Mth.clamp(Math.min((since + DUSTY) / (DUSTY + HOWLS), 1 - (since - HOWLS - BLOWS) / DUSTY), 0, 1));
    }

    /** How hard the wind draws its breath before a gust, from 0 to 1. Then, for a moment, nothing moves. */
    public static float breath(Level level, Vec3 at, float partialTicks) {
        float strength = strength(level, Kind.PRESSURE_WIND, partialTicks), since = since(level, at, partialTicks);
        return strength < 0.3f || since <= 0 || since >= HOLDS ? 0 : strength * since / HOLDS;
    }

    /** Whether that moment is now. */
    public static boolean isStill(Level level, Vec3 at) {
        float since = since(level, at, 0);
        return since >= HOLDS && since < HOWLS && strength(level, Kind.PRESSURE_WIND, 0) >= 0.3f;
    }

    /** How far over the sky the dark of a gust has come, from 0 to 1, and how far the light after it. */
    public static Vec2 dark(Level level, Vec3 at, float partialTicks) {
        if (strength(level, Kind.PRESSURE_WIND, partialTicks) < 0.3f)
            return Vec2.ZERO;
        float since = since(level, at, partialTicks);
        return new Vec2(Mth.clamp((since + DUSTY) / (DUSTY + HOLDS), 0, 1), Mth.clamp((since - HOWLS - BLOWS) / DUSTY, 0, 1));
    }

    /** How loud it howls, from 0 to 1: louder and louder before a gust, so that there is time to hold on. */
    public static float howl(Level level, Vec3 at, float partialTicks) {
        float strength = strength(level, Kind.PRESSURE_WIND, partialTicks);
        if (strength == 0)
            return 0;
        float since = since(level, at, partialTicks);
        float rises = strength < 0.3f || since <= 0 ? 0 : since < HOWLS ? since / HOWLS : Mth.clamp(1 - (since - HOWLS - BLOWS) / 25, 0, 1);
        return strength * (0.25f + 0.75f * rises * rises);
    }

    /** Where the wind blows and how hard: up to 1.1 in a gust. */
    public static Vec3 wind(Level level, Vec3 at, float partialTicks) {
        return wind(level, partialTicks, gust(level, at, partialTicks));
    }

    /** The wind for something heavy on a rope, which follows a gust slowly. */
    public static Vec3 slowWind(Level level, Vec3 at) {
        float gust = 0;
        for (int before = 0; before <= 32; before += 4)
            gust += gust(level, at, -before) / 9;
        return wind(level, 0, gust);
    }

    private static Vec3 wind(Level level, float partialTicks, float gust) {
        float strength = strength(level, Kind.PRESSURE_WIND, partialTicks);
        if (strength == 0)
            return Vec3.ZERO;
        float time = (level.getGameTime() % 24000 + partialTicks) / 20;
        return windward(level).scale(strength * (0.3f + 0.06f * Mth.sin(time * 1.7f)) + 0.75f * gust);
    }
}
