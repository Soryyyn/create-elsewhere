package io.github.soryyyn.elsewhere.client.mixin;

import com.zurrtum.create.client.ponder.foundation.PonderScene;
import com.zurrtum.create.client.ponder.foundation.element.TextWindowElement;
import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.client.PaletteWords;
import java.util.List;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Ponder text with coloured words ({@link PaletteWords}). A text window splits and draws plain strings, so it gets the
 * styled text to split, and each line is drawn with its styles. Only our own scenes use the marks.
 */
@Mixin(TextWindowElement.class)
public abstract class PonderTextPaletteWordsMixin {
    @Unique
    private FormattedText create_elsewhere$line = FormattedText.EMPTY;

    @Unique
    private static FormattedText create_elsewhere$styled(String text, PonderScene scene) {
        return CreateElsewhere.ID.equals(scene.getNamespace()) ? PaletteWords.marked(text)
            : PaletteWords.tint(FormattedText.of(text));
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/StringSplitter;splitLines(Ljava/lang/String;ILnet/minecraft/network/chat/Style;)Ljava/util/List;"))
    private List<FormattedText> create_elsewhere$split(StringSplitter splitter, String text, int width, Style style,
        PonderScene scene) {
        return splitter.splitLines(create_elsewhere$styled(text, scene), width, style);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/Font;wordWrapHeight(Lnet/minecraft/network/chat/FormattedText;I)I"))
    private int create_elsewhere$height(Font font, FormattedText text, int width, PonderScene scene) {
        return font.wordWrapHeight(create_elsewhere$styled(text.getString(), scene), width);
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/chat/FormattedText;getString()Ljava/lang/String;"))
    private String create_elsewhere$line(FormattedText line) {
        create_elsewhere$line = line;
        return line.getString();
    }

    @Redirect(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V"))
    private void create_elsewhere$paletteWords(GuiGraphicsExtractor graphics, Font font, String line, int x, int y,
        int color, boolean shadow) {
        graphics.text(font, Language.getInstance().getVisualOrder(create_elsewhere$line), x, y, color, shadow);
    }
}
