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
 * The mod's fluids named in Ponder text and goggle tooltips are coloured like the fluid: "Mysterious Ooze" (and any
 * "ooze" on its own) in the ooze palette's green, "Molten Wax" (and "hot wax") in the wax palette's cream.
 */
public final class PaletteWords {
    /** Group 1: an ooze word, group 2: a wax word. The longer names first, so they colour whole. */
    private static final Pattern WORDS = Pattern.compile(
        "(?i)\\b(?:(mysterious ooze|ooze)|(molten wax|hot wax))\\b");
    /** palettes/ooze.gpl, its middle shade */
    public static final int OOZE = 0x76C481;
    /** palettes/molten_wax.gpl, its middle shade */
    public static final int WAX = 0xEFDA9C;
    private static final TextColor OOZE_COLOR = TextColor.fromRgb(OOZE);
    private static final TextColor WAX_COLOR = TextColor.fromRgb(WAX);

    private PaletteWords() {
    }

    /** {@code text} with its ooze and wax words coloured; itself if it has none. */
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
                parts.add(FormattedText.of(match.group(),
                    style.withColor(match.group(1) != null ? OOZE_COLOR : WAX_COLOR)));
                from = match.end();
            }
            if (from < part.length())
                parts.add(FormattedText.of(part.substring(from), style));
            return Optional.empty();
        }, Style.EMPTY);
        return found[0] ? FormattedText.composite(parts) : text;
    }
}
