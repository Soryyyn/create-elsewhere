package io.github.soryyyn.sticky.client.magma;

import com.zurrtum.create.client.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import com.zurrtum.create.client.foundation.gui.AllIcons;
import io.github.soryyyn.sticky.magma.MagmaBurnerBlockEntity;
import io.github.soryyyn.sticky.magma.MagmaBurnerMode;
import net.minecraft.network.chat.Component;

/** The Magma Burner's mode on its sides: heat, or disperse (a trash can). */
public class MagmaBurnerModeBehaviour extends ScrollOptionBehaviour<MagmaBurnerMode> {
    public MagmaBurnerModeBehaviour(MagmaBurnerBlockEntity burner) {
        super(ModeIcon.class, ModeIcon::from, Component.translatable("create_sticky.magma_burner.mode"), burner,
            MagmaBurnerSlots.mode());
    }

    public enum ModeIcon implements INamedIconOptions {
        HEAT(AllIcons.I_ACTIVE),
        DISPERSE(AllIcons.I_TRASH);

        private final AllIcons icon;

        ModeIcon(AllIcons icon) {
            this.icon = icon;
        }

        public static ModeIcon from(MagmaBurnerMode mode) {
            return mode == MagmaBurnerMode.DISPERSE ? DISPERSE : HEAT;
        }

        @Override
        public AllIcons getIcon() {
            return icon;
        }

        @Override
        public String getTranslationKey() {
            return "create_sticky.magma_burner.mode." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
