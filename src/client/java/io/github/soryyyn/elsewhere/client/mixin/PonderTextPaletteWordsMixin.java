package io.github.soryyyn.elsewhere.client.mixin;

import com.zurrtum.create.client.ponder.foundation.element.TextWindowElement;
import io.github.soryyyn.elsewhere.client.PaletteWords;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Ponder text colours Mysterious Ooze and Molten Wax like the fluids ({@link PaletteWords}): a text window draws each
 * line as a plain string, so the line is drawn with the words styled instead.
 */
@Mixin(TextWindowElement.class)
public abstract class PonderTextPaletteWordsMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V"))
    private void create_elsewhere$paletteWords(GuiGraphicsExtractor graphics, Font font, String line, int x, int y,
        int color, boolean shadow) {
        graphics.text(font, Language.getInstance().getVisualOrder(PaletteWords.tint(FormattedText.of(line))), x, y,
            color, shadow);
    }
}
