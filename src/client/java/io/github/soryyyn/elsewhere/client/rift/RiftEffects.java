package io.github.soryyyn.elsewhere.client.rift;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.BehaviourType;
import io.github.soryyyn.elsewhere.client.rift.WarpedPackage.Pose;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import io.github.soryyyn.elsewhere.rift.RiftInventory;
import io.github.soryyyn.elsewhere.rift.RiftLanding;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A Gloam Rift on the client: the specks circling into its open pool, the packages over the pool, and the rings that run
 * over the pool when a package goes through it. {@link GloamRiftRenderer} draws the last two.
 */
public class RiftEffects extends BlockEntityBehaviour<GloamRiftBlockEntity> {
    public static final BehaviourType<RiftEffects> TYPE = new BehaviourType<>();
    /** Shorter than the time between two packages, so that the next one has time to appear. */
    private static final int SINK_TICKS = 36, RISE_TICKS = 30;
    /** The tick of a package's way in that most of it goes through the pool. */
    private static final int TOUCH_TICK = 26;
    private static final int APPEAR_TICKS = 6, RING_TICKS = 16;
    /** In degrees, over the whole way in or out: round itself and round the middle, both the way the pool turns. */
    private static final float SPIN = -540, SWIRL = 420;
    /** How far from the middle the way in and out swings, in pixels. */
    private static final float SWING = 9;
    /** How many ticks the bottom of a package is ahead of its top on the way in, and behind it on the way out. */
    private static final float LEAD = 7, LAG = 7;
    /** How much of that lead the turning round itself takes part in: all of it would wring the package to a thread. */
    private static final float TWIST = 0.45f;
    /** How long a package that fell in takes to float to the middle, and to lose the speed it fell with. */
    private static final int SETTLE_TICKS = 14, PLUNGE_TICKS = 11;
    private static final double MAX_SPEED = 16;
    private static final int SPECK_TICKS = 8, COMET_TICKS = 34, JETS = 14;
    /** How high the middle of a package is, in pixels: hovering over the pool, and just under its surface. */
    private static final float HOVERING = 22, SUNK = 11, HOP = 5;
    /** The top of the pool, in blocks. */
    private static final double POOL = 12 / 16.0;
    private static final int DARK = 0xFF151026, VIOLET = 0xFF2B195B;
    private static final int[] STREAKS = {0xFFF773DB, 0xFF81F7B0, 0xFF8BDCF7, 0xFFF3AF7B};

    /** A package over the pool, and how each height of it is drawn, from 0 at its bottom to 1 at its top. */
    record Shape(ItemStack stack, Function<Float, Pose> at) {
    }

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
     * @param jolted  when it was caught or popped out, and began to wobble
     */
    private record Moving(ItemStack stack, int since, Vec3 from, Vec3 motion, float turn, float turning, float size,
                          int jolted) {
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

        Pose pose(Vec3 pos, float turn, float size, float gloam, float now) {
            float ticks = now - jolted;
            float tall = ticks < 0 ? 1 : 1 + 0.16f * Mth.sin(ticks * 0.75f) * (float) Math.exp(-ticks / 8);
            return new Pose(pos, turn, size / Mth.sqrt(tall), size * tall, gloam);
        }
    }

    private final List<Moving> sinking = new ArrayList<>();
    private @Nullable Moving rising;
    /** Taken out, or making room for the next one to arrive. */
    private @Nullable Moving leaving;
    private @Nullable Moving resting;
    private boolean restingFell;
    private int ticks;
    private int seenLandings = -1;
    private final List<Ripple> ripples = new ArrayList<>();
    private int seenPasses = -1;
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
        startLanding(level);
        startPassing(level);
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

    List<Shape> shapes(float partialTick) {
        float now = ticks + partialTick;
        List<Shape> shapes = new ArrayList<>();
        for (Moving in : sinking) {
            float lead = LEAD * Mth.smoothstep(Math.min(1, done(in, now, SINK_TICKS) / 0.7f));
            shapes.add(new Shape(in.stack, height -> sinkingPose(in, now, lead * (1 - height))));
        }
        if (leaving != null) {
            Moving out = leaving;
            Pose pose = out.pose(out.from, out.turn, out.size * (1 - done(out, now, APPEAR_TICKS)), 0, now);
            shapes.add(new Shape(out.stack, height -> pose));
        }
        if (rising != null) {
            Moving out = rising;
            float lag = LAG * (1 - Mth.smoothstep(done(out, now, RISE_TICKS)));
            shapes.add(new Shape(out.stack, height -> risingPose(out, now, -lag * (1 - height))));
        } else if (resting != null) {
            Pose pose = restingPose(resting, now);
            shapes.add(new Shape(resting.stack, height -> pose));
        }
        return shapes;
    }

