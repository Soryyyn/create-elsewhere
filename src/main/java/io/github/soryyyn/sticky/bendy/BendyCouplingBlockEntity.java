package io.github.soryyyn.sticky.bendy;

import com.zurrtum.create.content.kinetics.base.IRotate;
import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * One end of a Bendy Shaft. Both ends know the other; rotation goes between them as along a shaft (see
 * {@link BendyShaftCable#ratio}). The end that was clicked first draws the cable and keeps how many items it cost.
 */
public class BendyCouplingBlockEntity extends KineticBlockEntity {
    /** Where the other end is, from here. */
    private @Nullable BlockPos other;
    /** Whether this end draws the cable. */
    private boolean drawsCable;
    /** How many Bendy Shaft items the cable cost: given back when it comes down. */
    private int items;
    /** How the cable between the two ends fares, worked out once both ends are known. */
    private BendyShaftCable.@Nullable Fit fit;

    public BendyCouplingBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.BENDY_COUPLING, pos, state);
    }

    public @Nullable BlockPos other() {
        return other == null ? null : worldPosition.offset(other);
    }

    public boolean drawsCable() {
        return drawsCable;
    }

    public int items() {
        return items;
    }

    public Direction facing() {
        return getBlockState().getValue(BendyCouplingBlock.FACING);
    }

    /** The cable from this end to the other, if both are known. */
    public @Nullable BendyShaftCable cable() {
        BlockPos far = other();
        if (far == null || level == null || !(level.getBlockEntity(far) instanceof BendyCouplingBlockEntity end))
            return null;
        return BendyShaftCable.between(worldPosition, facing(), far, end.facing());
    }

    /** How the cable fares (its bend, and how fast it may turn), if both ends are known. */
    public BendyShaftCable.@Nullable Fit fit() {
        if (fit == null) {
            BlockPos far = other();
            if (far == null || level == null || !level.isLoaded(far)
                || !(level.getBlockState(far).getBlock() instanceof BendyCouplingBlock))
                return null;
            fit = BendyShaftCable.Fit.of(worldPosition, facing(), far,
                level.getBlockState(far).getValue(BendyCouplingBlock.FACING));
        }
        return fit;
    }

    /** Joins this end to the coupling at far. */
    void link(BlockPos far, boolean drawsCable, int items) {
        other = far.subtract(worldPosition);
        this.drawsCable = drawsCable;
        this.items = items;
        fit = null;
        notifyUpdate();
        // the network gets this end's new neighbour on the next tick
        detachKinetics();
        updateSpeed = true;
    }

    @Override
    public List<BlockPos> addPropagationLocations(IRotate block, BlockState state, List<BlockPos> neighbours) {
        BlockPos far = other();
        if (far != null)
            neighbours.add(far);
        return super.addPropagationLocations(block, state, neighbours);
    }

    @Override
    public float propagateRotationTo(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo,
        BlockPos diff, boolean connectedViaAxes, boolean connectedViaCogs) {
        if (other != null && other.equals(diff) && target instanceof BendyCouplingBlockEntity end
            && worldPosition.equals(end.other()))
            return BendyShaftCable.ratio(facing(), end.facing());
        return super.propagateRotationTo(target, stateFrom, stateTo, diff, connectedViaAxes, connectedViaCogs);
    }

    /** Turned faster than its bend allows, the cable tears (checked by the end that draws it). */
    @Override
    public void tick() {
        super.tick();
        if (level == null || !drawsCable || other == null || getSpeed() == 0)
            return;
        BendyShaftCable.Fit fit = fit();
        if (fit == null)
            return;
        if (!level.isClientSide()) {
            if (fit.tearsAt(getSpeed()))
                tear();
            return;
        }
        // now and then a drop of goo falls from the lowest point
        if (level.getRandom().nextInt(70) == 0) {
            BendyShaftCable cable = cable();
            if (cable == null)
                return;
            net.minecraft.world.phys.Vec3 low = cable.at(0.5);
            for (int i = 1; i < 16; i++) {
                net.minecraft.world.phys.Vec3 point = cable.at(i / 16.0);
                if (point.y < low.y)
                    low = point;
            }
            level.addParticle(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, low.x, low.y - 0.2, low.z, 0,
                -0.05, 0);
        }
    }

    /** Torn: the goo bursts along the cable, the items drop at its middle, both ends turn back into shafts. */
    public void tear() {
        BendyShaftCable cable = cable();
        BlockPos far = other();
        if (cable == null || far == null || !(level instanceof net.minecraft.server.level.ServerLevel server))
            return;
        int steps = Math.max(4, Mth.ceil(cable.length() * 2));
        for (int i = 0; i <= steps; i++) {
            net.minecraft.world.phys.Vec3 point = cable.at(i / (double) steps);
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.ITEM_SLIME, point.x, point.y, point.z, 4,
                0.15, 0.15, 0.15, 0.05);
        }
        net.minecraft.world.phys.Vec3 middle = cable.at(0.5);
        server.playSound(null, middle.x, middle.y, middle.z, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, 1.2f,
            0.7f);
        server.playSound(null, middle.x, middle.y, middle.z, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 1, 0.8f);
        Containers.dropItemStack(level, middle.x, middle.y, middle.z, new ItemStack(StickyItems.BENDY_SHAFT, items));
        if (level.getBlockEntity(far) instanceof BendyCouplingBlockEntity end)
            end.unlink(null);
        unlink(null);
    }

    /** The far end is gone or no longer joined to this one: this end turns back into a shaft. */
    @Override
    public void lazyTick() {
        super.lazyTick();
        BlockPos far = other();
        if (level == null || level.isClientSide() || far == null || !level.isLoaded(far))
            return;
        if (!(level.getBlockEntity(far) instanceof BendyCouplingBlockEntity end) || !worldPosition.equals(end.other()))
            unlink(null);
    }

    /** Takes the cable down by wrench: both ends become shafts, the items go to the player (or drop). */
    public void takeDown(@Nullable Player player) {
        BlockPos far = other();
        int cost = items;
        if (far != null && level.getBlockEntity(far) instanceof BendyCouplingBlockEntity end)
            cost = Math.max(cost, end.items);
        giveBack(player, cost);
        if (far != null && level.getBlockEntity(far) instanceof BendyCouplingBlockEntity end)
            end.unlink(null);
        unlink(null);
        level.playSound(null, worldPosition, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, 1, 1);
    }

    /** Forgets the other end and turns back into a shaft. */
    private void unlink(@Nullable Player player) {
        other = null;
        items = 0;
        fit = null;
        KineticBlockEntity.switchToBlockState(level, worldPosition, BendyCouplingBlock.shaft(getBlockState()));
    }

    private void giveBack(@Nullable Player player, int count) {
        if (count <= 0 || (player != null && player.isCreative()))
            return;
        ItemStack stack = new ItemStack(StickyItems.BENDY_SHAFT, count);
        if (player != null)
            player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
        else
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5, stack);
    }

    /** Broken: the cable drops here, the other end turns back into a shaft. */
    @Override
    public void remove() {
        BlockPos far = other();
        if (level != null && !level.isClientSide() && far != null) {
            int cost = items;
            other = null;
            if (level.isLoaded(far) && level.getBlockEntity(far) instanceof BendyCouplingBlockEntity end
                && worldPosition.equals(end.other())) {
                cost = Math.max(cost, end.items);
                end.unlink(null);
            }
            giveBack(null, cost);
        }
        super.remove();
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (other != null) {
            view.store("Other", BlockPos.CODEC, other);
            view.putBoolean("DrawsCable", drawsCable);
            view.putInt("Items", items);
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        other = view.read("Other", BlockPos.CODEC).orElse(null);
        drawsCable = view.getBooleanOr("DrawsCable", false);
        items = view.getIntOr("Items", 0);
        fit = null;
    }
}
