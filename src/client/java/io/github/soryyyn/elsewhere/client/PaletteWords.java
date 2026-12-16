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
 * Gloam, the Gloam Gullet, Tether and Siphon named in Ponder text and goggle tooltips are coloured like the fluid: in
 * its violet, made lighter (the fluid's own is too dark to read). Our Ponder texts also mark what matters:
 * {@code _what to do or know_}, {@code *a block or item to use*} and {@code !what stops it!}.
 */
public final class PaletteWords {
    private static final Pattern WORDS = Pattern.compile("(?i)\\bgloam( gullets?| tethers?| siphons?)?\\b");
    /** The hue of 2B195B, the lightest violet in palettes/gloam.gpl. */
    public static final int GLOAM = 0x6A48C4;
    private static final TextColor GLOAM_COLOR = TextColor.fromRgb(GLOAM);

    private static final Pattern MARKS = Pattern.compile("_([^_]+)_|\\*([^*]+)\\*|!([^!]+)!");
    /** By the group of {@link #MARKS}. The first two are streak colours of palettes/gloam.gpl. */
    private static final List<Style> MARKED = List.of(Style.EMPTY.withColor(0xF3AF7B).withItalic(true),
        Style.EMPTY.withColor(0x8BDCF7), Style.EMPTY.withColor(0xFF7A7A).withItalic(true));

    private PaletteWords() {
    }

    /** {@code text} with what it marks coloured, without the marks. */
    public static FormattedText marked(String text) {
        List<FormattedText> parts = new ArrayList<>();
        Matcher match = MARKS.matcher(text);
        int from = 0;
        while (match.find()) {
            parts.add(FormattedText.of(text.substring(from, match.start())));
            for (int group = 1; group <= MARKED.size(); group++)
                if (match.group(group) != null)
                    parts.add(FormattedText.of(match.group(group), MARKED.get(group - 1)));
            from = match.end();
        }
        parts.add(FormattedText.of(text.substring(from)));
        return tint(FormattedText.composite(parts));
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
