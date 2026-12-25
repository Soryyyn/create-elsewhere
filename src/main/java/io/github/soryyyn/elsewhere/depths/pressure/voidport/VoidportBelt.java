package io.github.soryyyn.elsewhere.depths.pressure.voidport;

import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.BeltSlope;
import com.zurrtum.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.logistics.box.PackageItem;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The belt under a Voidport: the piece of it right there, the belt it is part of, and which way that runs (1, -1, or 0 when it stands).
 * Places on it are blocks from the middle of the tunnel, in the direction it runs: what still comes is below 0.
 */
public record VoidportBelt(BeltBlockEntity piece, BeltBlockEntity whole, int way) {
    /** Where something stops that may not go in: its front touches the door. */
    public static final float MOUTH = -0.875F;
    private static final float[] STOPS = {MOUTH, 0};
    /** How far off a package is noticed, and from where on it is put straight, so that it fits between the walls. */
    private static final float NOTICED = 2.4F, STRAIGHT = -1.9F, PAST = 0.9F;
    /** How far in front of the middle something still is in the tunnel, and how far behind it something in its way is. */
    private static final float WITHIN = 0.8F, EXIT = 1.05F;
    private static final float SLACK = 0.01F;

    /** A package so far away, and where it wants to go. */
    record Coming(float off, String address) {
    }

    /** The one under the Voidport there, if it lies level and leads through it. */
    static @Nullable VoidportBelt under(Level level, BlockPos voidport, Direction.Axis axis) {
        BeltBlockEntity piece = BeltHelper.getSegmentBE(level, voidport.below());
        if (piece == null || piece.getBlockState().getValue(BeltBlock.SLOPE) != BeltSlope.HORIZONTAL || piece.getBeltFacing().getAxis() != axis)
            return null;
        BeltBlockEntity whole = piece.getControllerBE();
        return whole == null || whole.getInventory() == null ? null : new VoidportBelt(piece, whole, way(whole));
    }

    private static int way(BeltBlockEntity belt) {
        return Mth.sign(belt.getDirectionAwareBeltMovementSpeed());
    }

    private float off(TransportedItemStack item) {
        return (item.beltPosition - piece.index - 0.5F) * (way == 0 ? 1 : way);
    }

    /** The nearest package before the middle that wants to go, on this belt or on the one that leads onto it. */
    @Nullable Coming nearest(Predicate<ItemStack> goes) {
        Coming nearest = null;
        for (TransportedItemStack item : whole.getInventory().getTransportedItems())
            nearest = nearer(nearest, item.stack, off(item), goes);
        float before = (way > 0 ? piece.index : whole.beltLength - 1 - piece.index) + 0.5F;
        BeltBlockEntity feeder = nearest == null && before < NOTICED ? inLine(whole, way > 0 ? -1 : whole.beltLength) : null;
        BeltBlockEntity fed = feeder == null ? null : feeder.getControllerBE();
        if (fed != null && fed.getInventory() != null)
            for (TransportedItemStack item : fed.getInventory().getTransportedItems())
                nearest = nearer(nearest, item.stack, -before - (way(fed) > 0 ? fed.beltLength - item.beltPosition : item.beltPosition), goes);
        return nearest;
    }

    private static @Nullable Coming nearer(@Nullable Coming nearest, ItemStack stack, float off, Predicate<ItemStack> goes) {
        return off < -NOTICED || off > SLACK * 2 || nearest != null && nearest.off >= off || !PackageItem.isPackage(stack) || !goes.test(stack)
            ? nearest : new Coming(off, PackageItem.getAddress(stack));
    }

    /** Whether nothing is between the doors but a package in the middle with that address. */
    boolean clear(String but) {
        for (TransportedItemStack item : whole.getInventory().getTransportedItems())
            if (Math.abs(off(item)) < WITHIN && !stands(item, but))
                return false;
        return true;
    }

    /** Whether something stands in the tunnel or right behind it, so that nothing gets out: anything but a package in the middle with that address. */
    boolean stuck(String but) {
        for (TransportedItemStack item : whole.getInventory().getTransportedItems())
            if (off(item) > -WITHIN && off(item) < EXIT && item.beltPosition == item.prevBeltPosition && !stands(item, but))
                return true;
        return false;
    }

    /** Whether that is a package in the middle with that address. */
    private boolean stands(TransportedItemStack item, String address) {
        return !address.isEmpty() && Math.abs(off(item)) < 0.3F && PackageItem.isPackage(item.stack) && PackageItem.getAddress(item.stack).equals(address);
    }

