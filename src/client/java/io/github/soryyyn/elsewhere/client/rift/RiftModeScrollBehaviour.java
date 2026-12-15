package io.github.soryyyn.elsewhere.client.rift;

import com.zurrtum.create.client.foundation.blockEntity.ValueSettingsBoard;
import com.zurrtum.create.client.foundation.blockEntity.ValueSettingsFormatter.ScrollOptionSettingsFormatter;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import com.zurrtum.create.client.foundation.gui.AllIcons;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.foundation.blockEntity.behaviour.ValueSettings;
import io.github.soryyyn.elsewhere.rift.RiftDirection;
import io.github.soryyyn.elsewhere.rift.RiftSplit;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

/** A Gloam Rift's mode box: both, send or receive across, how it shares out by the row. */
public class RiftModeScrollBehaviour extends ScrollOptionBehaviour<RiftDirection> {
    /** In the order of {@link RiftDirection}. */
    private enum Option implements INamedIconOptions {
        BOTH(AllIcons.I_SEND_AND_RECEIVE), SEND(AllIcons.I_SEND_ONLY), RECEIVE(AllIcons.I_INSERTED);

        private final AllIcons icon;

        Option(AllIcons icon) {
            this.icon = icon;
        }

        @Override
        public AllIcons getIcon() {
            return icon;
        }

        @Override
        public String getTranslationKey() {
            return "create_elsewhere.rift.direction." + name().toLowerCase(Locale.ROOT);
        }
    }

    public RiftModeScrollBehaviour(SmartBlockEntity rift) {
        super(Option.class, direction -> Option.values()[direction.ordinal()],
            Component.translatable("create_elsewhere.rift.mode"), rift, GloamRiftSlot.mode());
    }

    static MutableComponent name(RiftDirection direction) {
        return Component.translatable(Option.values()[direction.ordinal()].getTranslationKey());
    }

    static MutableComponent name(RiftSplit split) {
        return Component.translatable("create_elsewhere.rift.split." + split.name().toLowerCase(Locale.ROOT));
    }

    @Override
    public ValueSettingsBoard createBoard(Player player, BlockHitResult hitResult) {
        return new ValueSettingsBoard(label, Option.values().length - 1, 1,
            Arrays.stream(RiftSplit.values()).<Component>map(RiftModeScrollBehaviour::name).toList(),
            new ScrollOptionSettingsFormatter(Option.values()) {
                @Override
                public MutableComponent format(ValueSettings settings) {
                    RiftDirection direction = RiftDirection.values()[settings.value()];
                    return direction.sends()
                        ? name(direction).append(", ").append(name(RiftSplit.values()[settings.row()]))
                        : name(direction);
                }
            });
    }
}
