package io.github.soryyyn.elsewhere.client.mixin;

import com.zurrtum.create.client.content.equipment.goggles.GoggleOverlayRenderer;
import io.github.soryyyn.elsewhere.client.PaletteWords;
import java.util.List;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Goggle tooltips colour Mysterious Ooze and Molten Wax like the fluids ({@link PaletteWords}). */
@Mixin(GoggleOverlayRenderer.class)
public abstract class GoggleOverlayPaletteWordsMixin {
    @ModifyArg(method = "renderOverlay", at = @At(value = "INVOKE",
        target = "Lcom/zurrtum/create/client/foundation/gui/RemovedGuiUtils;drawHoveringText(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/util/List;IIIIIIIILnet/minecraft/client/gui/Font;)V"),
        index = 1)
    private static List<? extends FormattedText> create_elsewhere$paletteWords(List<? extends FormattedText> lines) {
        return lines.stream().map(PaletteWords::tint).toList();
    }
}
