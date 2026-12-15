package io.github.soryyyn.elsewhere.client.rift;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.logistics.box.PackageEntity;
import com.zurrtum.create.content.logistics.box.PackageItem;
import com.zurrtum.create.foundation.blockEntity.behaviour.BehaviourType;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import io.github.soryyyn.elsewhere.rift.RiftInventory;
import io.github.soryyyn.elsewhere.rift.RiftLanding;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A Gloam Rift on the client: the specks circling into its open pool, the packages over the pool, and the ripple that
 * runs over the pool when a package goes through it. {@link GloamRiftRenderer} draws the last two.
 */
public class RiftEffects extends BlockEntityBehaviour<GloamRiftBlockEntity> {
    public static final BehaviourType<RiftEffects> TYPE = new BehaviourType<>();
    /** Shorter than the time between two packages, so that the next one has time to appear. */
    private static final int SINK_TICKS = 32, RISE_TICKS = 26;
    /** The tick of a package's way in that it touches the pool. */
    private static final int TOUCH_TICK = 25;
    private static final int APPEAR_TICKS = 6, RIPPLE_TICKS = 14;
    /** In degrees, over the whole way in or out: round itself and round the middle, both the way the pool turns. */
    private static final float SPIN = -540, SWIRL = 130;
    private static final float LEAN = 28, STRETCH = 0.6f;
    private static final int SPLASH = 4;
    /** How long a package that fell in takes to float to the middle, and to lose the speed it fell with. */
    private static final int SETTLE_TICKS = 14, PLUNGE_TICKS = 9;
    private static final double MAX_SPEED = 7;
    private static final int SPECK_TICKS = 8;
    /** How high the middle of a package is, in pixels: hovering over the pool, and just under its surface. */
    private static final float HOVERING = 22, SUNK = 11, HOP = 5;
    /** The top of the pool, in blocks. */
    private static final double POOL = 12 / 16.0;

    /**
     * A package over the pool.
     *
     * @param size 1 is hovering
     * @param gone how far it is into the pool, 0 to 1
     */
    record Pose(ItemStack stack, Vec3 pos, float turn, float size, float gone) {
        Pose(ItemStack stack, Vec3 pos, float turn, float size) {
            this(stack, pos, turn, size, 0);
        }

        float lean() {
            return LEAN * gone;
        }

        float stretch() {
            return 1 + STRETCH * gone;
        }

        /** How far it has taken on the pool's colour, 0 to 1. */
        float gloam() {
            return Math.min(1, 1.2f * Mth.sqrt(gone));
        }
    }

