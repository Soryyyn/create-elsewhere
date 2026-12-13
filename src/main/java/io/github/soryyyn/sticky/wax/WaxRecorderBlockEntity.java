package io.github.soryyyn.sticky.wax;

import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.zurrtum.create.content.redstone.link.controller.LinkedControllerItem;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Records a Linked Controller onto a blank Wax Cylinder. Click it with the controller to bind its six buttons: the
 * recording starts at the first button press and stops when you click the Recorder with anything but the controller (or
 * after five minutes). Once armed, controller clicks on it just turn the controller on ({@code
 * LinkedControllerRecorderMixin}). It listens to the buttons' Redstone Link frequencies, so whatever transmits on them is
 * recorded.
 */
public class WaxRecorderBlockEntity extends SmartBlockEntity {
    private ItemStack cylinder = ItemStack.EMPTY;
    /** The bound buttons while armed or recording; null otherwise. */
    private List<Frequency> frequencies;
    private final List<LinkChannel> ears = new ArrayList<>();
    private final List<WaxRecording.Change> changes = new ArrayList<>();
    /** Ticks since the first press, or -1 while waiting for it. */
    private int tick = -1;
    private int lastMask;

    public WaxRecorderBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.WAX_RECORDER, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    public ItemStack cylinder() {
        return cylinder;
    }

    public boolean armed() {
        return frequencies != null;
    }

    public boolean recording() {
        return armed() && tick >= 0;
    }

    public InteractionResult use(Player player, InteractionHand hand, ItemStack held) {
        // main hand only: the off hand gets the click when the main hand's item passes (a Linked Controller turning on),
        // and must not take the cylinder out or stop a recording
        if (hand != InteractionHand.MAIN_HAND)
            return InteractionResult.PASS;
        if (level == null || level.isClientSide())
            return InteractionResult.SUCCESS;
        if (armed()) {
            stop(player);
            return InteractionResult.SUCCESS;
        }
        if (held.is(StickyItems.BLANK_WAX_CYLINDER) && cylinder.isEmpty()) {
            cylinder = held.split(1);
            changed();
            return InteractionResult.SUCCESS;
        }
        if (held.getItem() instanceof LinkedControllerItem) {
            if (!cylinder.is(StickyItems.BLANK_WAX_CYLINDER)) {
                player.sendOverlayMessage(Component.translatable("create_sticky.wax_recorder.needs_blank"));
                return InteractionResult.FAIL;
            }
            arm(held);
            player.sendOverlayMessage(Component.translatable("create_sticky.wax_recorder.armed"));
            return InteractionResult.SUCCESS;
        }
        if (held.isEmpty() && !cylinder.isEmpty()) {
            player.setItemInHand(hand, cylinder);
            cylinder = ItemStack.EMPTY;
            changed();
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    /** Binds the controller's buttons and waits for the first press. */
    public void arm(ItemStack controller) {
        frequencies = new ArrayList<>();
        for (int button = 0; button < WaxRecording.BUTTONS; button++)
            LinkedControllerItem.toFrequency(controller, button).forEach(frequencies::add);
        changes.clear();
        tick = -1;
        lastMask = 0;
        for (int button = 0; button < WaxRecording.BUTTONS; button++) {
            LinkChannel ear = LinkChannel.listener(com.zurrtum.create.catnip.data.Couple.create(
                frequencies.get(button * 2), frequencies.get(button * 2 + 1)), worldPosition, this::armed);
            ears.add(ear);
            ear.join(level);
        }
        changed();
    }

    /** Stops: writes what was recorded onto the cylinder, or leaves it blank if nothing was pressed. */
    public void stop(Player player) {
        if (recording()) {
            ItemStack recorded = new ItemStack(StickyItems.WAX_CYLINDER);
            recorded.set(StickyDataComponents.WAX_RECORDING,
                new WaxRecording(List.copyOf(frequencies), List.copyOf(changes), Math.max(tick, 1)));
            cylinder = recorded;
            if (player != null)
                player.sendOverlayMessage(Component.translatable("create_sticky.wax_recorder.recorded",
                    WaxCylinderItem.time(tick)));
        } else if (player != null)
            player.sendOverlayMessage(Component.translatable("create_sticky.wax_recorder.cancelled"));
        disarm();
        changed();
    }

    private void disarm() {
        frequencies = null;
        if (level != null)
            ears.forEach(ear -> ear.leave(level));
        ears.clear();
        changes.clear();
        tick = -1;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide() || !armed())
            return;
        int mask = 0;
        for (int button = 0; button < ears.size(); button++)
            if (ears.get(button).powered())
                mask |= 1 << button;
        if (tick < 0) {
            if (mask == 0)
                return;
            tick = 0;
            changes.add(new WaxRecording.Change(0, mask));
            lastMask = mask;
            changed();
            return;
        }
        tick++;
        if (mask != lastMask) {
            changes.add(new WaxRecording.Change(tick, mask));
            lastMask = mask;
        }
        if (tick >= WaxRecording.MAX_LENGTH)
            stop(null);
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            BlockState updated = state.setValue(WaxRecorderBlock.LOADED, !cylinder.isEmpty())
                .setValue(WaxRecorderBlock.RECORDING, armed());
            if (updated != state)
                level.setBlockAndUpdate(worldPosition, updated);
            sendData();
        }
    }

    @Override
    public void remove() {
        disarm();
        super.remove();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !cylinder.isEmpty())
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, cylinder);
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        if (!cylinder.isEmpty())
            view.store("Cylinder", ItemStack.CODEC, cylinder);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        cylinder = view.read("Cylinder", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }
}
