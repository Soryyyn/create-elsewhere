package io.github.soryyyn.elsewhere.client.gullet;

import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity;
import io.github.soryyyn.elsewhere.gullet.GloamGulletBlockEntity.Status;
import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.gullet.GulletSplit;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What a Gloam Gullet's screen and goggles call its modes and what it is doing. */
final class GulletNames {
    private GulletNames() {
    }

    private static String key(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    static MutableComponent of(GulletDirection direction) {
        return Component.translatable("create_elsewhere.gullet.direction." + key(direction));
    }

    static MutableComponent of(GulletSplit split) {
        return Component.translatable("create_elsewhere.gullet.split." + key(split));
    }

    static MutableComponent brief(Status status) {
        return Component.translatable("create_elsewhere.gullet.status." + key(status));
    }

    /** What it is doing or why it doesn't, in a sentence. */
    static MutableComponent status(GloamGulletBlockEntity gullet) {
        if (gullet.status() != Status.NO_RECEIVER || !gullet.channel().isEmpty() && gullet.receivers() == 0)
            return Component.translatable("create_elsewhere.goggles.gullet." + key(gullet.status()));
        return gullet.unsent().isBlank()
            ? Component.translatable("create_elsewhere.goggles.gullet.unaddressed")
            : Component.translatable("create_elsewhere.goggles.gullet.unknown_address", gullet.unsent());
    }

    static ChatFormatting colour(Status status) {
        return switch (status) {
            case IDLE, SENDING -> ChatFormatting.GREEN;
            case WAKING -> ChatFormatting.GOLD;
            default -> ChatFormatting.RED;
        };
    }
}
