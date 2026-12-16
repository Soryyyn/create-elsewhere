package io.github.soryyyn.elsewhere.client.gullet;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.BehaviourType;
import io.github.soryyyn.elsewhere.ElsewhereConfig;
import io.github.soryyyn.elsewhere.client.gullet.SoakedPackage.Pose;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GulletInventory;
import io.github.soryyyn.elsewhere.gullet.GulletLanding;
import java.util.ArrayList;
import java.util.List;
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
 * A Gloam Gullet on the client: the specks circling into its open pool, the packages over the pool, and the rings that run
 * over the pool when a package goes through it. {@link GloamGulletRenderer} draws the last two.
 */
public class GulletEffects extends BlockEntityBehaviour<GloamGulletBlockEntity> {
    public static final BehaviourType<GulletEffects> TYPE = new BehaviourType<>();
    private static final int LEAVE_TICKS = 6, DIVE_TICKS = 10, RING_TICKS = 16;
    /** In degrees, over the whole way in or out, the way the pool turns. */
    private static final float SPIN = -300;
    /** How long a package on its way in takes to reach the middle. */
    private static final int CENTRED_TICKS = 11;
    /** How long a package that fell in takes to float to the middle, and to lose the speed it fell with. */
    private static final int SETTLE_TICKS = ElsewhereConfig.GULLET_SETTLE_TICKS, PLUNGE_TICKS = 11;
    private static final double MAX_SPEED = 16;
    /** How far from the middle packages wait while another goes through, along both sides, in pixels. */
    private static final double ASIDE = 15;
    private static final int SPECK_TICKS = 8, COMET_TICKS = 34;
    /** How high the middle of a hovering package is, in pixels. */
    private static final float HOVERING = 22;
    /** The top of the pool, in blocks. */
    private static final double POOL = 12 / 16.0;
    private static final GloamPassing.Pool PASSING = new GloamPassing.Pool(12, 18);
    private static final int DARK = 0xFF151026, VIOLET = 0xFF2B195B, BRIGHT = 0xFF6A48C4;
    private static final int[] STREAKS = {0xFFF773DB, 0xFF81F7B0, 0xFF8BDCF7, 0xFFF3AF7B};

    enum Way {
        NONE, IN, OUT
    }

    /**
     * A package over the pool.
     *
     * @param now the ticks since it set off
     */
    record Shape(ItemStack stack, Way way, float now, Pose pose) {
        GloamPassing passing(Vec3 middle, int light) {
            return new GloamPassing(stack, way == Way.IN, now, pose, PASSING, middle, light);
        }

        SoakedPackage whole(Vec3 middle, int light) {
            return new SoakedPackage(stack, pose, 0, middle, light);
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
     * @param from    its middle, in pixels from the bottom of the Gullet's middle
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

    /** A package that fell in while another was there, over the corner of the pool it waits at. */
    private record Waiting(Moving moving, Vec3 corner) {
    }

    private final List<Waiting> waiting = new ArrayList<>();
    private final List<Moving> sinking = new ArrayList<>();
    private @Nullable Moving rising;
    /** Taken out, or making room for the next one to arrive. */
    private @Nullable Moving leaving;
    /** Whether the one leaving stays in the Gullet: it dives into the pool and comes up again when its turn comes. */
    private boolean dives;
    private @Nullable Moving resting;
    private boolean restingFell;
    private int ticks;
    private int seenLandings = -1;
    private final List<Ripple> ripples = new ArrayList<>();
    private int seenPasses = -1;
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
            shapes.add(new Shape(in.stack, Way.IN, now - in.since, sinkingPose(in, now - in.since)));
        for (Waiting next : waiting)
            shapes.add(new Shape(next.moving.stack, Way.NONE, now, fallenPose(next.moving, next.corner, now)));
        if (leaving != null) {
            float gone = done(leaving, now, LEAVE_TICKS);
            shapes.add(new Shape(leaving.stack, Way.NONE, now, dives
                ? leaving.pose(dived(leaving.from, Mth.smoothstep(gone)), leaving.turn, leaving.size, now)
                : leaving.pose(leaving.from, leaving.turn, leaving.size * (1 - gone), now)));
        }
        if (rising != null)
            shapes.add(new Shape(rising.stack, Way.OUT, now - rising.since, risingPose(rising, now - rising.since)));
        else if (resting != null)
            shapes.add(new Shape(resting.stack, Way.NONE, now, restingPose(resting, now)));
        return shapes;
    }

    /** Where a package waits; it bobs a little. */
    private static Vec3 hovering(float now) {
        return new Vec3(0, HOVERING + 0.6f * Mth.sin(now / 80 * Mth.TWO_PI), 0);
    }

    private static float done(Moving moving, float now, int ticks) {
        return Mth.clamp((now - moving.since) / ticks, 0, 1);
    }

    /** It floats to the middle, turning faster and faster. It never goes up. */
    private static Pose sinkingPose(Moving in, float ticks) {
        float now = in.since + ticks, centred = Mth.smoothstep(Math.min(1, ticks / CENTRED_TICKS));
        Vec3 from = in.carriedTo(now);
        double height = Mth.lerp(centred, from.y, Math.min(from.y, HOVERING));
        float done = ticks / GloamPassing.IN_TICKS;
        return in.pose(from.multiply(1, 0, 1).scale(1 - centred).add(0, height, 0),
            in.turnedTo(now) + SPIN * done * done, Mth.lerp(centred, in.size, 1), now);
    }

    /** It turns slower and slower until it hovers. */
    private static Pose risingPose(Moving out, float ticks) {
        float now = out.since + ticks, left = 1 - Math.min(1, ticks / GloamPassing.OUT_TICKS);
        return out.pose(hovering(now), -SPIN * left * left, 1, now);
    }

