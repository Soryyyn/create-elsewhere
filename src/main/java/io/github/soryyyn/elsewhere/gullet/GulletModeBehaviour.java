package io.github.soryyyn.elsewhere.gullet;

import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.ValueSettings;
import com.zurrtum.create.foundation.blockEntity.behaviour.scrollValue.ServerScrollOptionBehaviour;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * A Gloam Gullet's mode, set in one value box: its {@link GulletDirection} along a row, its {@link GulletSplit} by the row.
 * Kept as one number, {@code split * 3 + direction}.
 */
public class GulletModeBehaviour extends ServerScrollOptionBehaviour<GulletDirection> {
    private static final int DIRECTIONS = GulletDirection.values().length;
    private static final int SPLITS = GulletSplit.values().length;

    public GulletModeBehaviour(SmartBlockEntity be) {
        super(GulletDirection.class, be);
        between(0, DIRECTIONS * SPLITS - 1);
    }

    @Override
    public GulletDirection get() {
        return options[value % DIRECTIONS];
    }

    public GulletSplit split() {
        return GulletSplit.values()[Mth.clamp(value / DIRECTIONS, 0, SPLITS - 1)];
    }

    public void set(GulletDirection direction, GulletSplit split) {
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
            GulletSplit.values()[Mth.clamp(settings.row(), 0, SPLITS - 1)]);
        playFeedbackSound(this);
    }

    @Override
    public String getClipboardKey() {
        return "GloamGulletMode";
    }
}
