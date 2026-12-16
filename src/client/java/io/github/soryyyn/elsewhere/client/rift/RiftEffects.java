package io.github.soryyyn.elsewhere.client.rift;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.BehaviourType;
import io.github.soryyyn.elsewhere.client.rift.RiftPackage.Pose;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import io.github.soryyyn.elsewhere.rift.RiftExit;
import io.github.soryyyn.elsewhere.rift.RiftLanding;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;

/**
 * A Gloam Rift on the client: the specks circling into its open pool, the packages that fall into it or are taken out,
 * and the rings that run over the pool. {@link GloamRiftRenderer} draws the last two.
 */
public class RiftEffects extends BlockEntityBehaviour<GloamRiftBlockEntity> {
    public static final BehaviourType<RiftEffects> TYPE = new BehaviourType<>();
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
    /** How long a package takes out, and how far it goes over the rim or up until it is gone, in pixels. */
    private static final int EXIT_TICKS = 13, EXIT_WAY = 14;
    /** How long a package that fell in takes to lose the speed it fell with. */
    private static final int PLUNGE_TICKS = 11;
    private static final double MAX_SPEED = 16, MIN_FALL = 2;
    private static final int SPECK_TICKS = 8, COMET_TICKS = 34;
    /** How high the middle of a package is before it sinks in, in pixels: alone, and with others. */
    private static final float HOVERING = 22, OVER_POOL = 17;
    private static final double NEAR_POOL = 28;
    /** The top of the pool, in blocks. */
    private static final double POOL = 12 / 16.0;
    private static final RiftPassing.Pool PASSING = new RiftPassing.Pool(12, 18),
        QUICK_PASSING = new RiftPassing.Pool(12, QUICK_POOL);
    private static final int DARK = 0xFF151026, VIOLET = 0xFF2B195B, BRIGHT = 0xFF6A48C4;
    private static final int[] STREAKS = {0xFFF773DB, 0xFF81F7B0, 0xFF8BDCF7, 0xFFF3AF7B};

    /**
     * A ring on the pool.
     *
     * @param size 1 is as wide as the pool
     * @param from where its middle is while it is small, in pixels from the middle of the pool
     * @param lift keeps two rings from being drawn at the same height, in blocks
     */
    record Ring(float size, Vec3 from, int colour, float lift) {
    }

    private record Ripple(int since, Vec3 from, int colour, boolean inward) {
    }

    /**
     * A package on its way from where it was.
     *
     * @param from    its middle, in pixels from the bottom of the Rift's middle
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

        int ticks() {
            return quick ? QUICK_TICKS + Mth.ceil(falling()) : RiftPassing.IN_TICKS;
        }
    }

    /** A package that a machine takes out: it comes up near that machine and hops over to it. */
    private record Leaving(RiftExit exit, int since) {
    }

    private final List<Sinking> sinking = new ArrayList<>();
    private final List<Leaving> leaving = new ArrayList<>();
    private int ticks;
    private int seenLandings = -1, seenExits = -1, seenSent, seenReceived;
    private final List<Ripple> ripples = new ArrayList<>();
    private boolean wasOpen;

