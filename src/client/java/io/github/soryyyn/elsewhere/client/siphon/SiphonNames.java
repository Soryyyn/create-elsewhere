package io.github.soryyyn.elsewhere.client.siphon;

import io.github.soryyyn.elsewhere.gullet.GulletDirection;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity.Status;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What a Gloam Siphon's screen and goggles call its modes and what it is doing. */
final class SiphonNames {
    private SiphonNames() {
    }

    private static String key(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    static MutableComponent of(GulletDirection direction) {
        return Component.translatable("create_elsewhere.siphon.direction." + key(direction));
    }

    static MutableComponent brief(Status status) {
        return Component.translatable("create_elsewhere.siphon.status." + key(status)).withStyle(colour(status));
    }

    /** What it is doing or why it doesn't, in a sentence. */
    static MutableComponent status(Status status) {
        return Component.translatable("create_elsewhere.goggles.siphon." + key(status)).withStyle(colour(status));
    }

    private static ChatFormatting colour(Status status) {
        return status == Status.IDLE || status == Status.FLOWING ? ChatFormatting.WHITE : ChatFormatting.RED;
    }
}
