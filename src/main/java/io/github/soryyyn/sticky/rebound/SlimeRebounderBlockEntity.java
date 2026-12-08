package io.github.soryyyn.sticky.rebound;

import com.zurrtum.create.AllEntityTypes;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.zurrtum.create.content.kinetics.belt.transport.TransportedItemStack;
import com.zurrtum.create.content.logistics.depot.EjectorItemEntity;
import com.zurrtum.create.content.logistics.depot.EntityLauncher;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.infrastructure.config.AllConfigs;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Holds a Slime Rebounder's target and throws on what lands on it: items thrown at it by a Weighted Ejector (or another
 * rebounder) come in through {@link DirectBeltInputBehaviour}, which only ejectors use without asking
 * {@link DirectBeltInputBehaviour#canInsertFromSide} first, so belts, funnels and chutes can't feed it. Entities an
 * ejector threw that land on it ({@link EjectorFlight}) are queued by the block and thrown on its next tick, where the
 * ejector throws them too: players on their own client, everything else on the server.
 */
public class SlimeRebounderBlockEntity extends SmartBlockEntity {
    /**
     * How high above the block's middle a thrown item starts: on top, so an item thrown just one block doesn't hit the
     * rebounder itself on the way out. It still starts inside this block, which the item's landing code relies on.
     */
    private static final double ITEM_START = 0.45;

    /** The throw to the target, or null while it has none. */
    @Nullable
    private EntityLauncher launcher;
    private final List<Entity> landed = new ArrayList<>();
    /** Items caught in Ponder, whose world can't take a new entity while its entities tick: thrown on next tick. */
    private final List<ItemStack> caughtInPonder = new ArrayList<>();

    public SlimeRebounderBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.SLIME_REBOUNDER, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
        behaviours.add(new DirectBeltInputBehaviour(this)
            .onlyInsertWhen(side -> false)
            .setInsertionHandler(this::catchItem));
    }

    /** Takes an item an ejector threw here and throws it on, if there's somewhere to throw it. */
    private ItemStack catchItem(TransportedItemStack transported, Direction side, boolean simulate) {
        if (launcher == null)
            return transported.stack;
        if (simulate || level == null || level.isClientSide() && !isVirtual())
            return ItemStack.EMPTY;
        if (isVirtual())
            caughtInPonder.add(transported.stack.copy());
        else
            throwItem(transported.stack.copy());
        return ItemStack.EMPTY;
    }

    private void throwItem(ItemStack stack) {
        EjectorItemEntity item = new EjectorItemEntity(AllEntityTypes.EJECTOR_ITEM, level);
        Direction facing = getFacing();
        item.setPos(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5 + ITEM_START, worldPosition.getZ() + 0.5);
        item.setItem(stack);
        item.launcher = launcher;
        item.direction = facing.getOpposite();
        // where the item looks for its target if it lands without hitting anything
        item.setYRot(facing.toYRot());
        level.addFreshEntity(item);
        bounceSound();
    }

    /** Called by the block when an entity fell onto it far enough to be thrown on. */
    void queueLaunch(Entity entity) {
        if (launcher != null && !landed.contains(entity)) {
            EjectorFlight.landed(entity);
            landed.add(entity);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!caughtInPonder.isEmpty() && launcher != null) {
            caughtInPonder.forEach(this::throwItem);
            caughtInPonder.clear();
        }
        if (landed.isEmpty())
            return;
        List<Entity> launching = new ArrayList<>(landed);
        landed.clear();
        if (launcher == null)
            return;
        Direction facing = getFacing();
        for (Entity entity : launching) {
            if (!entity.isAlive() || entity.isPassenger() || entity instanceof Player != level.isClientSide())
                continue;
            entity.setOnGround(false);
            entity.setPos(worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5);
            launcher.applyMotion(entity, facing);
            entity.resetFallDistance();
            if (!level.isClientSide())
                bounceSound();
        }
    }

    private void bounceSound() {
        level.playSound(null, worldPosition, SoundEvents.SLIME_BLOCK_FALL, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    public Direction getFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(SlimeRebounderBlock.FACING) ? state.getValue(SlimeRebounderBlock.FACING)
            : Direction.NORTH;
    }

    @Nullable
    public EntityLauncher getLauncher() {
        return launcher;
    }

    /**
     * Sets the target {@code horizontal} blocks away in {@code facing} and {@code vertical} blocks up, as the ejector's
     * target picking sends it (at most Create's ejector range).
     */
    public void setTarget(int horizontal, int vertical, Direction facing) {
        if (level == null)
            return;
        EntityLauncher target = new EntityLauncher(Math.max(1, horizontal), vertical);
        target.clamp(AllConfigs.server().kinetics.maxEjectorDistance.get());
        launcher = target;
        BlockState state = getBlockState();
        if (facing.getAxis().isHorizontal() && state.hasProperty(SlimeRebounderBlock.FACING)
            && state.getValue(SlimeRebounderBlock.FACING) != facing)
            level.setBlockAndUpdate(worldPosition, state.setValue(SlimeRebounderBlock.FACING, facing));
        setChanged();
        sendData();
    }

    /** The block the target is at, or null without one. */
    @Nullable
    public BlockPos getTargetPosition() {
        if (launcher == null)
            return null;
        return worldPosition.relative(getFacing(), launcher.getHorizontalDistance())
            .above(launcher.getVerticalDistance());
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (launcher != null) {
            view.putInt("HorizontalDistance", launcher.getHorizontalDistance());
            view.putInt("VerticalDistance", launcher.getVerticalDistance());
        }
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        int horizontal = view.getIntOr("HorizontalDistance", 0);
        if (horizontal <= 0) {
            launcher = null;
            return;
        }
        // a new one each time: items already in the air keep the throw they started with
        launcher = new EntityLauncher(horizontal, view.getIntOr("VerticalDistance", 0));
    }
}