    public RiftEffects(GloamRiftBlockEntity rift) {
        super(rift);
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    /** As soon as the packet is here and not with the next tick: the package's entity goes with the next packet. */
    @Override
    public void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        if (!clientPacket || !(getLevel() instanceof ClientLevel level))
            return;
        startRings(level);
        startLandings(level);
        startExits();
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
                0.002f * rings.size()));
        }
        return rings;
    }

    private void startRipple(int delay, Vec3 from, int colour, boolean inward) {
        ripples.add(new Ripple(ticks + delay, from, colour, inward));
    }

    /** The packages going in, {@code middle} being the middle of the Rift's floor. */
    List<RiftPassing> sinking(float partialTick, Vec3 middle, int light) {
        return sinking.stream().map(in -> {
            float now = ticks + partialTick - in.moving.since;
            if (!in.quick)
                return new RiftPassing(in.moving.stack, true, now, alonePose(in.moving, now), PASSING, middle, light);
            return new RiftPassing(in.moving.stack, true, (now - in.falling()) * RiftPassing.IN_TICKS / QUICK_TICKS,
                quickPose(in, now), QUICK_PASSING, middle.add(in.under.scale(1 / 16.0)), light);
        }).toList();
    }

    /** The packages being taken out. */
    List<RiftPackage> leaving(float partialTick, Vec3 middle, int light) {
        return leaving.stream().map(out -> {
            float done = Math.min(1, (ticks + partialTick - out.since) / EXIT_TICKS);
            float up = Mth.sin(Math.min(1, done / 0.55f) * Mth.HALF_PI);
            float away = Mth.smoothstep(Mth.clamp((done - 0.3f) / 0.7f, 0, 1));
            BlockPos block = out.exit.block();
            double height = Mth.lerp(up, PASSING.height() - RiftPassing.UNDER, HOVERING);
            Vec3 pos = new Vec3(Mth.clamp(block.getX(), -1, 1) * REACH, height, Mth.clamp(block.getZ(), -1, 1) * REACH)
                .add(out.exit.side().getUnitVec3().scale(EXIT_WAY * away));
            float size = Mth.lerp(away * away, 1, 0.35f);
            return new RiftPackage(out.exit.stack(), new Pose(pos, SPIN * 0.3f * (1 - done), size, size),
                1 - Mth.clamp((done - 0.2f) / 0.5f, 0, 1), middle, light);
        }).toList();
    }

    /** It floats to the middle, turning faster and faster. It never goes up. */
    private static Pose alonePose(Moving in, float ticks) {
        float now = in.since + ticks, centred = Mth.smoothstep(Math.min(1, ticks / CENTRED_TICKS));
        Vec3 from = in.carriedTo(now);
        double height = Mth.lerp(centred, from.y, Math.min(from.y, HOVERING));
        float done = ticks / RiftPassing.IN_TICKS;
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
        if (!(getLevel() instanceof ClientLevel level))
            return;
        boolean open = blockEntity.status().isOpen();
        ticks++;
        ripples.removeIf(ripple -> ticks - ripple.since >= RING_TICKS);
        if (open && !wasOpen)
            startRipple(0, Vec3.ZERO, VIOLET, false);
        wasOpen = open;
        for (Sinking in : sinking)
            if (in.ticks() - (ticks - in.moving.since) == (in.quick ? QUICK_TICKS : RiftPassing.IN_TICKS) / 4)
                startRipple(0, in.under, STREAKS[level.getRandom().nextInt(STREAKS.length)], false);
        sinking.removeIf(in -> ticks - in.moving.since >= in.ticks());
        leaving.removeIf(out -> ticks - out.since >= EXIT_TICKS);
        if (!open)
            return;
        if (level.getGameTime() % SPECK_TICKS == 0)
            addFromRim(level, ElsewhereParticleTypes.GLOAM_PULL);
        if (level.getGameTime() % COMET_TICKS == 0)
            addFromRim(level, ElsewhereParticleTypes.GLOAM_COMET);
    }

    /** Goes on from where this client saw each package last: the server is a few ticks ahead. */
    private void startLandings(ClientLevel level) {
        for (RiftLanding landing : unseen(blockEntity.lastLandings(), blockEntity.landings(), seenLandings)) {
            Moving fell = fell(level, landing);
            boolean quick = !sinking.isEmpty();
            Vec3 under = !quick ? Vec3.ZERO : new Vec3(Mth.clamp(fell.from.x + 2 * fell.motion.x, -REACH, REACH), 0,
                Mth.clamp(fell.from.z + 2 * fell.motion.z, -REACH, REACH));
            sinking.add(new Sinking(fell, under, quick));
            startRipple(0, under, VIOLET, true);
        }
        seenLandings = blockEntity.landings();
    }

    private void startExits() {
        for (RiftExit exit : unseen(blockEntity.lastExits(), blockEntity.exits(), seenExits)) {
            leaving.add(new Leaving(exit, ticks));
            startRipple(0, Vec3.ZERO, BRIGHT, false);
        }
        seenExits = blockEntity.exits();
    }

    /** Those of {@code last} that came after the first {@code seen}, {@code count} being how many there were in all. */
    private static <T> List<T> unseen(List<T> last, int count, int seen) {
        return seen < 0 ? List.of() : last.subList(Math.max(0, last.size() - Math.max(0, count - seen)), last.size());
    }

    /** What arrives stays in the pool, and only rings tell of it. */
    private void startRings(ClientLevel level) {
        if (seenLandings >= 0 && blockEntity.received() != seenReceived) {
            startRipple(0, Vec3.ZERO, STREAKS[level.getRandom().nextInt(STREAKS.length)], false);
            startRipple(4, Vec3.ZERO, BRIGHT, false);
        }
        if (seenLandings >= 0 && blockEntity.sent() != seenSent && sinking.isEmpty())
            startRipple(0, Vec3.ZERO, BRIGHT, true);
        seenReceived = blockEntity.received();
        seenSent = blockEntity.sent();
    }

    private Moving fell(ClientLevel level, RiftLanding sent) {
        Vec3 bottom = Vec3.atBottomCenterOf(blockEntity.center());
        float half = PackageItem.getHeight(sent.stack()) / 2;
        Entity entity = level.getEntity(sent.entity());
        if (entity instanceof EjectorItemEntity thrown && !thrown.isAlive() && thrown.launcher != null) {
            Vec3 now = thrown.getLaunchedItemLocation(thrown.progress);
            // where EjectorItemEntityRenderer draws it
            Vec3 middle = now.subtract(bottom).add(0, GloamRiftBlockEntity.CARRIED_SIZE * half - 3 / 16.0, -1 / 16.0);
            return fell(sent.stack(), middle, thrown.getLaunchedItemLocation(thrown.progress + 1).subtract(now),
                thrown.progress * 20, 20, GloamRiftBlockEntity.CARRIED_SIZE);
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
        return new Moving(stack, ticks, from, speed, turn, turning, size / RiftPackage.SIZE);
    }

    /** A particle that circles in from near the rim, low over the pool. */
    private void addFromRim(ClientLevel level, SimpleParticleType type) {
        RandomSource random = level.getRandom();
        double angle = random.nextDouble() * Mth.TWO_PI, from = 0.8 + random.nextDouble() * 0.5;
        Vec3 off = new Vec3(Math.cos(angle) * from, 0.07 + random.nextDouble() * 0.05, Math.sin(angle) * from);
        Vec3 start = pool().add(off);
        level.addParticle(type, start.x, start.y, start.z, -off.x, -off.y, -off.z);
    }

    private Vec3 pool() {
        return Vec3.atBottomCenterOf(blockEntity.center()).add(0, POOL, 0);
    }
}
