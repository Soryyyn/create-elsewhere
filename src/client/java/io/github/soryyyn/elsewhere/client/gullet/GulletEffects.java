package io.github.soryyyn.elsewhere.client.gullet;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.BehaviourType;
import io.github.soryyyn.elsewhere.client.gullet.SoakedPackage.Pose;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GulletDrop;
import io.github.soryyyn.elsewhere.gullet.GulletLanding;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.registry.ElsewhereSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * A Gloam Gullet on the client: the specks circling into its open pool, the packages that fall into it and out of its
 * underside, and the rings that run over both. {@link GloamGulletRenderer} draws the last two.
 */
public class GulletEffects extends BlockEntityBehaviour<GloamGulletBlockEntity> {
    public static final BehaviourType<GulletEffects> TYPE = new BehaviourType<>();
    private static final int RING_TICKS = 16;
    /** In degrees, over the whole way in, the way the pool turns. */
    private static final float SPIN = -300;
    /** How long a package that falls in alone takes to reach the middle. */
    private static final int CENTRED_TICKS = 11;
    /** How long one takes that falls in with others: all of it, and to where it goes under. */
    private static final int QUICK_TICKS = 15, STRAIGHT_TICKS = 6;
    /** How far from the middle of the pool packages go under and come up at most, in pixels. */
    private static final double REACH = 11;
    private static final float QUICK_POOL = 9;
    /** How long a package that fell in takes to lose the speed it fell with. */
    private static final int PLUNGE_TICKS = 11;
    private static final double MAX_SPEED = 16, MIN_FALL = 2;
    private static final int SPECK_TICKS = 8, COMET_TICKS = 34;
    private static final int BURST_SPECKS = 16, SHED_SPECKS = 2;
    /** How high the middle of a package is before it sinks in, in pixels: alone, and with others. */
    private static final float HOVERING = 22, OVER_POOL = 17;
    private static final double NEAR_POOL = 28;
    /** The top of the pool, in blocks. */
    private static final double POOL = 12 / 16.0;
    /** The one on the underside, in pixels. */
    private static final float POOL_BOTTOM = 1;
    private static final GloamPassing.Pool PASSING = new GloamPassing.Pool(12, 18),
        QUICK_PASSING = new GloamPassing.Pool(12, QUICK_POOL);
    private static final int DARK = 0xFF151026, VIOLET = 0xFF2B195B, BRIGHT = 0xFF6A48C4;
    private static final int[] STREAKS = {0xFFF773DB, 0xFF81F7B0, 0xFF8BDCF7, 0xFFF3AF7B};

    /**
     * A ring on the pool.
     *
     * @param size 1 is as wide as the pool
     * @param from where its middle is while it is small, in pixels from the middle of the pool
     * @param lift  keeps two rings from being drawn at the same height, in blocks
     * @param below on the Gullet's underside
     */
    record Ring(float size, Vec3 from, int colour, float lift, boolean below) {
    }

    private record Ripple(int since, Vec3 from, int colour, boolean inward, boolean below) {
    }

    /**
     * A package on its way from where it was.
     *
     * @param from    its middle, in pixels from the bottom of the Gullet's middle
     * @param motion  it had there, in pixels a tick
     * @param turning how fast it turned there, in degrees a tick
     */
    private record Moving(ItemStack stack, int since, Vec3 from, Vec3 motion, float turn, float turning, float size) {
        /** How many ticks' worth of the motion it had it has gone on for, as it slows to a stop. */
        private static float carried(float ticks) {
            float left = Mth.clamp(1 - ticks / PLUNGE_TICKS, 0, 1);
            return PLUNGE_TICKS / 3f * (1 - left * left * left);
        }

        Vec3 carriedTo(float now) {
            return from.add(motion.scale(carried(now - since)));
        }

        float turnedTo(float now) {
            return turn + turning * carried(now - since);
        }

        Pose pose(Vec3 pos, float turn, float size, float now) {
            float ticks = now - since;
            float tall = 1 + 0.06f * Mth.sin(ticks * 0.75f) * (float) Math.exp(-ticks / 5);
            return new Pose(pos, turn, size / Mth.sqrt(tall), size * tall);
        }
    }

    /**
     * A package on its way into the pool.
     *
     * @param under where it goes under, from the middle
     * @param quick others are on their way too: it goes in where it fell
     */
    private record Sinking(Moving moving, Vec3 under, boolean quick) {
        /** How long it still falls until it is near the pool. Only then Gloam takes it. */
        float falling() {
            return quick ? (float) Math.max(0, (moving.from.y - NEAR_POOL) / fall()) : 0;
        }

        double fall() {
            return Math.max(-moving.motion.y, MIN_FALL);
        }

