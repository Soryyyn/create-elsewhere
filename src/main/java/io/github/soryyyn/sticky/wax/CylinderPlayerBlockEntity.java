package io.github.soryyyn.sticky.wax;

import com.zurrtum.create.content.kinetics.base.KineticBlockEntity;
import io.github.soryyyn.sticky.registry.StickyBlockEntityTypes;
import io.github.soryyyn.sticky.registry.StickyDataComponents;
import io.github.soryyyn.sticky.registry.StickyItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Plays a recorded Wax Cylinder on a loop: it transmits the recorded buttons on their Redstone Link frequencies in the
 * recorded rhythm, like the Linked Controller did. Turned by a shaft at its back: {@link #NORMAL_RPM} plays it as
 * recorded, faster plays faster; standing still, it lets go of every button.
 */
public class CylinderPlayerBlockEntity extends KineticBlockEntity {
    public static final float NORMAL_RPM = 32;

    private ItemStack cylinder = ItemStack.EMPTY;
    private final List<LinkChannel> horns = new ArrayList<>();
    private float playhead;
    private int mask;

    public CylinderPlayerBlockEntity(BlockPos pos, BlockState state) {
        super(StickyBlockEntityTypes.CYLINDER_PLAYER, pos, state);
    }

    public ItemStack cylinder() {
        return cylinder;
    }

    public float playhead() {
        return playhead;
    }

    /** The buttons it holds down right now. */
    public int mask() {
        return mask;
    }

    private WaxRecording recording() {
        return cylinder.get(StickyDataComponents.WAX_RECORDING);
    }

    public InteractionResult use(Player player, InteractionHand hand, ItemStack held) {
        // main hand only: the off hand gets the click when the main hand's item passes (a Linked Controller turning on),
        // and must not take the cylinder out or stop a recording
        if (hand != InteractionHand.MAIN_HAND)
            return InteractionResult.PASS;
        if (level == null || level.isClientSide())
            return InteractionResult.SUCCESS;
        if (held.is(StickyItems.WAX_CYLINDER) && cylinder.isEmpty() && held.has(StickyDataComponents.WAX_RECORDING)) {
            cylinder = held.split(1);
            playhead = 0;
            listen();
            changed();
            return InteractionResult.SUCCESS;
        }
        if (held.isEmpty() && !cylinder.isEmpty()) {
            silence();
            player.setItemInHand(hand, cylinder);
            cylinder = ItemStack.EMPTY;
            changed();
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level != null && !level.isClientSide() && !cylinder.isEmpty())
            listen();
    }

    /** Puts its six transmitters into the link networks of the cylinder's buttons. */
    private void listen() {
        silence();
        WaxRecording recording = recording();
        if (recording == null || level == null)
            return;
        for (int button = 0; button < WaxRecording.BUTTONS; button++) {
            LinkChannel horn = LinkChannel.transmitter(recording.channel(button), worldPosition,
                () -> !isRemoved() && !cylinder.isEmpty());
            horns.add(horn);
            horn.join(level);
        }
    }

    private void silence() {
        if (level != null)
            for (LinkChannel horn : horns) {
                horn.transmit(level, false);
                horn.leave(level);
            }
        horns.clear();
        mask = 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide() || horns.isEmpty())
            return;
        WaxRecording recording = recording();
        float speed = Math.abs(getSpeed());
        int next = 0;
        if (recording != null && speed > 0) {
            playhead = (playhead + speed / NORMAL_RPM) % recording.length();
            next = recording.maskAt((int) playhead);
        }
        if (next == mask)
            return;
        for (int button = 0; button < horns.size(); button++)
            horns.get(button).transmit(level, (next & 1 << button) != 0);
        mask = next;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            BlockState updated = state.setValue(CylinderPlayerBlock.LOADED, !cylinder.isEmpty());
            if (updated != state)
                level.setBlockAndUpdate(worldPosition, updated);
            sendData();
        }
    }

    @Override
    public void remove() {
        silence();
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
        view.putFloat("Playhead", playhead);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        cylinder = view.read("Cylinder", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        playhead = view.getFloatOr("Playhead", 0);
    }
}