    /** Where a package waits; it bobs a little. */
    private static Vec3 hovering(float now) {
        return new Vec3(0, HOVERING + 0.6f * Mth.sin(now / 80 * Mth.TWO_PI), 0);
    }

    private static float done(Moving moving, float now, int ticks) {
        return Mth.clamp((now - moving.since) / ticks, 0, 1);
    }

    /** Away from the middle and back, without a jerk at either end. */
    private static double swing(float done) {
        double out = Math.sin(Math.PI * done);
        return SWING * out * out;
    }

    /** Shrinks early, so that it isn't larger for being pulled long. */
    private static float shrunk(float gone) {
        return 1 - 0.95f * (float) Math.pow(gone, 1.2);
    }

    /** It circles over the pool, faster and faster, and is sucked down into the middle. It never goes up. */
    private static Pose sinkingPose(Moving in, float now, float ahead) {
        float done = done(in, now + ahead, SINK_TICKS), gone = done * done;
        float turned = done(in, now + ahead * TWIST, SINK_TICKS);
        Vec3 from = in.carriedTo(now + ahead), flat = from.multiply(1, 0, 1);
        Vec3 out = flat.length() < 0.5 ? new Vec3(1, 0, 0) : flat.normalize();
        double height = Mth.lerp(Mth.smoothstep(Math.min(1, done / 0.5f)), from.y, Math.min(from.y, HOVERING));
        float down = Mth.smoothstep(Math.max(0, done - 0.3f) / 0.7f);
        Vec3 pos = flat.scale(1 - Mth.smoothstep(Math.min(1, done / 0.6f))).add(out.scale(swing(done))).yRot(-SWIRL * gone * Mth.DEG_TO_RAD)
            .add(0, Math.max(SUNK, Mth.lerp(down * down, height, SUNK)), 0);
        return in.pose(pos, in.turnedTo(now) + SPIN * turned * turned,
            Mth.lerp(Mth.smoothstep(Math.min(1, done / 0.3f)), in.size, 1) * shrunk(done), Math.min(1, 1.3f * gone),
            now);
    }

    /** A package going in, backwards, with a hop over the place where it hovers. */
    private static Pose risingPose(Moving out, float now, float ahead) {
        float left = 1 - done(out, now + ahead, RISE_TICKS), gone = left * left;
        float turned = 1 - done(out, now + ahead * TWIST, RISE_TICKS);
        double hop = HOP * 6.75 * (1 - left) * (1 - left) * left;
        Vec3 pos = new Vec3(swing(left), 0, 0).yRot(SWIRL * gone * Mth.DEG_TO_RAD)
            .add(hovering(now).lerp(out.from, gone)).add(0, hop, 0);
        return out.pose(pos, -SPIN * turned * turned, shrunk(left), Math.min(1, 1.3f * gone), now);
    }

    private Pose restingPose(Moving moving, float now) {
        if (!restingFell)
            return moving.pose(hovering(now), 0, overshoot(done(moving, now, APPEAR_TICKS)), 0, now);
        float done = Mth.smoothstep(done(moving, now, SETTLE_TICKS));
        return moving.pose(moving.carriedTo(now).lerp(hovering(now), done), moving.turnedTo(now),
            Mth.lerp(done, moving.size, 1), 0, now);
    }

    /** From 0 to 1, a tenth too far on the way. */
    private static float overshoot(float done) {
        float left = done - 1;
        return 1 + 2.7f * left * left * left + 1.7f * left * left;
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
        tickPassing(level);
        tickResting();
        if (!open)
            return;
        if (level.getGameTime() % SPECK_TICKS == 0)
            addFromRim(level, ElsewhereParticleTypes.GLOAM_PULL);
        if (level.getGameTime() % COMET_TICKS == 0)
            addFromRim(level, ElsewhereParticleTypes.GLOAM_COMET);
    }

    /** Goes on from where this client saw the package last: the server is a few ticks ahead. */
    private void startLanding(ClientLevel level) {
        int landings = blockEntity.landings();
        RiftLanding sent = blockEntity.landing();
        if (seenLandings >= 0 && landings != seenLandings && sent != null) {
            Moving fell = fell(level, sent);
            startRipple(0, fell.from, VIOLET, true);
            if (resting == null && rising == null) {
                resting = fell;
                restingFell = true;
            } else
                sinking.add(fell);
        }
        seenLandings = landings;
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
        return new Moving(stack, ticks, from, speed, turn, turning, size / WarpedPackage.SIZE, ticks);
    }