    private Pose restingPose(Moving moving, float now) {
        if (!restingFell)
            return moving.pose(dived(hovering(now), square(1 - done(moving, now, DIVE_TICKS))), 0, 1, now);
        return fallenPose(moving, Vec3.ZERO, now);
    }

    /** It floats to where it hovers, {@code off} from the middle. */
    private static Pose fallenPose(Moving moving, Vec3 off, float now) {
        float done = Mth.smoothstep(done(moving, now, SETTLE_TICKS));
        return moving.pose(moving.carriedTo(now).lerp(hovering(now).add(off), done), moving.turnedTo(now),
            Mth.lerp(done, moving.size, 1), now);
    }

    /** @param deep 0 is at {@code pos}, 1 out of sight under the pool */
    private static Vec3 dived(Vec3 pos, float deep) {
        return new Vec3(pos.x, Mth.lerp(deep, pos.y, PASSING.height() - GloamPassing.UNDER), pos.z);
    }

    private static float square(float part) {
        return part * part;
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
        tickWaiting();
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
        GulletLanding sent = blockEntity.landing();
        if (seenLandings >= 0 && landings != seenLandings && sent != null) {
            Moving fell = fell(level, sent);
            startRipple(0, fell.from, VIOLET, true);
            Vec3 corner = freeCorner(fell.from);
            if (resting == null && rising == null && sinking.isEmpty()) {
                resting = fell;
                restingFell = true;
            } else if (corner != null)
                waiting.add(new Waiting(fell, corner));
            else
                sinking.add(fell);
        }
        seenLandings = landings;
    }

    /** The corner nearest to {@code from} that no package waits at, or null. */
    private @Nullable Vec3 freeCorner(Vec3 from) {
        Vec3 nearest = null;
        for (int x = -1; x <= 1; x += 2)
            for (int z = -1; z <= 1; z += 2) {
                Vec3 corner = new Vec3(x * ASIDE, 0, z * ASIDE);
                if (waiting.stream().noneMatch(other -> other.corner.equals(corner)) && (nearest == null
                    || corner.distanceToSqr(from) < nearest.distanceToSqr(from)))
                    nearest = corner;
            }
        return nearest;
    }

    private Moving fell(ClientLevel level, GulletLanding sent) {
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
        return new Moving(stack, ticks, from, speed, turn, turning, size / SoakedPackage.SIZE, ticks);
    }

    private void startPassing(ClientLevel level) {
        int passes = blockEntity.passes();
        if (seenPasses >= 0 && passes != seenPasses) {
            risen();
            if (blockEntity.passingIn()) {
                sinking.add(resting == null || !ItemStack.isSameItemSameComponents(resting.stack, blockEntity.passing())
                    ? still(blockEntity.passing(), hovering(ticks), 0, 1) : goOn(resting));
                for (int delay : new int[] {0, 4, 8})
                    startRipple(delay, Vec3.ZERO, BRIGHT, true);
            } else {
                leave();
                rising = new Moving(blockEntity.passing(), ticks, Vec3.ZERO, Vec3.ZERO, 0, 0, 1,
                    ticks + GloamPassing.OUT_TICKS - 2);
                startRipple(1, Vec3.ZERO, BRIGHT, false);
                startRings(level, 12);
            }
            resting = null;
        }
        seenPasses = passes;
    }

    private void tickPassing(ClientLevel level) {
        for (Moving in : sinking)
            if (ticks - in.since == GloamPassing.GONE_TICK)
                startRings(level, 0);
        sinking.removeIf(in -> ticks - in.since >= GloamPassing.IN_TICKS);
        if (leaving != null && ticks - leaving.since >= LEAVE_TICKS)
            leaving = null;
        if (rising != null && ticks - rising.since >= GloamPassing.OUT_TICKS)
            risen();
    }

    private void risen() {
        if (rising != null)
            rest(rising.stack, ticks - DIVE_TICKS, rising.jolted);
        rising = null;
    }

    /** The next one floats to the middle as soon as the pool has closed over the last. */
    private void tickWaiting() {
        waiting.removeIf(next -> !holds(next.moving.stack));
        if (waiting.isEmpty() || resting != null || rising != null
            || sinking.stream().anyMatch(in -> ticks - in.since < GloamPassing.GONE_TICK))
            return;
        Waiting next = waiting.removeFirst();
        Pose pose = fallenPose(next.moving, next.corner, ticks);
        resting = new Moving(next.moving.stack, ticks, pose.pos(), Vec3.ZERO, pose.turn(), 0, pose.width(),
            next.moving.jolted);
        restingFell = true;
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
        dives = holds(resting.stack);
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

    private boolean holds(ItemStack stack) {
        for (int slot = 0; slot < GulletInventory.SIZE; slot++)
            if (ItemStack.matches(blockEntity.inventory.getItem(slot), stack))
                return true;
        return false;
    }

    /** The package that arrived last, else the next to be sent. */
    private ItemStack nextResting() {
        GulletInventory inventory = blockEntity.inventory;
        for (int slot = GulletInventory.SIZE - 1; slot >= GulletInventory.ARRIVED; slot--)
            if (!inventory.getItem(slot).isEmpty())
                return inventory.getItem(slot);
        return inventory.waitingSlots().stream().findFirst().map(inventory::getItem).orElse(ItemStack.EMPTY);
    }

    /** Three rings that run from the middle to the rim, the first in colour. */
    private void startRings(ClientLevel level, int delay) {
        startRipple(delay, Vec3.ZERO, STREAKS[level.getRandom().nextInt(STREAKS.length)], false);
        startRipple(delay + 4, Vec3.ZERO, BRIGHT, false);
        startRipple(delay + 8, Vec3.ZERO, BRIGHT, false);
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