    /** Whether a package is right in the middle. */
    public boolean holds() {
        for (TransportedItemStack item : whole.getInventory().getTransportedItems())
            if (Math.abs(off(item)) < 0.6F && PackageItem.isPackage(item.stack))
                return true;
        return false;
    }

    /** Takes the package with that address off the middle. */
    ItemStack take(String address) {
        TransportedItemStackHandlerBehaviour handler = BlockEntityBehaviour.get(piece, TransportedItemStackHandlerBehaviour.TYPE);
        if (handler == null)
            return ItemStack.EMPTY;
        for (TransportedItemStack item : whole.getInventory().getTransportedItems())
            if (stands(item, address)) {
                handler.handleProcessingOnItem(item, TransportedResult.removeItem());
                return item.stack.copy();
            }
        return ItemStack.EMPTY;
    }

    /** Puts it down in the middle, straight, if there is room. */
    boolean put(ItemStack stack) {
        if (!clear(""))
            return false;
        TransportedItemStack item = new TransportedItemStack(stack.copy());
        item.angle = 180;
        item.sideOffset = item.prevSideOffset = 0;
        item.beltPosition = item.prevBeltPosition = piece.index + 0.5F;
        item.insertedAt = piece.index;
        whole.getInventory().addItem(item);
        sync();
        return true;
    }

    /** Tells the clients where everything on it is. */
    void sync() {
        whole.setChanged();
        whole.sendData();
    }

    /** Whether a Voidport stops it before it gets there. If so it is put right where it stops. */
    public static boolean stops(BeltBlockEntity belt, TransportedItemStack item, float there) {
        int way = way(belt), here = Mth.floor(item.beltPosition);
        for (int piece = here - 1; piece <= here + 2; piece++)
            for (float stop : STOPS) {
                float middle = piece + 0.5F;
                if ((item.beltPosition - middle) * way > stop + SLACK || (there - middle) * way <= stop)
                    continue;
                VoidportBlockEntity voidport = over(belt, piece);
                if (voidport != null && voidport.stops(item.stack, stop == MOUTH)) {
                    item.beltPosition = middle + stop * way;
                    return true;
                }
            }
        return false;
    }

    /** Whether a package is so close to a Voidport that it has to be in the middle of the belt. Turns it straight on its way there. */
    public static boolean straightens(BeltBlockEntity belt, TransportedItemStack item) {
        if (!PackageItem.isPackage(item.stack))
            return false;
        int way = way(belt), here = Mth.floor(item.beltPosition);
        for (int piece = here - 2; piece <= here + 2; piece++) {
            float off = (item.beltPosition - piece - 0.5F) * way;
            if (off < STRAIGHT || off > PAST || over(belt, piece) == null)
                continue;
            int straight = Math.round(item.angle / 90F) * 90, most = Math.max(1, Math.round(Math.abs(belt.getDirectionAwareBeltMovementSpeed()) * 20));
            item.angle += Mth.clamp(straight - item.angle, -most, most);
            return true;
        }
        return false;
    }

    /** Whether something can get onto that piece of a belt from there: under a Voidport only along the belt, its walls and roof are in the way. */
    public static boolean lets(BeltBlockEntity belt, int piece, Direction from) {
        return over(belt, piece) == null || from == belt.getMovementFacing() && inLine(belt, piece - way(belt)) != null;
    }

    /** The Voidport over that piece of a belt, or of the belt it leads onto. */
    private static @Nullable VoidportBlockEntity over(BeltBlockEntity belt, int piece) {
        BeltBlockEntity there = inLine(belt, piece);
        return there != null && there.getBlockState().getValue(BeltBlock.SLOPE) == BeltSlope.HORIZONTAL
            && belt.getLevel().getBlockEntity(there.getBlockPos().above()) instanceof VoidportBlockEntity voidport ? voidport : null;
    }

    /** That piece of a belt, or the one of the next belt right at its end, if that runs on the same way. */
    private static @Nullable BeltBlockEntity inLine(BeltBlockEntity belt, int piece) {
        if (piece < -1 || piece > belt.beltLength)
            return null;
        BeltBlockEntity there = BeltHelper.getSegmentBE(belt.getLevel(), BeltHelper.getPositionForOffset(belt, piece));
        return there != null && there.getMovementFacing() == belt.getMovementFacing() && there.getSpeed() != 0 ? there : null;
    }
}
