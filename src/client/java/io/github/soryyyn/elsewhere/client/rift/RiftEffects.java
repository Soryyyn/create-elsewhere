package io.github.soryyyn.elsewhere.client.rift;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.blockEntity.behaviour.BehaviourType;
import io.github.soryyyn.elsewhere.registry.ElsewhereParticleTypes;
import io.github.soryyyn.elsewhere.rift.GloamRiftBlockEntity;
import io.github.soryyyn.elsewhere.rift.RiftInventory;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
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
    /** In degrees, over the whole way in or out. */
    private static final float SPIN = 540;
    private static final int SPECK_TICKS = 8;
    /** How high the middle of a package is, in pixels: hovering over the pool, and just under its surface. */
    private static final float HOVERING = 22, SUNK = 11;
    /** The top of the pool, in blocks. */
    private static final double POOL = 12 / 16.0;

    /**
     * A package over the pool.
     *
     * @param height of its middle, in pixels
     * @param turn   in degrees
     * @param gloam  how far it has taken on the pool's colour, 0 to 1
     */
    record Pose(ItemStack stack, float height, float turn, float size, float gloam) {
    }

    private record Moving(ItemStack stack, int since) {
    }

    private @Nullable Moving sinking, rising;
    /** Taken out, or making room for the next one to arrive. */
    private @Nullable Moving leaving;
    private ItemStack resting = ItemStack.EMPTY;
    private int restingSince;
    private int ticks;
    private int rippleTicks = RIPPLE_TICKS;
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

    List<Pose> poses(float partialTick) {
        float now = ticks + partialTick;
        float hovering = HOVERING + 0.6f * Mth.sin((getLevel().getGameTime() % 80 + partialTick) / 80 * Mth.TWO_PI);
        List<Pose> poses = new ArrayList<>();
        if (sinking != null) {
            float done = Mth.clamp((now - sinking.since) / SINK_TICKS, 0, 1);
            poses.add(pose(sinking.stack, done * done, done, hovering));
        }
        if (leaving != null)
            poses.add(new Pose(leaving.stack, hovering, 0,
                1 - Mth.clamp((now - leaving.since) / APPEAR_TICKS, 0, 1), 0));
        if (rising != null) {
            float left = 1 - Mth.clamp((now - rising.since) / RISE_TICKS, 0, 1);
            poses.add(pose(rising.stack, left * left, -left, hovering));
        } else if (!resting.isEmpty())
            poses.add(new Pose(resting, hovering, 0,
                overshoot(Mth.clamp((now - restingSince) / APPEAR_TICKS, 0, 1)), 0));
        return poses;
    }

    /** A package {@code gone} of the way into the pool: it spins faster, shrinks and darkens the deeper it is. */
    private static Pose pose(ItemStack stack, float gone, float spin, float hovering) {
        return new Pose(stack, Mth.lerp(gone, hovering, SUNK), SPIN * spin * Math.abs(spin), 1 - 0.85f * gone,
            Math.min(1, 1.2f * Mth.sqrt(gone)));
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
            rippleTicks = 0;
        wasOpen = open;
        tickPassing();
        tickResting();
        if (open && level.getGameTime() % SPECK_TICKS == 0)
            addSpeck(level, Vec3.atBottomCenterOf(blockEntity.center()).add(0, POOL, 0));
    }

    private void tickPassing() {
        if (sinking != null && ticks - sinking.since == TOUCH_TICK)
            rippleTicks = 0;
        if (sinking != null && ticks - sinking.since >= SINK_TICKS)
            sinking = null;
        if (leaving != null && ticks - leaving.since >= APPEAR_TICKS)
            leaving = null;
        if (rising != null && ticks - rising.since >= RISE_TICKS) {
            resting = rising.stack;
            restingSince = ticks - APPEAR_TICKS;
            rising = null;
        }
        int passes = blockEntity.passes();
        if (seenPasses >= 0 && passes != seenPasses) {
            Moving passing = new Moving(blockEntity.passing(), ticks);
            if (blockEntity.passingIn())
                sinking = passing;
            else {
                if (!resting.isEmpty())
                    leaving = new Moving(resting, ticks);
                rising = passing;
                rippleTicks = 0;
            }
            resting = ItemStack.EMPTY;
        }
        seenPasses = passes;
    }

    private void tickResting() {
        if (sinking != null || rising != null)
            return;
        ItemStack next = nextResting();
        if (ItemStack.matches(next, resting))
            return;
        if (!resting.isEmpty())
            leaving = new Moving(resting, ticks);
        resting = next;
        restingSince = ticks;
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

    private static void addSpeck(ClientLevel level, Vec3 pool) {
        RandomSource random = level.getRandom();
        double angle = random.nextDouble() * Mth.TWO_PI, from = 1.1 + random.nextDouble() * 0.7;
        double x = Math.cos(angle) * from, y = 0.2 + random.nextDouble() * 0.4, z = Math.sin(angle) * from;
        level.addParticle(ElsewhereParticleTypes.GLOAM_PULL, pool.x + x, pool.y + y, pool.z + z, -x, -y, -z);
    }
}
