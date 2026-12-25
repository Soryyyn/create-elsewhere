package io.github.soryyyn.elsewhere.client.depths.pressure.imploder;

import io.github.soryyyn.elsewhere.depths.pressure.imploder.Act;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * What an Imploder looks like at a tick of what it does, in pixels of its block: the belt's top is at -3, the belt runs along x.
 *
 * <p>A steel tunnel over the belt that never moves itself. A door drops out of its roof at each end and rattles in its rails, harder
 * and harder while the vacuum pulls, is dead still for a moment, is sucked inward once, and opens again. The one at the other end
 * does the same right after it.
 */
final class ImploderLook {
    static final float LOW = -5, HIGH = 16, CEILING = 10, WALL = 2, BELT_TOP = -3, PIECE = 4;
    /** How high the foot of an open door is: it shows a little under the ceiling, a package just fits under it. */
    private static final float RESTS = 9.5F;
    /** Pixels a door shakes in and out of the tunnel as it starts to pull, and how many more at the end. */
    private static final float SHAKES = 0.2F, MORE = 0.7F;
    /** How much of that it hops off the belt, and how much it shakes from side to side. */
    private static final float HOPS = 0.6F, ASIDE = 0.35F;
    private static final Door OPEN = new Door(RESTS, 0, 0);

    /** Where a door is: how high its foot is, how far it is inside its place at the mouth, and how far off its middle across the belt. */
    record Door(float foot, float in, float aside) {
        private Door to(Door next, float part) {
            return new Door(Mth.lerp(part, foot, next.foot), Mth.lerp(part, in, next.in), Mth.lerp(part, aside, next.aside));
        }
    }

    /**
     * {@code window}: how the piece of Stabilized Matter in its walls looks: -1 none there, 0 at rest, 1 to 3 brighter and brighter.
     * {@code inside}: how much light there is between the doors, 0 to 2.
     */
    record Frame(Door west, Door east, int window, int inside) {
        /** Between this one and the next, with the light of the next. */
        Frame to(Frame next, float part) {
            return new Frame(west.to(next.west, part), east.to(next.east, part), next.window, next.inside);
        }
    }

    private ImploderLook() {
    }

    private static float hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535F;
    }

    /** -1 or 1: on which side of the tunnel corner piece {@code i} is along that axis. */
    static int side(int i, int axis) {
        return (i >> axis & 1) == 0 ? -1 : 1;
    }

    static float corner(int i, int axis) {
        return side(i, axis) > 0 ? HIGH : axis == 1 ? LOW : 0;
    }

    static Frame frame(@Nullable Act act, int tick, boolean loaded) {
        if (act == null)
            return new Frame(OPEN, OPEN, loaded ? 0 : -1, 0);
        float glow = glow(act, tick);
        int window = glow <= 0 ? loaded ? 0 : -1 : glow < 0.4F ? 1 : glow < 0.8F ? 2 : 3;
        return new Frame(door(act, tick, 1), door(act, tick, 4), window, glow < 0.25F ? 0 : glow < 0.8F ? 1 : 2);
    }

    /** From 0 as the doors start to fall to 1 as the package comes apart or together, and slowly out again. */
    private static float glow(Act act, int tick) {
        return tick < act.falls ? 0 : tick < act.implodes + 5 ? Math.min(1, (tick - act.falls + 1F) / (act.implodes - act.falls))
            : 1 - (tick - act.implodes - 4F) / (act.ends - act.implodes - 4);
    }

    /** Each door rattles on its own: {@code salt} tells the two apart. */
    private static Door door(Act act, int tick, int salt) {
        float strain = act.strain(tick);
        float shake = strain == 0 ? 0 : SHAKES + MORE * strain;
        shake += Math.max(knock(tick - act.knock1, 3), knock(tick - act.knock2, 4)) * 0.4F;
        float in = tick < act.shut || tick >= act.opens ? 0 : tick < act.knock1 ? 0.3F : tick < act.knock2 ? 0.6F : tick < act.implodes ? 0.9F : 0.4F;
        in += knock(tick - act.implodes, 4) * 2.2F;
        float hop = Math.abs(jolt(tick, salt + 1, shake * HOPS)) + knock(tick - act.shut - 1, 2) * 0.7F;
        return new Door(foot(act, tick) + hop, in + jolt(tick, salt, shake), jolt(tick, salt + 2, shake * ASIDE));
    }

    /** It falls faster and faster, and comes up fast at first, a little too far. */
    private static float foot(Act act, int tick) {
        float down = Mth.square(Mth.clamp((tick - act.falls + 1F) / Act.FALLS, 0, 1));
        if (tick >= act.opens)
            down = (float) Math.pow(1 - Mth.clamp((tick - act.opens + 1F) / Act.RISES, 0, 1), 2);
        return Mth.lerp(down, RESTS, BELT_TOP + 0.02F);
    }

    /** How far the matter has turned into the package that it makes: 0 for not at all to 3, and 4 for all of it. */
    static int turned(int tick) {
        int open = tick - Act.GETS.opens;
        return open < 3 ? 0 : Math.min(4, 1 + (open - 3) / 2);
    }

    private static float jolt(int tick, int salt, float by) {
        return (hash(tick, salt) - 0.5F) * 2 * by;
    }

    /** 1 at the tick of a knock, 0 so many ticks later. */
    private static float knock(int since, int lasts) {
        return since < 0 || since >= lasts ? 0 : 1 - since / (float) lasts;
    }
}