    private void startPassing(ClientLevel level) {
        int passes = blockEntity.passes();
        if (seenPasses >= 0 && passes != seenPasses) {
            if (blockEntity.passingIn()) {
                sinking.add(resting == null || !ItemStack.isSameItemSameComponents(resting.stack, blockEntity.passing())
                    ? still(blockEntity.passing(), hovering(ticks), 0, 1) : goOn(resting));
                for (int delay : new int[] {2, 10, 18})
                    startRipple(delay, Vec3.ZERO, VIOLET, true);
            } else {
                leave();
                rising = new Moving(blockEntity.passing(), ticks, new Vec3(0, SUNK, 0), Vec3.ZERO, 0, 0, 1,
                    ticks + RISE_TICKS / 2);
                burst(level);
                for (int i = 0; i < JETS; i++)
                    addJet(level, (i + level.getRandom().nextDouble()) / JETS * Mth.TWO_PI);
            }
            resting = null;
        }
        seenPasses = passes;
    }

    private void tickPassing(ClientLevel level) {
        for (Moving in : sinking)
            whirl(level, ticks - in.since);
        sinking.removeIf(in -> ticks - in.since >= SINK_TICKS);
        if (leaving != null && ticks - leaving.since >= APPEAR_TICKS)
            leaving = null;
        if (rising != null && ticks - rising.since >= RISE_TICKS) {
            rest(rising.stack, ticks - APPEAR_TICKS, rising.jolted);
            rising = null;
        }
    }

    private void tickResting() {
        if (rising != null || resting == null && !sinking.isEmpty())
            return;
        ItemStack next = nextResting();
        if (ItemStack.matches(next, resting == null ? ItemStack.EMPTY : resting.stack))
            return;
        leave();
        if (next.isEmpty())
            resting = null;
        else
            rest(next, ticks, ticks);
    }

    private void rest(ItemStack stack, int since, int jolted) {
        resting = new Moving(stack, since, Vec3.ZERO, Vec3.ZERO, 0, 0, 1, jolted);
        restingFell = false;
    }

    private void leave() {
        if (resting == null)
            return;
        Pose pose = restingPose(resting, ticks);
        leaving = still(resting.stack, pose.pos(), pose.turn(), pose.width());
    }

    private Moving still(ItemStack stack, Vec3 pos, float turn, float size) {
        return new Moving(stack, ticks, pos, Vec3.ZERO, turn, 0, size, ticks);
    }

    /** The resting package from where it is, as fast as it is. */
    private Moving goOn(Moving resting) {
        float moment = 0.01f;
        Pose pose = restingPose(resting, ticks), next = restingPose(resting, ticks + moment);
        float size = restingFell ? Mth.lerp(Mth.smoothstep(done(resting, ticks, SETTLE_TICKS)), resting.size, 1) : 1;
        return new Moving(resting.stack, ticks, pose.pos(), next.pos().subtract(pose.pos()).scale(1 / moment),
            pose.turn(), (next.turn() - pose.turn()) / moment, size, resting.jolted);
    }

    /** The package that arrived last, else the next to be sent. */
    private ItemStack nextResting() {
        RiftInventory inventory = blockEntity.inventory;
        for (int slot = RiftInventory.SIZE - 1; slot >= RiftInventory.ARRIVED; slot--)
            if (!inventory.getItem(slot).isEmpty())
                return inventory.getItem(slot);
        return inventory.waitingSlots().stream().findFirst().map(inventory::getItem).orElse(ItemStack.EMPTY);
    }

    /** What a package on its way in draws with it. */
    private void whirl(ClientLevel level, int done) {
        if (done == TOUCH_TICK)
            burst(level);
        if (done < TOUCH_TICK)
            addFromRim(level, ElsewhereParticleTypes.GLOAM_COMET);
    }

    /** Two rings that run from the middle to the rim. */
    private void burst(ClientLevel level) {
        startRipple(0, Vec3.ZERO, STREAKS[level.getRandom().nextInt(STREAKS.length)], false);
        startRipple(5, Vec3.ZERO, VIOLET, false);
    }

    /** A streak out of the middle to the rim, starting at this angle. */
    private void addJet(ClientLevel level, double angle) {
        Vec3 pool = pool();
        double out = 0.8 + level.getRandom().nextDouble() * 0.4;
        level.addParticle(ElsewhereParticleTypes.GLOAM_JET, pool.x, pool.y, pool.z, Math.cos(angle) * out, 0.04,
            Math.sin(angle) * out);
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
