package io.github.soryyyn.elsewhere.rift;

import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.ValueSettings;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollOptionBehaviour;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * A Gloam Rift's mode, set in one value box: its {@link RiftDirection} along a row, its {@link RiftSplit} by the row.
 * Kept as one number, {@code split * 3 + direction}.
 */
public class RiftModeBehaviour extends ServerScrollOptionBehaviour<RiftDirection> {
    private static final int DIRECTIONS = RiftDirection.values().length;
    private static final int SPLITS = RiftSplit.values().length;

    public RiftModeBehaviour(SmartBlockEntity be) {
        super(RiftDirection.class, be);
        between(0, DIRECTIONS * SPLITS - 1);
    }

    @Override
    public RiftDirection get() {
        return options[value % DIRECTIONS];
    }

    public RiftSplit split() {
        return RiftSplit.values()[Mth.clamp(value / DIRECTIONS, 0, SPLITS - 1)];
    }

    public void set(RiftDirection direction, RiftSplit split) {
        setValue(split.ordinal() * DIRECTIONS + direction.ordinal());
    }

    @Override
    public ValueSettings getValueSettings() {
        return new ValueSettings(split().ordinal(), get().ordinal());
    }

    @Override
    public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
        if (settings.equals(getValueSettings()))
            return;
        set(options[Mth.clamp(settings.value(), 0, DIRECTIONS - 1)],
            RiftSplit.values()[Mth.clamp(settings.row(), 0, SPLITS - 1)]);
        playFeedbackSound(this);
    }

    @Override
    public String getClipboardKey() {
        return "GloamRiftMode";
    }
}