        /** When it starts to sink. */
        float sinks() {
            return quick ? falling() + (float) GloamPassing.SINK_TICK * QUICK_TICKS / GloamPassing.IN_TICKS
                : GloamPassing.SINK_TICK;
        }

        int ticks() {
            return quick ? QUICK_TICKS + Mth.ceil(falling()) : GloamPassing.IN_TICKS;
        }
    }

    /** How far down the Gloam has drained from a package that falls out, 1 being at the end. */
    private static final float CLEAN = 0.8f;

    private record Dropping(GulletDrop drop, int since) {
    }

    private final List<Sinking> sinking = new ArrayList<>();
    private final List<Dropping> dropping = new ArrayList<>();
    private int ticks;
    private int seenLandings = -1, seenDrops = -1, seenSent, seenReceived;
    private final List<Ripple> ripples = new ArrayList<>();
    private boolean wasOpen;

    public GulletEffects(GloamGulletBlockEntity gullet) {
        super(gullet);
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    /** As soon as the packet is here and not with the next tick: the package's entity goes with the next packet. */
    @Override
    public void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        if (!clientPacket || !(getLevel() instanceof ClientLevel))
            return;
        boolean hasSent = seenLandings >= 0 && blockEntity.sent() != seenSent;
        startRings();
        startLandings();
        startDrops();
        if (hasSent)
            soundSent();
    }

    /** The server sends a package as it lands. It is heard when the last one that landed sinks in, if one still has to. */
    private void soundSent() {
        int delay = 0;
        if (!sinking.isEmpty())
            delay = Math.max(0, Math.round(sinking.getLast().sinks()) - (ticks - sinking.getLast().moving.since));
        Vec3 middle = Vec3.atCenterOf(blockEntity.center());
        Minecraft.getInstance().getSoundManager().playDelayed(new SimpleSoundInstance(ElsewhereSounds.GLOAM_GULLET_SEND,
            SoundSource.BLOCKS, 0.4f, 1, RandomSource.create(), middle.x, middle.y, middle.z), delay);
    }

    List<Ring> rings(float partialTick) {
        List<Ring> rings = new ArrayList<>();
        for (Ripple ripple : ripples) {
            float done = (ticks + partialTick - ripple.since) / RING_TICKS;
            if (done < 0 || done >= 1)
                continue;
            float run = ripple.inward ? (1 - done) * (1 - done) : 1 - (1 - done) * (1 - done);
            float shown = ripple.inward ? Math.min(1, 4 * done) * (1 - done * done * done) : 1 - done;
            rings.add(new Ring(Mth.lerp(run, 0.12f, 1), ripple.from, ARGB.srgbLerp(shown, DARK, ripple.colour),
                0.002f * rings.size(), ripple.below));
        }
        return rings;
    }

    private void startRipple(int delay, Vec3 from, int colour, boolean inward) {
        ripples.add(new Ripple(ticks + delay, from, colour, inward, false));
    }

    /** The packages going in, {@code middle} being the middle of the Gullet's floor. */
    List<GloamPassing> sinking(float partialTick, Vec3 middle, int light) {
        return sinking.stream().map(in -> {
            float now = ticks + partialTick - in.moving.since;
            if (!in.quick)
                return new GloamPassing(in.moving.stack, true, now, alonePose(in.moving, now), PASSING, middle, light);
            return new GloamPassing(in.moving.stack, true, (now - in.falling()) * GloamPassing.IN_TICKS / QUICK_TICKS,
                quickPose(in, now), QUICK_PASSING, middle.add(in.under.scale(1 / 16.0)), light);
        }).toList();
    }

    /** The packages falling out below. */
    List<SoakedPackage> dropping(float partialTick, Vec3 middle, int light) {
        return dropping.stream().map(out -> {
            float done = Math.min(1, (ticks + partialTick - out.since) / out.drop.ticks());
            float size = out.drop.onto() ? Mth.lerp(done, 1, GloamGulletBlockEntity.CARRIED_SIZE / SoakedPackage.SIZE) : 1;
            float half = PackageItem.getHeight(out.drop.stack()) * 8 * SoakedPackage.SIZE * size;
            return new SoakedPackage(out.drop.stack(), new Pose(new Vec3(0, height(out.drop, done, half), 0), 0, size, size),
                1 - Mth.clamp((done - 0.3f) / (CLEAN - 0.3f), 0, 1), middle, light);
        }).toList();
    }

    /** How high the middle of a package that falls out is, in pixels, {@code half} being half as tall as it is. */
    private static double height(GulletDrop drop, float done, float half) {
        return Mth.lerp(done * done, POOL_BOTTOM + GloamPassing.UNDER, half - 16 * drop.depth());
    }

