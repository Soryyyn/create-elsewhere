package io.github.soryyyn.elsewhere.client.siphon;

import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity;
import io.github.soryyyn.elsewhere.siphon.GloamSiphonBlockEntity.Status;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What a Gloam Siphon's screen and goggles call it and what it is doing. */
final class SiphonNames {
    private SiphonNames() {
    }

    private static String key(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    /** Whether it sends or receives. */
    static MutableComponent form(GloamSiphonBlockEntity siphon) {
        return Component.translatable("create_elsewhere.siphon." + (siphon.isReceiver() ? "receives" : "sends"));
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
