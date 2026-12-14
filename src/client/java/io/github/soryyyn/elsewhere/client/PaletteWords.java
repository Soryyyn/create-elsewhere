package io.github.soryyyn.elsewhere.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/**
 * Gloam named in Ponder text and goggle tooltips is coloured like the fluid: in the pink of its streaks (its body is
 * too dark to read).
 */
public final class PaletteWords {
    private static final Pattern WORDS = Pattern.compile("(?i)\\bgloam\\b");
    /** palettes/gloam.gpl, its pink streak */
    public static final int GLOAM = 0xF773DB;
    private static final TextColor GLOAM_COLOR = TextColor.fromRgb(GLOAM);

    private PaletteWords() {
    }

    /** {@code text} with its Gloam words coloured; itself if it has none. */
    public static FormattedText tint(FormattedText text) {
        List<FormattedText> parts = new ArrayList<>();
        boolean[] found = {false};
        text.visit((style, part) -> {
            Matcher match = WORDS.matcher(part);
            int from = 0;
            while (match.find()) {
                found[0] = true;
                if (match.start() > from)
                    parts.add(FormattedText.of(part.substring(from, match.start()), style));
                parts.add(FormattedText.of(match.group(), style.withColor(GLOAM_COLOR)));
                from = match.end();
            }
            if (from < part.length())
                parts.add(FormattedText.of(part.substring(from), style));
            return Optional.empty();
        }, Style.EMPTY);
        return found[0] ? FormattedText.composite(parts) : text;
    }
}