    /** It floats to the middle, turning faster and faster. It never goes up. */
    private static Pose alonePose(Moving in, float ticks) {
        float now = in.since + ticks, centred = Mth.smoothstep(Math.min(1, ticks / CENTRED_TICKS));
        Vec3 from = in.carriedTo(now);
        double height = Mth.lerp(centred, from.y, Math.min(from.y, HOVERING));
        float done = ticks / GloamPassing.IN_TICKS;
        return in.pose(from.multiply(1, 0, 1).scale(1 - centred).add(0, height, 0),
            in.turnedTo(now) + SPIN * done * done, Mth.lerp(centred, in.size, 1), now);
    }

    /** It falls on as it fell and goes under where it should, from where this is measured. */
    private static Pose quickPose(Sinking sinking, float ticks) {
        Moving in = sinking.moving;
        float now = in.since + ticks, there = Mth.smoothstep(Math.min(1, ticks / (STRAIGHT_TICKS + sinking.falling())));
        double fallen = in.from.y - sinking.fall() * ticks;
        Vec3 off = in.carriedTo(now).subtract(sinking.under).multiply(1, 0, 1).scale(1 - there);
        return in.pose(off.add(0, Math.max(Math.min(in.from.y, OVER_POOL), fallen), 0), in.turnedTo(now),
            Mth.lerp(there, in.size, 1), now);
    }

    @Override
    public void tick() {
        Level level = getLevel();
        if (level == null || !level.isClientSide())
            return;
        if (blockEntity.isVirtual())
            startLandings();
        boolean open = blockEntity.status().isOpen();
        ticks++;
        ripples.removeIf(ripple -> ticks - ripple.since >= RING_TICKS);
        if (open && !wasOpen)
            startRipple(0, Vec3.ZERO, VIOLET, false);
        wasOpen = open;
        for (Sinking in : sinking)
            if (in.ticks() - (ticks - in.moving.since) == (in.quick ? QUICK_TICKS : GloamPassing.IN_TICKS) / 4)
                startRipple(0, in.under, STREAKS[level.getRandom().nextInt(STREAKS.length)], false);
        sinking.removeIf(in -> ticks - in.moving.since >= in.ticks());
        dropping.removeIf(out -> ticks - out.since >= out.drop.ticks());
        for (Dropping out : dropping) {
            float done = (float) (ticks - out.since) / out.drop.ticks();
            if (done < CLEAN)
                shed(level, SHED_SPECKS, height(out.drop, done, 4) / 16, 0.3, 0.03);
        }
        if (!open)
            return;
        if (level.getGameTime() % SPECK_TICKS == 0)
            addFromRim(level, ElsewhereParticleTypes.GLOAM_PULL, false);
        if (level.getGameTime() % SPECK_TICKS == SPECK_TICKS / 2)
            addFromRim(level, ElsewhereParticleTypes.GLOAM_PULL, true);
        if (level.getGameTime() % COMET_TICKS == 0)
            addFromRim(level, ElsewhereParticleTypes.GLOAM_COMET, false);
    }

    /** Goes on from where this client saw each package last: the server is a few ticks ahead. */
    private void startLandings() {
        for (GulletLanding landing : unseen(blockEntity.lastLandings(), blockEntity.landings(), seenLandings))
            fallIn(landing);
        seenLandings = blockEntity.landings();
    }

    public void fallIn(GulletLanding landing) {
        Moving fell = fell(getLevel(), landing);
        boolean quick = !sinking.isEmpty();
        Vec3 under = !quick ? Vec3.ZERO : new Vec3(Mth.clamp(fell.from.x + 2 * fell.motion.x, -REACH, REACH), 0,
            Mth.clamp(fell.from.z + 2 * fell.motion.z, -REACH, REACH));
        sinking.add(new Sinking(fell, under, quick));
        startRipple(0, under, VIOLET, true);
    }

    private void startDrops() {
        for (GulletDrop drop : unseen(blockEntity.lastDrops(), blockEntity.drops(), seenDrops))
            fallOut(drop);
        seenDrops = blockEntity.drops();
    }

    public void fallOut(GulletDrop drop) {
        dropping.add(new Dropping(drop, ticks));
        ripples.add(new Ripple(ticks, Vec3.ZERO, BRIGHT, false, true));
        shed(getLevel(), BURST_SPECKS, 0, 0.2, 0.08);
    }

    /** Those of {@code last} that came after the first {@code seen}, {@code count} being how many there were in all. */
    private static <T> List<T> unseen(List<T> last, int count, int seen) {
        return seen < 0 ? List.of() : last.subList(Math.max(0, last.size() - Math.max(0, count - seen)), last.size());
    }