    /**
     * A package on its way from where it was.
     *
     * @param from   its middle, in pixels from the bottom of the Rift's middle
     * @param motion it had there, in pixels a tick
     */
    private record Moving(ItemStack stack, int since, Vec3 from, Vec3 motion, float turn, float size) {
        /** How far the motion it had still carries it, less and less. */
        Vec3 carried(float ticks) {
            float left = Mth.clamp(1 - ticks / PLUNGE_TICKS, 0, 1);
            return motion.scale(ticks * left * left);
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
    /** The packages over the pool as this client saw them last, by entity id: the server is a few ticks ahead. */
    private final Map<Integer, RiftLanding> falling = new HashMap<>();
    private int rippleTicks = RIPPLE_TICKS;
    private Vec3 rippleFrom = Vec3.ZERO;
    private int seenPasses = -1;
    private boolean wasOpen;

    public RiftEffects(GloamRiftBlockEntity rift) {
        super(rift);
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    /** How far the ripple has run from the middle to the rim, 0 to 1, or -1 without one. */
    float ripple(float partialTick) {
        return rippleTicks >= RIPPLE_TICKS ? -1 : (rippleTicks + partialTick) / RIPPLE_TICKS;
    }

    /** Where the ripple started, in pixels from the middle. */
    Vec3 rippleFrom() {
        return rippleFrom;
    }

    private void startRipple(Vec3 from) {
        rippleTicks = 0;
        rippleFrom = from;
    }

    List<Pose> poses(float partialTick) {
        // the entity is gone as soon as the packet is here, so the next frame needs the package, not the next tick
        tickLanding();
        tickPassing();
        float now = ticks + partialTick;
        List<Pose> poses = new ArrayList<>();
        sinking.forEach(in -> poses.add(sinkingPose(in, now)));
        if (leaving != null)
            poses.add(new Pose(leaving.stack, leaving.from, leaving.turn,
                leaving.size * (1 - done(leaving, now, APPEAR_TICKS))));
        if (rising != null)
            poses.add(risingPose(rising, now));
        else if (resting != null)
            poses.add(restingPose(resting, now));
        return poses;
    }

    /** Where a package waits; it bobs a little. */
    private Vec3 hovering(float now) {
        return new Vec3(0, HOVERING + 0.6f * Mth.sin(now / 80 * Mth.TWO_PI), 0);
    }

    private static float done(Moving moving, float now, int ticks) {
        return Mth.clamp((now - moving.since) / ticks, 0, 1);
    }

    /** It is drawn round the middle, spins faster, shrinks and darkens the deeper it is. */
    private static Pose sinkingPose(Moving in, float now) {
        float done = done(in, now, SINK_TICKS), gone = done * done;
        Vec3 pos = in.from.lerp(new Vec3(0, SUNK, 0), gone).add(in.carried(now - in.since));
        return new Pose(in.stack, pos.yRot(-SWIRL * gone * Mth.DEG_TO_RAD), in.turn + SPIN * gone,
            in.size * (1 - 0.85f * gone), gone);
    }

    /** A package going in, backwards, with a hop over the place where it hovers. */
    private Pose risingPose(Moving out, float now) {
        float left = 1 - done(out, now, RISE_TICKS), gone = left * left;
        double hop = HOP * 6.75 * (1 - left) * (1 - left) * left;
        return new Pose(out.stack, hovering(now).lerp(out.from, gone).add(0, hop, 0), -SPIN * gone,
            1 - 0.85f * gone, gone);
    }

    private Pose restingPose(Moving moving, float now) {
        if (!restingFell)
            return new Pose(moving.stack, hovering(now), 0, overshoot(done(moving, now, APPEAR_TICKS)));
        float done = Mth.smoothstep(done(moving, now, SETTLE_TICKS));
        return new Pose(moving.stack, moving.from.lerp(hovering(now), done).add(moving.carried(now - moving.since)),
            moving.turn, Mth.lerp(done, moving.size, 1));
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
        rippleTicks++;
        if (open && !wasOpen)
            startRipple(Vec3.ZERO);
        wasOpen = open;
        tickLanding();
        tickPassing();
        tickResting();
        tickFalling(level);
        if (open && level.getGameTime() % SPECK_TICKS == 0) {
            RandomSource random = level.getRandom();
            double angle = random.nextDouble() * Mth.TWO_PI, from = 1.1 + random.nextDouble() * 0.7;
            addSpeck(level, Math.cos(angle) * from, 0.2 + random.nextDouble() * 0.4, Math.sin(angle) * from);
        }
    }

    private void tickLanding() {
        int landings = blockEntity.landings();
        RiftLanding sent = blockEntity.landing();
        if (seenLandings >= 0 && landings != seenLandings && sent != null) {
            RiftLanding seen = falling.getOrDefault(sent.entity(), sent);
            Vec3 middle = seen.pos().add(-0.5, PackageItem.getHeight(sent.stack()) / 2, -0.5).scale(16);
            Vec3 motion = sent.motion().scale(16);
            if (motion.length() > MAX_SPEED)
                motion = motion.normalize().scale(MAX_SPEED);
            Moving fell = new Moving(sent.stack(), ticks, middle, motion, -90 - seen.yaw(),
                1 / GloamRiftRenderer.PACKAGE_SIZE);
            startRipple(middle);
            splash(middle);
            if (resting == null && rising == null) {
                resting = fell;
                restingFell = true;
            } else
                sinking.add(fell);
        }
        seenLandings = landings;
    }

    private void tickPassing() {
        if (sinking.stream().anyMatch(in -> ticks - in.since == TOUCH_TICK))
            startRipple(Vec3.ZERO);
        sinking.removeIf(in -> ticks - in.since >= SINK_TICKS);
        if (leaving != null && ticks - leaving.since >= APPEAR_TICKS)
            leaving = null;
        if (rising != null && ticks - rising.since >= RISE_TICKS) {
            rest(rising.stack, ticks - APPEAR_TICKS);
            rising = null;
        }
        int passes = blockEntity.passes();
        if (seenPasses >= 0 && passes != seenPasses) {
            if (blockEntity.passingIn())
                sinking.add(resting == null ? still(blockEntity.passing(), hovering(ticks), 0, 1) : goOn(resting));
            else {
                leave();
                rising = still(blockEntity.passing(), new Vec3(0, SUNK, 0), 0, 1);
                startRipple(Vec3.ZERO);
            }
            resting = null;
        }
        seenPasses = passes;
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
            rest(next, ticks);
    }

    private void rest(ItemStack stack, int since) {
        resting = new Moving(stack, since, Vec3.ZERO, Vec3.ZERO, 0, 1);
        restingFell = false;
    }

    private void leave() {
        if (resting == null)
            return;
        Pose pose = restingPose(resting, ticks);
        leaving = still(resting.stack, pose.pos, pose.turn, pose.size);
    }

    private Moving still(ItemStack stack, Vec3 pos, float turn, float size) {
        return new Moving(stack, ticks, pos, Vec3.ZERO, turn, size);
    }

    /** The resting package from where it is, as fast as it is. */
    private Moving goOn(Moving resting) {
        float moment = 0.01f;
        Pose pose = restingPose(resting, ticks), next = restingPose(resting, ticks + moment);
        return new Moving(resting.stack, ticks, pose.pos, next.pos.subtract(pose.pos).scale(1 / moment), pose.turn,
            pose.size);
    }

    private void tickFalling(ClientLevel level) {
        falling.clear();
        Vec3 corner = Vec3.atLowerCornerOf(blockEntity.center());
        AABB overPool = new AABB(blockEntity.center()).inflate(1, 0, 1).expandTowards(0, 2, 0);
        for (PackageEntity box : level.getEntitiesOfClass(PackageEntity.class, overPool))
            falling.put(box.getId(), new RiftLanding(box.getId(), box.box, box.position().subtract(corner),
                box.getDeltaMovement(), box.getYRot()));
    }

    /** The package that arrived last, else the next to be sent. */
    private ItemStack nextResting() {
        RiftInventory inventory = blockEntity.inventory;
        for (int slot = RiftInventory.SIZE - 1; slot >= RiftInventory.ARRIVED; slot--)
            if (!inventory.getItem(slot).isEmpty())
                return inventory.getItem(slot);
        int next = inventory.nextWaiting();
        return next < 0 ? ItemStack.EMPTY : inventory.getItem(next);
    }

    /** A few specks flung up round {@code from}, which the pool draws in again. */
    private void splash(Vec3 from) {
        if (!(getLevel() instanceof ClientLevel level))
            return;
        RandomSource random = level.getRandom();
        for (int i = 0; i < SPLASH; i++) {
            double angle = (i + random.nextDouble()) / SPLASH * Mth.TWO_PI, out = 0.4 + random.nextDouble() * 0.25;
            addSpeck(level, from.x / 16 + Math.cos(angle) * out, 0.25 + random.nextDouble() * 0.45,
                from.z / 16 + Math.sin(angle) * out);
        }
    }

    /** A speck that circles in from this far off the middle of the pool. */
    private void addSpeck(ClientLevel level, double x, double y, double z) {
        Vec3 pool = Vec3.atBottomCenterOf(blockEntity.center()).add(0, POOL, 0);
        level.addParticle(ElsewhereParticleTypes.GLOAM_PULL, pool.x + x, pool.y + y, pool.z + z, -x, -y, -z);
    }
}
