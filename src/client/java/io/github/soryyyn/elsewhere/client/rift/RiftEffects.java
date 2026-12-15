package io.github.soryyyn.elsewhere.client.rift;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.BehaviourType;
import io.github.soryyyn.elsewhere.client.rift.RiftPackage.Pose;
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
    /** The tick of a package's way in that its last cubes go through the pool. */
    private static final int TOUCH_TICK = 31;
    private static final int APPEAR_TICKS = 6, RING_TICKS = 16;
    /** In degrees, over the whole way in or out, the way the pool turns. */
    private static final float SPIN = -300;
    /** How far a package on its way in sinks towards the pool, in pixels, and how long it takes to reach the middle. */
    private static final float DIP = 4.5f;
    private static final int CENTRED_TICKS = 11;
    /** How long a package that fell in takes to float to the middle, and to lose the speed it fell with. */
    private static final int SETTLE_TICKS = 14, PLUNGE_TICKS = 11;
    private static final double MAX_SPEED = 16;
    private static final int SPECK_TICKS = 8, COMET_TICKS = 34, JETS = 14;
    /** How high the middle of a hovering package is, in pixels. */
    private static final float HOVERING = 22;
    /** The top of the pool, in blocks. */
    private static final double POOL = 12 / 16.0;
    private static final RiftPackage.Pool CUBES = new RiftPackage.Pool(12, 12);
    private static final int DARK = 0xFF151026, VIOLET = 0xFF2B195B;
    private static final int[] STREAKS = {0xFFF773DB, 0xFF81F7B0, 0xFF8BDCF7, 0xFFF3AF7B};

    private enum Way {
        NONE, IN, OUT
    }

    /**
     * A package over the pool.
     *
     * @param now  the ticks since it set off
     * @param pose where it is so many ticks after it set off
     */
    record Shape(ItemStack stack, Way way, float now, Function<Float, Pose> pose) {
        RiftPackage draw(Vec3 middle, int light) {
            return way == Way.NONE ? RiftPackage.whole(stack, pose.apply(now), middle, light)
                : RiftPackage.passing(stack, way == Way.IN, now, pose, CUBES, middle, light);
        }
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

        Pose pose(Vec3 pos, float turn, float size, float now) {
            float ticks = now - jolted;
            float tall = ticks < 0 ? 1 : 1 + 0.06f * Mth.sin(ticks * 0.75f) * (float) Math.exp(-ticks / 5);
            return new Pose(pos, turn, size / Mth.sqrt(tall), size * tall);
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
        for (Moving in : sinking)
            shapes.add(new Shape(in.stack, Way.IN, now - in.since, ticks -> sinkingPose(in, ticks)));
        if (leaving != null) {
            Moving out = leaving;
            shapes.add(new Shape(out.stack, Way.NONE, now,
                at -> out.pose(out.from, out.turn, out.size * (1 - done(out, at, APPEAR_TICKS)), at)));
        }
        if (rising != null) {
            Moving out = rising;
            shapes.add(new Shape(out.stack, Way.OUT, now - out.since, ticks -> risingPose(out, ticks)));
        } else if (resting != null) {
            Moving still = resting;
            shapes.add(new Shape(still.stack, Way.NONE, now, at -> restingPose(still, at)));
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

    /** It floats to the middle and sinks towards the pool, turning faster and faster. It never goes up. */
    private static Pose sinkingPose(Moving in, float ticks) {
        float now = in.since + ticks, centred = Mth.smoothstep(Math.min(1, ticks / CENTRED_TICKS));
        Vec3 from = in.carriedTo(now);
        double height = Mth.lerp(centred, from.y, Math.min(from.y, HOVERING))
            - DIP * Mth.smoothstep(Math.min(1, ticks / TOUCH_TICK));
        float done = ticks / RiftPackage.IN_TICKS;
        return in.pose(from.multiply(1, 0, 1).scale(1 - centred).add(0, height, 0),
            in.turnedTo(now) + SPIN * done * done, Mth.lerp(centred, in.size, 1), now);
    }

    /** Where the cubes of an arriving package build it: it slows to a stop as it rises to where it hovers. */
    private static Pose risingPose(Moving out, float ticks) {
        float now = out.since + ticks, left = 1 - Math.min(1, ticks / RiftPackage.OUT_TICKS);
        return out.pose(hovering(now).add(0, -DIP * Mth.smoothstep(left), 0), -SPIN * left * left, 1, now);
    }

    private Pose restingPose(Moving moving, float now) {
        if (!restingFell)
            return moving.pose(hovering(now), 0, overshoot(done(moving, now, APPEAR_TICKS)), now);
        float done = Mth.smoothstep(done(moving, now, SETTLE_TICKS));
        return moving.pose(moving.carriedTo(now).lerp(hovering(now), done), moving.turnedTo(now),
            Mth.lerp(done, moving.size, 1), now);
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
        return new Moving(stack, ticks, from, speed, turn, turning, size / RiftPackage.SIZE, ticks);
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
                rising = new Moving(blockEntity.passing(), ticks, Vec3.ZERO, Vec3.ZERO, 0, 0, 1,
                    ticks + RiftPackage.OUT_TICKS - 2);
                burst(level);
                startRipple(RiftPackage.OUT_TICKS - 5, Vec3.ZERO, STREAKS[level.getRandom().nextInt(STREAKS.length)], false);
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
        sinking.removeIf(in -> ticks - in.since >= RiftPackage.IN_TICKS);
        if (leaving != null && ticks - leaving.since >= APPEAR_TICKS)
            leaving = null;
        if (rising != null && ticks - rising.since >= RiftPackage.OUT_TICKS) {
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