    /**
     * What arrives stays in the pool, and only rings tell of it. With something below that takes it they are only on the
     * underside: on top they would look as if it came out there.
     */
    public void arrive() {
        int colour = STREAKS[getLevel().getRandom().nextInt(STREAKS.length)];
        for (boolean below : new boolean[] {false, true}) {
            if (!below && blockEntity.hasOutlet())
                continue;
            ripples.add(new Ripple(ticks, Vec3.ZERO, colour, false, below));
            ripples.add(new Ripple(ticks + 4, Vec3.ZERO, BRIGHT, false, below));
        }
    }

    private void startRings() {
        if (seenLandings >= 0 && blockEntity.received() != seenReceived)
            arrive();
        if (seenLandings >= 0 && blockEntity.sent() != seenSent && sinking.isEmpty())
            startRipple(0, Vec3.ZERO, BRIGHT, true);
        seenReceived = blockEntity.received();
        seenSent = blockEntity.sent();
    }

    private Moving fell(Level level, GulletLanding sent) {
        Vec3 bottom = Vec3.atBottomCenterOf(blockEntity.center());
        float half = PackageItem.getHeight(sent.stack()) / 2;
        Entity entity = level.getEntity(sent.entity());
        if (entity instanceof EjectorItemEntity thrown && !thrown.isAlive() && thrown.launcher != null) {
            Vec3 now = thrown.getLaunchedItemLocation(thrown.progress);
            // where EjectorItemEntityRenderer draws it
            Vec3 middle = now.subtract(bottom).add(0, GloamGulletBlockEntity.CARRIED_SIZE * half - 3 / 16.0, -1 / 16.0);
            return fell(sent.stack(), middle, thrown.getLaunchedItemLocation(thrown.progress + 1).subtract(now),
                thrown.progress * 20, 20, GloamGulletBlockEntity.CARRIED_SIZE);
        }
        if (entity instanceof PackageEntity box) {
            // an entity is drawn on its way from where it was a tick ago
            Vec3 old = new Vec3(box.xo, box.yo, box.zo);
            return fell(sent.stack(), old.subtract(bottom).add(0, half, 0), box.position().subtract(old),
                -90 - box.getYRot(), 0, 1);
        }
        return fell(sent.stack(), sent.pos().add(-0.5, sent.size() * half, -0.5), sent.motion(), -90 - sent.yaw(), 0,
            sent.size());
    }

    private Moving fell(ItemStack stack, Vec3 middle, Vec3 motion, float turn, float turning, float size) {
        Vec3 speed = motion.scale(16);
        if (speed.length() > MAX_SPEED)
            speed = speed.normalize().scale(MAX_SPEED);
        Vec3 from = middle.scale(16);
        // no deeper than where it hovers, or it would have to come up again
        double room = Math.max(0, from.y - HOVERING) / Moving.carried(PLUNGE_TICKS);
        if (speed.y < -room)
            speed = new Vec3(speed.x, -room, speed.z);
        return new Moving(stack, ticks, from, speed, turn, turning, size / SoakedPackage.SIZE);
    }

    /** Specks round the middle, {@code off} from it, that fly outwards and down, {@code height} blocks up the Gullet. */
    private void shed(Level level, int count, double height, double off, double speed) {
        RandomSource random = level.getRandom();
        Vec3 middle = Vec3.atBottomCenterOf(blockEntity.center()).add(0, Math.min(height, -0.03), 0);
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Mth.TWO_PI, x = Math.cos(angle), z = Math.sin(angle),
                fast = speed * (0.4 + random.nextDouble());
            level.addParticle(ElsewhereParticleTypes.GLOAM_SHED, middle.x + x * off, middle.y, middle.z + z * off,
                x * fast, -0.04 - random.nextDouble() * 0.08, z * fast);
        }
    }

    /** A particle that circles in from near the rim, close to the pool on top or the one {@code below}. */
    private void addFromRim(Level level, SimpleParticleType type, boolean below) {
        RandomSource random = level.getRandom();
        double angle = random.nextDouble() * Mth.TWO_PI, from = 0.8 + random.nextDouble() * 0.5;
        Vec3 off = new Vec3(Math.cos(angle) * from, 0.07 + random.nextDouble() * 0.05, Math.sin(angle) * from);
        if (below)
            off = off.multiply(1, -1, 1);
        Vec3 start = Vec3.atBottomCenterOf(blockEntity.center()).add(0, below ? POOL_BOTTOM / 16 - 0.05 : POOL, 0).add(off);
        level.addParticle(type, start.x, start.y, start.z, -off.x, -off.y, -off.z);
    }
}
